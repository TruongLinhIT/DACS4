package com.rdp.server.core;

import com.rdp.common.model.ConnectRequestPayload;
import com.rdp.common.model.DisconnectPayload;
import com.rdp.common.model.RegisterRequestPayload;
import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketReader;
import com.rdp.common.protocol.PacketType;
import com.rdp.common.protocol.PacketWriter;
import com.rdp.server.model.ClientState;
import com.rdp.server.model.RelaySession;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Xử lý vòng đời kết nối của một Client trên một Java 21 Virtual Thread riêng biệt.
 * <p>
 * Đảm nhận 2 nhiệm vụ chính:
 * <ol>
 *   <li>Xử lý các gói điều khiển phiên ({@code REGISTER_REQ}, {@code CONNECT_REQ}, {@code DISCONNECT}).</li>
 *   <li>Thực hiện <b>Zero-Parsing Relay</b> đối với các gói dữ liệu thời gian thực
 *       ({@code SCREEN_FRAME}, {@code MOUSE_EVENT}, {@code KEY_EVENT}): chỉ đọc Header 5 bytes
 *       và chuyển tiếp thẳng mảng byte payload từ {@code InputStream} bên gửi sang {@code OutputStream} bên nhận.</li>
 * </ol>
 */
public class ClientHandler implements Runnable {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy");
    private static final int STREAM_BUFFER_SIZE = 64 * 1024; // 64 KB buffer

    private final Socket socket;
    private final RelayServer relayServer;
    private final String remoteAddress;
    private final LocalDateTime connectedAt;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private DataInputStream dataInputStream;
    private PacketReader packetReader;
    private PacketWriter packetWriter;

    private volatile String clientId;
    private volatile String password;
    private volatile String hostname = "Unknown";
    private volatile String osName = "Unknown";
    private volatile ClientState state = ClientState.IDLE;
    private volatile RelaySession currentSession;

    // Hàng đợi gộp khung hình thô (Zero-Parsing Frame Conflation): chỉ giữ duy nhất mảng byte[] SCREEN_FRAME mới nhất
    // cho đầu nhận, đảm bảo không bao giờ làm nghẽn luồng đọc của Host hoặc chặn PING/PONG/CHAT/FILE khi mạng chậm.
    private final AtomicReference<byte[]> pendingOutgoingScreenFrame = new AtomicReference<>();
    private final Semaphore screenFrameSignal = new Semaphore(0);
    private volatile Thread screenRelayWorkerThread;

    public ClientHandler(Socket socket, RelayServer relayServer) {
        this.socket = socket;
        this.relayServer = relayServer;
        this.remoteAddress = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        this.connectedAt = LocalDateTime.now();
    }

    @Override
    public void run() {
        try {
            // Tối ưu hóa độ trễ TCP (tắt thuật toán Nagle) để gửi sự kiện chuột/phím/khung hình tức thời
            socket.setTcpNoDelay(true);
            socket.setKeepAlive(true);

            this.dataInputStream = new DataInputStream(
                    new BufferedInputStream(socket.getInputStream(), STREAM_BUFFER_SIZE));
            DataOutputStream dataOutputStream = new DataOutputStream(
                    new BufferedOutputStream(socket.getOutputStream(), STREAM_BUFFER_SIZE));

            this.packetReader = new PacketReader(dataInputStream);
            this.packetWriter = new PacketWriter(dataOutputStream);

            // Khởi chạy luồng ảo chuyên xả gói SCREEN_FRAME thô mới nhất sang Client này (không block bên gửi)
            startScreenFrameRelayWorker();

            // Vòng lặp đọc gói tin liên tục trên Virtual Thread
            while (!closed.get() && !socket.isClosed()) {
                // Đọc 5 bytes Header: [1 byte PacketType] + [4 bytes Payload Length]
                byte rawType = dataInputStream.readByte();
                PacketType packetType;
                try {
                    packetType = PacketType.fromByte(rawType);
                } catch (IllegalArgumentException ex) {
                    throw new IOException("Nhận mã PacketType không hợp lệ: 0x" + String.format("%02X", rawType), ex);
                }

                int payloadLength = dataInputStream.readInt();
                if (payloadLength < 0 || payloadLength > Packet.MAX_PAYLOAD_SIZE) {
                    throw new IOException("Payload length vượt ngưỡng cho phép: " + payloadLength);
                }

                // Kiểm tra nếu là gói dữ liệu thời gian thực trong phiên -> Zero-Parsing Relay
                if (isRealtimeRelayPacket(packetType)) {
                    handleZeroParsingRelay(packetType, payloadLength);
                } else {
                    // Các gói điều khiển phiên (REGISTER_REQ, CONNECT_REQ, DISCONNECT)
                    byte[] payload = (payloadLength > 0) ? new byte[payloadLength] : Packet.EMPTY_PAYLOAD;
                    if (payloadLength > 0) {
                        dataInputStream.readFully(payload);
                    }
                    handleControlPacket(new Packet(packetType, payload));
                }
            }
        } catch (EOFException e) {
            // Client đóng kết nối TCP bình thường
        } catch (SocketException e) {
            if (!closed.get()) {
                relayServer.log("Kết nối từ " + getDisplayIdentifier() + " bị ngắt: " + e.getMessage());
            }
        } catch (IOException e) {
            if (!closed.get()) {
                relayServer.log("Lỗi I/O tại " + getDisplayIdentifier() + ": " + e.getMessage());
            }
        } catch (Throwable t) {
            if (!closed.get()) {
                relayServer.log("[FATAL] Lỗi nghiêm trọng tại " + getDisplayIdentifier() + " ("
                        + t.getClass().getSimpleName() + ": " + t.getMessage()
                        + "). Kiểm tra lại phiên bản rdp-common.jar trên classpath!");
            }
        } finally {
            closeAndCleanup("Client ngắt kết nối khỏi máy chủ");
        }
    }

    /**
     * Kiểm tra gói tin có thuộc nhóm chuyển tiếp tốc độ cao (Zero-Parsing Relay) hay không.
     * Bao gồm: Khung hình màn hình, Sự kiện Chuột/Phím, Tin nhắn Chat, Đồng bộ Clipboard, Truyền File,
     * Quyền điều khiển phiên và Truy vấn Thông tin hệ thống.
     */
    private boolean isRealtimeRelayPacket(PacketType type) {
        return type == PacketType.SCREEN_FRAME
                || type == PacketType.MOUSE_EVENT
                || type == PacketType.KEY_EVENT
                || type == PacketType.CHAT_MESSAGE
                || type == PacketType.CLIPBOARD_SYNC
                || type == PacketType.FILE_TRANSFER
                || type == PacketType.SESSION_PERMISSION
                || type == PacketType.SYSTEM_INFO_REQ
                || type == PacketType.SYSTEM_INFO_RES
                || type == PacketType.PING
                || type == PacketType.PONG
                || type == PacketType.STREAM_CONFIG;
    }

    /**
     * Kỹ thuật Zero-Parsing Relay:
     * Server chỉ đọc đúng mảng byte payload theo độ dài trong Header (5 bytes) từ {@code InputStream}
     * của bên gửi và đẩy thẳng sang {@code OutputStream} của bên nhận mà không giải mã nội dung.
     */
    private void handleZeroParsingRelay(PacketType packetType, int payloadLength) throws IOException {
        byte[] rawPayload = (payloadLength > 0) ? new byte[payloadLength] : Packet.EMPTY_PAYLOAD;
        if (payloadLength > 0) {
            dataInputStream.readFully(rawPayload);
        }

        RelaySession session = this.currentSession;
        if (session == null || !session.isActive()) {
            // Nếu chưa vào phiên hoặc phiên vừa kết thúc thì bỏ qua gói dữ liệu rơi rớt
            return;
        }

        ClientHandler partner = session.getPartnerOf(this);
        if (partner == null || partner.isClosed()) {
            return;
        }

        if (packetType == PacketType.SCREEN_FRAME) {
            // Chuyển tiếp không đồng bộ kiểu gộp khung hình mới nhất (giữ nguyên Zero-Parsing byte[] thô)
            partner.enqueueZeroParsingScreenFrame(rawPayload);
            return;
        }

        try {
            // Chuyển tiếp nguyên vẹn gói tin sang OutputStream của đối tác (đã synchronized trong PacketWriter)
            partner.sendRawPacket(packetType, rawPayload);

            // Cộng dồn tổng số byte đã Relay (gồm 5 bytes Header + N bytes Payload)
            long totalTransferred = Packet.HEADER_SIZE + payloadLength;
            session.addRelayedBytes(totalTransferred);
            relayServer.notifySessionTrafficUpdated(session);
        } catch (IOException e) {
            relayServer.log("Lỗi khi chuyển tiếp gói " + packetType + " tới đối tác " + partner.getClientId() + ": " + e.getMessage());
            relayServer.endSessionByParticipant(this, "Lỗi truyền tải dữ liệu tới đối tác");
        }
    }

    /**
     * Xử lý các gói tin điều khiển (Đăng ký, Ghép cặp, Ngắt phiên).
     */
    private void handleControlPacket(Packet packet) throws IOException {
        switch (packet.getType()) {
            case REGISTER_REQ -> {
                RegisterRequestPayload req = RegisterRequestPayload.fromPacket(packet);
                this.hostname = req.getHostname();
                this.osName = req.getOsName();
                relayServer.registerClient(this);
            }
            case CONNECT_REQ -> {
                ConnectRequestPayload req = ConnectRequestPayload.fromPacket(packet);
                relayServer.handleConnectRequest(this, req);
            }
            case DISCONNECT -> {
                DisconnectPayload req = DisconnectPayload.fromPacket(packet);
                String reason = req.getReason().isBlank()
                        ? ("Đối tác " + getClientId() + " đã chủ động kết thúc phiên")
                        : req.getReason();
                relayServer.endSessionByParticipant(this, reason);
            }
            default -> relayServer.log("Bỏ qua gói tin không mong đợi từ " + getDisplayIdentifier() + ": " + packet.getType());
        }
    }

    /**
     * Gửi một đối tượng {@link Packet} xuống Client này (an toàn đa luồng).
     */
    public void sendPacket(Packet packet) throws IOException {
        if (packetWriter != null && !closed.get()) {
            packetWriter.writePacket(packet);
        }
    }

    /**
     * Gửi trực tiếp loại gói tin và mảng byte payload nguyên bản xuống Client này (an toàn đa luồng).
     */
    public void sendRawPacket(PacketType type, byte[] rawPayload) throws IOException {
        if (packetWriter != null && !closed.get()) {
            packetWriter.writePacket(type, rawPayload);
        }
    }

    /**
     * Đưa mảng byte {@code SCREEN_FRAME} nguyên bản (không giải mã) vào khe chờ gửi tới Client này.
     * Nếu khung hình trước đó chưa kịp đẩy ra Socket, khung cũ tự động bị thay thế bằng khung mới nhất
     * để chống dồn ứ bộ đệm TCP và ngăn hiện tượng treo phiên khi Wi-Fi/4G chập chờn.
     */
    public void enqueueZeroParsingScreenFrame(byte[] rawPayload) {
        if (closed.get() || rawPayload == null) {
            return;
        }
        pendingOutgoingScreenFrame.set(rawPayload);
        if (screenFrameSignal.availablePermits() == 0) {
            screenFrameSignal.release();
        }
    }

    private void startScreenFrameRelayWorker() {
        screenRelayWorkerThread = Thread.ofVirtual()
                .name("relay-screen-flusher-" + remoteAddress)
                .start(() -> {
                    try {
                        while (!closed.get() && !socket.isClosed()) {
                            screenFrameSignal.acquire();
                            if (closed.get() || socket.isClosed()) {
                                break;
                            }
                            byte[] rawFrame = pendingOutgoingScreenFrame.getAndSet(null);
                            if (rawFrame == null) {
                                continue;
                            }
                            RelaySession session = this.currentSession;
                            if (session == null || !session.isActive()) {
                                continue;
                            }
                            try {
                                sendRawPacket(PacketType.SCREEN_FRAME, rawFrame);
                                long totalTransferred = Packet.HEADER_SIZE + rawFrame.length;
                                session.addRelayedBytes(totalTransferred);
                                relayServer.notifySessionTrafficUpdated(session);
                            } catch (IOException e) {
                                if (!closed.get()) {
                                    relayServer.log("Lỗi khi chuyển tiếp gói SCREEN_FRAME tới đối tác "
                                            + getClientId() + ": " + e.getMessage());
                                    relayServer.endSessionByParticipant(this, "Lỗi truyền tải khung hình tới đối tác");
                                }
                                break;
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        pendingOutgoingScreenFrame.set(null);
                    }
                });
    }

    /**
     * Đóng kết nối của Client này và giải phóng toàn bộ tài nguyên liên quan trên Relay Server.
     */
    public void closeAndCleanup(String reason) {
        if (closed.compareAndSet(false, true)) {
            pendingOutgoingScreenFrame.set(null);
            screenFrameSignal.release();
            Thread flusher = screenRelayWorkerThread;
            if (flusher != null) {
                flusher.interrupt();
            }
            try {
                relayServer.handleClientDisconnected(this, reason);
            } finally {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public boolean isClosed() {
        return closed.get() || socket.isClosed();
    }

    public String getClientId() {
        return clientId;
    }

    public void setCredentials(String clientId, String password) {
        this.clientId = clientId;
        this.password = password;
    }

    public String getPassword() {
        return password;
    }

    public String getRemoteAddress() {
        return remoteAddress;
    }

    public String getHostname() {
        return hostname;
    }

    public String getOsName() {
        return osName;
    }

    public LocalDateTime getConnectedAt() {
        return connectedAt;
    }

    public String getFormattedConnectedTime() {
        return connectedAt.format(TIME_FORMATTER);
    }

    public ClientState getState() {
        return state;
    }

    public void setState(ClientState state) {
        this.state = state;
    }

    public RelaySession getCurrentSession() {
        return currentSession;
    }

    public void setCurrentSession(RelaySession currentSession) {
        this.currentSession = currentSession;
        if (currentSession == null) {
            pendingOutgoingScreenFrame.set(null);
        }
    }

    private String getDisplayIdentifier() {
        return (clientId != null) ? ("Client[" + clientId + " @ " + remoteAddress + "]") : ("Client[@" + remoteAddress + "]");
    }
}

