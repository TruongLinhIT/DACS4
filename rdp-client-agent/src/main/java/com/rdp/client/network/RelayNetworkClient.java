package com.rdp.client.network;

import com.rdp.client.host.HostInputExecutor;
import com.rdp.client.host.HostSystemInfoCollector;
import com.rdp.client.host.ScreenCaptureTask;
import com.rdp.common.model.ChatMessagePayload;
import com.rdp.common.model.ClipboardPayload;
import com.rdp.common.model.ConnectRequestPayload;
import com.rdp.common.model.ConnectResponsePayload;
import com.rdp.common.model.CursorPosPayload;
import com.rdp.common.model.DisconnectPayload;
import com.rdp.common.model.FileTransferPayload;
import com.rdp.common.model.FrameAckPayload;
import com.rdp.common.model.KeyEventPayload;
import com.rdp.common.model.MouseActionType;
import com.rdp.common.model.MouseEventPayload;
import com.rdp.common.model.PingPayload;
import com.rdp.common.model.RegisterRequestPayload;
import com.rdp.common.model.RegisterResponsePayload;
import com.rdp.common.model.ScreenRegionPayload;
import com.rdp.common.model.SessionPermissionPayload;
import com.rdp.common.model.StreamConfigPayload;
import com.rdp.common.model.SystemInfoResponsePayload;
import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketReader;
import com.rdp.common.protocol.PacketType;
import com.rdp.common.protocol.PacketWriter;
import javafx.scene.image.Image;

import java.awt.AWTException;
import java.awt.Desktop;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Quản lý kết nối mạng TCP hai chiều giữa {@code rdp-client-agent} và Central Relay Server.
 * <p>
 * Tối ưu hóa chuyên sâu cho mạng di động 4G / WAN có độ trễ cao (kiến trúc TeamViewer / UltraViewer):
 * <ul>
 *   <li>Truyền vùng ảnh thay đổi Dirty-Rectangle ({@code SCREEN_REGION}) + Tách tọa độ chuột ({@code CURSOR_POS}).</li>
 *   <li>Điều khiển luồng đầu-cuối ({@code FRAME_ACK}) chống dồn ứ bộ đệm TCP (Bufferbloat) làm tăng Ping.</li>
 *   <li>Gộp sự kiện di chuột (Mouse-Move Coalescing) không bao giờ làm nghẽn hàng đợi gửi khi mạng yếu.</li>
 * </ul>
 */
public class RelayNetworkClient {

    private static final int SOCKET_CONNECT_TIMEOUT_MS = 5000;
    private static final int STREAM_BUFFER_SIZE = 64 * 1024;
    private static final int SOCKET_IO_BUFFER_SIZE = 64 * 1024;
    private static final long FILE_PROGRESS_THROTTLE_MS = 100L;

    private final RelayClientListener listener;
    private final ExecutorService asyncSenderExecutor = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("rdp-async-sender").factory());
    private final ExecutorService fileTransferExecutor = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("rdp-file-sender").factory());

    private final ScreenCaptureTask screenCaptureTask;
    private HostInputExecutor hostInputExecutor;

    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final AtomicBoolean inActiveSession = new AtomicBoolean(false);
    private final AtomicBoolean loggedFirstIncomingFrame = new AtomicBoolean(false);
    private final AtomicLong connectionAttemptId = new AtomicLong(0L);

    // Bộ gộp (Coalescing) chống ứ đọng hàng đợi trên mạng 4G yếu
    private final AtomicReference<MouseEventPayload> pendingOutgoingMouseMove = new AtomicReference<>();
    private final AtomicBoolean mouseMoveFlushScheduled = new AtomicBoolean(false);
    private final AtomicReference<CursorPosPayload> pendingOutgoingCursorPos = new AtomicReference<>();
    private final AtomicBoolean cursorPosFlushScheduled = new AtomicBoolean(false);
    private final AtomicInteger pendingFrameAckCount = new AtomicInteger(0);
    private final AtomicBoolean frameAckFlushScheduled = new AtomicBoolean(false);

    private volatile long lastMeasuredRttMs = 40L;
    private volatile String currentServerHost = "";
    private volatile int currentServerPort = 0;
    private volatile String lastSyncedClipboardText = "";

    // Quản lý các luồng ghi file đang nhận theo transferId
    private final ConcurrentHashMap<String, OutputStream> incomingFileStreams = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Path> incomingFilePaths = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> incomingFileLastProgressMs = new ConcurrentHashMap<>();

    private volatile Socket socket;
    private volatile PacketReader packetReader;
    private volatile PacketWriter packetWriter;

    private volatile String myClientId = "--- ---";
    private volatile String myPassword = "----";
    private volatile String currentPartnerId = "";
    private volatile boolean actingAsHost = false;

    // Cấu hình bảo mật phía Host (Xác nhận trước khi kết nối & Chỉ cho phép xem màn hình)
    private volatile boolean requireHostConsent = false;
    private volatile boolean hostViewOnlyMode = false;
    private volatile boolean hostConsentApproved = false;

    public RelayNetworkClient(RelayClientListener listener) {
        this.listener = listener;
        this.screenCaptureTask = new ScreenCaptureTask(this);
        try {
            this.hostInputExecutor = new HostInputExecutor();
        } catch (AWTException e) {
            System.err.println("[WARN] Không thể khởi tạo java.awt.Robot: " + e.getMessage());
        }
    }

    /**
     * Kết nối (hoặc chuyển sang Relay Server mới) trên một luồng chạy ngầm.
     * Sử dụng mã thế hệ ({@code connectionAttemptId}) để ngăn các lần kết nối cũ bị timeout
     * ghi đè hoặc đóng nhầm socket của lần kết nối mới hơn.
     */
    public void connectAsync(String host, int port) {
        final String cleanHost = host.trim();
        final long attemptId = connectionAttemptId.incrementAndGet();
        this.currentServerHost = cleanHost;
        this.currentServerPort = port;

        Thread.ofVirtual().name("relay-client-connector-" + attemptId).start(() -> {
            disconnectFromServer();
            if (connectionAttemptId.get() != attemptId) {
                return;
            }
            listener.onConnecting(cleanHost, port);

            Socket newSocket = null;
            try {
                newSocket = new Socket();
                try {
                    // Giữ bộ đệm vừa phải (64 KB) để ngăn tích tụ Bufferbloat hàng giây trên mạng 4G
                    newSocket.setSendBufferSize(SOCKET_IO_BUFFER_SIZE);
                    newSocket.setReceiveBufferSize(SOCKET_IO_BUFFER_SIZE);
                } catch (IOException ignored) {
                }
                newSocket.connect(new InetSocketAddress(cleanHost, port), SOCKET_CONNECT_TIMEOUT_MS);
                if (connectionAttemptId.get() != attemptId) {
                    closeQuietly(newSocket);
                    return;
                }
                newSocket.setTcpNoDelay(true);
                newSocket.setKeepAlive(true);

                DataInputStream dis = new DataInputStream(
                        new BufferedInputStream(newSocket.getInputStream(), STREAM_BUFFER_SIZE));
                DataOutputStream dos = new DataOutputStream(
                        new BufferedOutputStream(newSocket.getOutputStream(), STREAM_BUFFER_SIZE));

                this.socket = newSocket;
                this.packetReader = new PacketReader(dis);
                this.packetWriter = new PacketWriter(dos);
                this.connected.set(true);

                listener.onConnectionStatusChanged(true, "Đã kết nối Relay Server (" + cleanHost + ":" + port + ")");

                // Gửi ngay gói REGISTER_REQ để nhận ID (6 chữ số) và Password (4 chữ số)
                RegisterRequestPayload registerReq = new RegisterRequestPayload();
                this.packetWriter.writePacket(registerReq.toPacket());

                // Bắt đầu vòng lặp đọc gói tin từ Relay Server
                receiveLoop(attemptId, newSocket, this.packetReader);

            } catch (IOException e) {
                closeQuietly(newSocket);
                if (connectionAttemptId.get() == attemptId) {
                    handleNetworkDrop(attemptId, "Không thể kết nối tới " + cleanHost + ":" + port + " (" + e.getMessage() + ")");
                }
            }
        });
    }

    /**
     * Vòng lặp đọc gói tin liên tục từ Relay Server.
     */
    private void receiveLoop(long attemptId, Socket activeSocket, PacketReader reader) {
        try {
            while (connectionAttemptId.get() == attemptId && connected.get() && !activeSocket.isClosed()) {
                Packet packet = reader.readPacket();
                dispatchIncomingPacket(packet);
            }
        } catch (EOFException e) {
            if (connectionAttemptId.get() == attemptId && connected.get()) {
                handleNetworkDrop(attemptId, "Relay Server đã đóng kết nối");
            }
        } catch (IOException e) {
            if (connectionAttemptId.get() == attemptId && connected.get()) {
                handleNetworkDrop(attemptId, "Mất kết nối tới Relay Server: " + e.getMessage());
            }
        } catch (Throwable t) {
            System.err.println("[RelayNetworkClient] [FATAL] Lỗi nghiêm trọng ở luồng nhận gói tin: "
                    + t.getClass().getSimpleName() + ": " + t.getMessage());
            if (connectionAttemptId.get() == attemptId && connected.get()) {
                handleNetworkDrop(attemptId, "Lỗi nghiêm trọng ở luồng nhận dữ liệu: " + t.getClass().getSimpleName());
            }
        }
    }

    /**
     * Phân luồng xử lý gói tin nhận được theo {@link PacketType}.
     */
    private void dispatchIncomingPacket(Packet packet) throws IOException {
        switch (packet.getType()) {
            case REGISTER_RES -> {
                RegisterResponsePayload res = RegisterResponsePayload.fromPacket(packet);
                if (res.isSuccess()) {
                    this.myClientId = res.getClientId();
                    this.myPassword = res.getPassword();
                    listener.onRegistered(this.myClientId, this.myPassword);
                }
            }
            case CONNECT_RES -> {
                ConnectResponsePayload res = ConnectResponsePayload.fromPacket(packet);
                if (!res.isSuccess()) {
                    listener.onConnectFailed(res.getPartnerId(), res.getMessage());
                } else if (res.isHostRole()) {
                    this.currentPartnerId = res.getPartnerId();
                    this.actingAsHost = true;
                    this.inActiveSession.set(true);
                    clearPendingRealtimeQueues();

                    if (this.requireHostConsent) {
                        this.hostConsentApproved = false;
                        sendSessionPermissionAsync(SessionPermissionPayload.waitingConsent());
                        listener.onHostConsentRequested(this.currentPartnerId);
                    } else {
                        this.hostConsentApproved = true;
                        sendSessionPermissionAsync(SessionPermissionPayload.granted(this.hostViewOnlyMode));
                        this.screenCaptureTask.start();
                        listener.onHostSessionStarted(this.currentPartnerId);
                    }
                } else {
                    this.currentPartnerId = res.getPartnerId();
                    this.actingAsHost = false;
                    this.loggedFirstIncomingFrame.set(false);
                    this.inActiveSession.set(true);
                    clearPendingRealtimeQueues();

                    startPingMonitor();
                    listener.onControllerSessionStarted(this.currentPartnerId);
                }
            }
            case SESSION_PERMISSION -> {
                if (inActiveSession.get() && !actingAsHost) {
                    SessionPermissionPayload perm = SessionPermissionPayload.fromPacket(packet);
                    if (!perm.isWaitingForConsent() && !perm.isViewOnly()) {
                        this.lastSyncedClipboardText = "";
                    }
                    listener.onSessionPermissionUpdated(perm);
                }
            }
            case SYSTEM_INFO_REQ -> {
                if (inActiveSession.get() && actingAsHost && hostConsentApproved) {
                    Thread.ofVirtual().name("rdp-sysinfo-collector").start(() -> {
                        try {
                            SystemInfoResponsePayload sysInfo = HostSystemInfoCollector.collectCurrentSystemInfo();
                            Packet sysPacket = sysInfo.toPacket();
                            asyncSenderExecutor.submit(() -> {
                                try {
                                    PacketWriter writer = this.packetWriter;
                                    if (writer != null && inActiveSession.get()) {
                                        writer.writePacket(sysPacket);
                                    }
                                } catch (IOException ignored) {
                                }
                            });
                        } catch (Throwable ignored) {
                        }
                    });
                }
            }
            case SYSTEM_INFO_RES -> {
                if (inActiveSession.get() && !actingAsHost) {
                    SystemInfoResponsePayload sysInfo = SystemInfoResponsePayload.fromPacket(packet);
                    listener.onRemoteSystemInfoReceived(sysInfo);
                }
            }
            case SCREEN_FRAME -> {
                // Dành cho vai trò CONTROLLER: giải mã mảng byte JPEG thành JavaFX Image ngay trên luồng mạng
                if (inActiveSession.get() && !actingAsHost) {
                    byte[] jpegBytes = packet.getPayload();
                    sendFrameAckAsync();
                    if (jpegBytes.length > 0) {
                        try {
                            Image decodedImage = new Image(new ByteArrayInputStream(jpegBytes));
                            if (!decodedImage.isError()) {
                                if (loggedFirstIncomingFrame.compareAndSet(false, true)) {
                                    System.out.printf("[RelayNetworkClient] Đã nhận khung hình đầu tiên: %.0fx%.0f (%.1f KB)%n",
                                            decodedImage.getWidth(), decodedImage.getHeight(), jpegBytes.length / 1024.0);
                                }
                                listener.onScreenFrameReceived(decodedImage, jpegBytes);
                            } else {
                                System.err.println("[RelayNetworkClient] Cảnh báo lỗi giải mã Image: "
                                        + (decodedImage.getException() != null ? decodedImage.getException().getMessage() : "unknown error"));
                            }
                        } catch (Throwable t) {
                            System.err.println("[RelayNetworkClient] Lỗi đọc frame: "
                                    + t.getClass().getSimpleName() + ": " + t.getMessage());
                        }
                    }
                }
            }
            case SCREEN_REGION -> {
                // Giải mã mảnh JPEG vùng thay đổi ngay trên luồng mạng trước khi ghép lên WritableImage
                if (inActiveSession.get() && !actingAsHost) {
                    sendFrameAckAsync();
                    try {
                        ScreenRegionPayload region = ScreenRegionPayload.fromPacket(packet);
                        byte[] patchJpeg = region.getJpegData();
                        if (patchJpeg.length > 0) {
                            Image patchImage = new Image(new ByteArrayInputStream(patchJpeg));
                            if (!patchImage.isError()) {
                                listener.onScreenRegionReceived(
                                        patchImage,
                                        region.getFullWidth(),
                                        region.getFullHeight(),
                                        region.getX(),
                                        region.getY(),
                                        region.getWidth(),
                                        region.getHeight(),
                                        Packet.HEADER_SIZE + packet.getPayloadLength()
                                );
                            }
                        }
                    } catch (Throwable t) {
                        System.err.println("[RelayNetworkClient] Lỗi giải mã vùng SCREEN_REGION: " + t.getMessage());
                    }
                }
            }
            case FRAME_ACK -> {
                if (inActiveSession.get() && actingAsHost) {
                    FrameAckPayload ack = FrameAckPayload.fromPacket(packet);
                    this.screenCaptureTask.onFrameAckReceived(ack.getAckCount());
                }
            }
            case CURSOR_POS -> {
                if (inActiveSession.get() && !actingAsHost) {
                    CursorPosPayload cursorPos = CursorPosPayload.fromPacket(packet);
                    listener.onRemoteCursorMoved(cursorPos.getRatioX(), cursorPos.getRatioY());
                }
            }
            case MOUSE_EVENT -> {
                if (inActiveSession.get() && actingAsHost && hostConsentApproved && !hostViewOnlyMode && hostInputExecutor != null) {
                    MouseEventPayload mouseEvent = MouseEventPayload.fromPacket(packet);
                    hostInputExecutor.executeMouseEvent(mouseEvent);
                }
            }
            case KEY_EVENT -> {
                if (inActiveSession.get() && actingAsHost && hostConsentApproved && !hostViewOnlyMode && hostInputExecutor != null) {
                    KeyEventPayload keyEvent = KeyEventPayload.fromPacket(packet);
                    hostInputExecutor.executeKeyEvent(keyEvent);
                }
            }
            case CHAT_MESSAGE -> {
                if (inActiveSession.get() && (!actingAsHost || hostConsentApproved)) {
                    ChatMessagePayload chatMsg = ChatMessagePayload.fromPacket(packet);
                    listener.onChatMessageReceived(chatMsg);
                }
            }
            case CLIPBOARD_SYNC -> {
                if (inActiveSession.get()) {
                    if (actingAsHost && (!hostConsentApproved || hostViewOnlyMode)) {
                        break;
                    }
                    ClipboardPayload clipboardPayload = ClipboardPayload.fromPacket(packet);
                    String textContent = clipboardPayload.getTextContent();
                    if (textContent != null && !textContent.isEmpty()) {
                        this.lastSyncedClipboardText = textContent;
                        listener.onClipboardSynced(clipboardPayload.getSenderId(), textContent);
                    }
                }
            }
            case FILE_TRANSFER -> {
                if (inActiveSession.get() && (!actingAsHost || hostConsentApproved)) {
                    FileTransferPayload filePayload = FileTransferPayload.fromPacket(packet);
                    handleIncomingFileChunk(filePayload);
                }
            }
            case PING -> {
                if (inActiveSession.get()) {
                    byte[] rawTs = packet.getPayload();
                    asyncSenderExecutor.submit(() -> {
                        try {
                            PacketWriter writer = this.packetWriter;
                            if (writer != null && inActiveSession.get()) {
                                writer.writePacket(PacketType.PONG, rawTs);
                            }
                        } catch (Throwable ignored) {
                        }
                    });
                }
            }
            case PONG -> {
                if (inActiveSession.get() && !actingAsHost) {
                    PingPayload pong = PingPayload.fromPacket(packet);
                    long rttMs = Math.max(0L, (System.nanoTime() - pong.getTimestampNanos()) / 1_000_000L);
                    this.lastMeasuredRttMs = rttMs;
                    listener.onPingLatencyMeasured(rttMs);
                }
            }
            case STREAM_CONFIG -> {
                if (inActiveSession.get() && actingAsHost) {
                    StreamConfigPayload cfg = StreamConfigPayload.fromPacket(packet);
                    if (hostConsentApproved && !this.screenCaptureTask.isRunning()) {
                        this.screenCaptureTask.start();
                    }
                    this.screenCaptureTask.updateStreamConfig(cfg);
                }
            }
            case DISCONNECT -> {
                DisconnectPayload disc = DisconnectPayload.fromPacket(packet);
                handleRemoteSessionDisconnect(disc.getPartnerId(), disc.getReason());
            }
            default -> {
            }
        }
    }

    /**
     * Xử lý quyết định từ Hộp thoại Xác nhận Kết nối 15 giây của chủ máy Host.
     */
    public void submitHostConsentDecision(boolean accepted, boolean viewOnly) {
        if (!inActiveSession.get() || !actingAsHost) {
            return;
        }
        if (accepted) {
            this.hostViewOnlyMode = viewOnly;
            this.hostConsentApproved = true;
            sendSessionPermissionAsync(SessionPermissionPayload.granted(viewOnly));
            this.screenCaptureTask.start();
            listener.onHostSessionStarted(this.currentPartnerId);
        } else {
            stopCurrentSessionLocally("Chủ máy Host đã từ chối yêu cầu điều khiển (hoặc hết thời gian 15 giây xác nhận)");
        }
    }

    public void setHostViewOnlyMode(boolean viewOnly) {
        this.hostViewOnlyMode = viewOnly;
        if (viewOnly && hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        if (connected.get() && inActiveSession.get() && actingAsHost && hostConsentApproved) {
            sendSessionPermissionAsync(SessionPermissionPayload.granted(viewOnly));
        }
    }

    public boolean isHostViewOnlyMode() {
        return hostViewOnlyMode;
    }

    public void setRequireHostConsent(boolean requireConsent) {
        this.requireHostConsent = requireConsent;
    }

    public boolean isRequireHostConsent() {
        return requireHostConsent;
    }

    private void sendSessionPermissionAsync(SessionPermissionPayload payload) {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(payload.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    public void requestRemoteSystemInfoAsync() {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writeEmptyPacket(PacketType.SYSTEM_INFO_REQ);
                }
            } catch (IOException ignored) {
            }
        });
    }

    private void handleIncomingFileChunk(FileTransferPayload payload) {
        String transferId = payload.getTransferId();
        String safeFileName = Paths.get(payload.getFileName()).getFileName().toString();
        long totalSize = payload.getTotalFileSize();

        try {
            switch (payload.getChunkType()) {
                case START -> {
                    Path downloadDir = getReceivedFilesDirectory();
                    Files.createDirectories(downloadDir);
                    Path targetPath = resolveUniqueFilePath(downloadDir, safeFileName);

                    OutputStream out = new BufferedOutputStream(new FileOutputStream(targetPath.toFile()), 64 * 1024);
                    incomingFileStreams.put(transferId, out);
                    incomingFilePaths.put(transferId, targetPath);
                    incomingFileLastProgressMs.put(transferId, System.currentTimeMillis());

                    listener.onFileTransferProgress(safeFileName, 0L, totalSize, true);
                }
                case DATA -> {
                    OutputStream out = incomingFileStreams.get(transferId);
                    if (out != null) {
                        byte[] chunk = payload.getChunkData();
                        if (chunk.length > 0) {
                            out.write(chunk);
                        }
                        long receivedBytes = Math.min(totalSize, payload.getOffset() + chunk.length);
                        long now = System.currentTimeMillis();
                        long last = incomingFileLastProgressMs.getOrDefault(transferId, 0L);
                        if (now - last >= FILE_PROGRESS_THROTTLE_MS || receivedBytes >= totalSize) {
                            incomingFileLastProgressMs.put(transferId, now);
                            listener.onFileTransferProgress(safeFileName, receivedBytes, totalSize, true);
                        }
                    }
                }
                case EOF -> {
                    OutputStream out = incomingFileStreams.remove(transferId);
                    Path savedPath = incomingFilePaths.remove(transferId);
                    incomingFileLastProgressMs.remove(transferId);
                    if (out != null) {
                        out.flush();
                        out.close();
                    }
                    if (savedPath != null) {
                        listener.onFileTransferCompleted(safeFileName, savedPath, totalSize, true);
                    }
                }
            }
        } catch (IOException e) {
            closeIncomingTransferQuietly(transferId);
            listener.onFileTransferError(safeFileName, "Lỗi khi lưu file nhận: " + e.getMessage());
        }
    }

    public static Path getReceivedFilesDirectory() {
        String userHome = System.getProperty("user.home", ".");
        return Paths.get(userHome, "Downloads", "RDP_Received_Files");
    }

    public static void openReceivedFilesDirectory() {
        Thread.ofVirtual().name("rdp-open-received-dir").start(() -> {
            try {
                Path dir = getReceivedFilesDirectory();
                Files.createDirectories(dir);
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(dir.toFile());
                } else {
                    new ProcessBuilder("explorer.exe", dir.toAbsolutePath().toString()).start();
                }
            } catch (Exception ex) {
                System.err.println("[RelayNetworkClient] Không thể mở thư mục file nhận: " + ex.getMessage());
            }
        });
    }

    private static Path resolveUniqueFilePath(Path dir, String fileName) {
        Path candidate = dir.resolve(fileName);
        if (!Files.exists(candidate)) {
            return candidate;
        }
        String baseName = fileName;
        String extension = "";
        int dotIdx = fileName.lastIndexOf('.');
        if (dotIdx > 0) {
            baseName = fileName.substring(0, dotIdx);
            extension = fileName.substring(dotIdx);
        }
        int counter = 1;
        while (Files.exists(candidate)) {
            candidate = dir.resolve(baseName + " (" + counter + ")" + extension);
            counter++;
        }
        return candidate;
    }

    private void closeIncomingTransferQuietly(String transferId) {
        OutputStream out = incomingFileStreams.remove(transferId);
        incomingFilePaths.remove(transferId);
        incomingFileLastProgressMs.remove(transferId);
        if (out != null) {
            try {
                out.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void closeAllIncomingFileStreams() {
        for (String id : incomingFileStreams.keySet()) {
            closeIncomingTransferQuietly(id);
        }
    }

    public void sendChatMessageAsync(String messageText) {
        if (!connected.get() || !inActiveSession.get() || messageText == null || messageText.isBlank()) {
            return;
        }
        String cleanMsg = messageText.trim();
        asyncSenderExecutor.submit(() -> {
            try {
                ChatMessagePayload payload = new ChatMessagePayload(this.myClientId, cleanMsg);
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(payload.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    public void sendClipboardTextAsync(String textContent) {
        if (!connected.get() || !inActiveSession.get() || textContent == null || textContent.isEmpty()) {
            return;
        }
        this.lastSyncedClipboardText = textContent;
        asyncSenderExecutor.submit(() -> {
            try {
                ClipboardPayload payload = new ClipboardPayload(this.myClientId, textContent);
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(payload.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    public void seedLocalClipboardText(String initialText) {
        this.lastSyncedClipboardText = (initialText != null) ? initialText : "";
    }

    public boolean canSyncLocalClipboard() {
        if (!connected.get() || !inActiveSession.get()) {
            return false;
        }
        return !actingAsHost || (hostConsentApproved && !hostViewOnlyMode);
    }

    public void pushLocalClipboardTextIfChanged(String currentText) {
        if (!canSyncLocalClipboard() || currentText == null || currentText.isEmpty()) {
            return;
        }
        if (currentText.equals(this.lastSyncedClipboardText)) {
            return;
        }
        this.lastSyncedClipboardText = currentText;
        asyncSenderExecutor.submit(() -> {
            try {
                ClipboardPayload payload = new ClipboardPayload(this.myClientId, currentText);
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(payload.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    public void sendFileAsync(File file) {
        if (!connected.get() || !inActiveSession.get() || file == null || !file.isFile()) {
            return;
        }

        fileTransferExecutor.submit(() -> {
            String transferId = UUID.randomUUID().toString();
            String fileName = file.getName();
            long totalSize = file.length();

            try {
                PacketWriter writer = this.packetWriter;
                if (writer == null || !connected.get() || !inActiveSession.get()) {
                    return;
                }

                writer.writePacket(FileTransferPayload.start(transferId, fileName, totalSize).toPacket());
                listener.onFileTransferProgress(fileName, 0L, totalSize, false);

                byte[] buffer = new byte[FileTransferPayload.DEFAULT_CHUNK_SIZE];
                long offset = 0L;
                long lastProgressMs = System.currentTimeMillis();

                try (BufferedInputStream fis = new BufferedInputStream(new FileInputStream(file))) {
                    int bytesRead;
                    while (connected.get() && inActiveSession.get() && (bytesRead = fis.read(buffer)) != -1) {
                        byte[] chunkData = (bytesRead == buffer.length)
                                ? buffer
                                : Arrays.copyOf(buffer, bytesRead);

                        FileTransferPayload dataPayload = FileTransferPayload.data(
                                transferId, fileName, totalSize, offset, chunkData);
                        writer.writePacket(dataPayload.toPacket());

                        offset += bytesRead;
                        long now = System.currentTimeMillis();
                        if (now - lastProgressMs >= FILE_PROGRESS_THROTTLE_MS || offset >= totalSize) {
                            lastProgressMs = now;
                            listener.onFileTransferProgress(fileName, offset, totalSize, false);
                        }

                        long filePaceMs = (lastMeasuredRttMs > 100L) ? 24L : 8L;
                        Thread.sleep(filePaceMs);
                    }
                }

                if (connected.get() && inActiveSession.get()) {
                    writer.writePacket(FileTransferPayload.eof(transferId, fileName, totalSize).toPacket());
                    listener.onFileTransferCompleted(fileName, file.toPath(), totalSize, false);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                listener.onFileTransferError(fileName, "Lỗi khi gửi file: " + e.getMessage());
            }
        });
    }

    private void handleRemoteSessionDisconnect(String partnerId, String reason) {
        boolean wasActive = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        clearPendingRealtimeQueues();
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();

        String activePartner = (partnerId != null && !partnerId.isBlank()) ? partnerId : this.currentPartnerId;
        this.currentPartnerId = "";

        if (wasActive) {
            listener.onSessionDisconnected(
                    activePartner,
                    (reason != null && !reason.isBlank()) ? reason : "Đối tác đã ngắt kết nối phiên điều khiển"
            );
        }
    }

    public void stopCurrentSessionLocally(String reason) {
        boolean wasActive = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        clearPendingRealtimeQueues();
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();

        String partner = this.currentPartnerId;
        this.currentPartnerId = "";

        if (wasActive && connected.get()) {
            asyncSenderExecutor.submit(() -> {
                try {
                    DisconnectPayload payload = new DisconnectPayload(partner, reason);
                    PacketWriter writer = this.packetWriter;
                    if (writer != null) {
                        writer.writePacket(payload.toPacket());
                    }
                } catch (IOException ignored) {
                }
            });
        }
    }

    public void requestNewSessionPassword() {
        if (!connected.get()) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null) {
                    writer.writePacket(new RegisterRequestPayload().toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    public void sendConnectRequest(String targetId, String password) {
        if (!connected.get()) {
            listener.onConnectFailed(targetId, "Chưa kết nối tới Central Relay Server.");
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                ConnectRequestPayload payload = new ConnectRequestPayload(targetId, password);
                PacketWriter writer = this.packetWriter;
                if (writer != null) {
                    writer.writePacket(payload.toPacket());
                }
            } catch (IOException e) {
                listener.onConnectFailed(targetId, "Lỗi khi gửi yêu cầu kết nối: " + e.getMessage());
            }
        });
    }

    /**
     * Gửi trực tiếp khung hình JPEG đầy đủ từ luồng {@link ScreenCaptureTask}.
     */
    public void sendScreenFrameSynchronously(byte[] jpegBytes) throws IOException {
        PacketWriter writer = this.packetWriter;
        if (writer != null && connected.get() && inActiveSession.get() && hostConsentApproved) {
            writer.writePacket(PacketType.SCREEN_FRAME, jpegBytes);
        }
    }

    /**
     * Gửi trực tiếp vùng ảnh thay đổi (Dirty-Rectangle) từ luồng {@link ScreenCaptureTask}.
     */
    public void sendScreenRegionSynchronously(ScreenRegionPayload region) throws IOException {
        PacketWriter writer = this.packetWriter;
        if (writer != null && connected.get() && inActiveSession.get() && hostConsentApproved && region != null) {
            writer.writePacket(region.toPacket());
        }
    }

    /**
     * Gửi tọa độ con trỏ chuột 8 bytes từ Host sang Controller với cơ chế gộp gói (Coalescing).
     */
    public void sendCursorPosAsync(CursorPosPayload cursorPos) {
        if (!connected.get() || !inActiveSession.get() || !hostConsentApproved || cursorPos == null) {
            return;
        }
        pendingOutgoingCursorPos.set(cursorPos);
        scheduleCursorPosFlush();
    }

    private void scheduleCursorPosFlush() {
        if (!cursorPosFlushScheduled.compareAndSet(false, true)) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            cursorPosFlushScheduled.set(false);
            CursorPosPayload latest = pendingOutgoingCursorPos.getAndSet(null);
            if (latest != null && connected.get() && inActiveSession.get() && hostConsentApproved) {
                try {
                    PacketWriter writer = this.packetWriter;
                    if (writer != null) {
                        writer.writePacket(latest.toPacket());
                    }
                } catch (IOException ignored) {
                }
            }
            if (pendingOutgoingCursorPos.get() != null) {
                scheduleCursorPosFlush();
            }
        });
    }

    private void sendFrameAckAsync() {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        pendingFrameAckCount.incrementAndGet();
        scheduleFrameAckFlush();
    }

    private void scheduleFrameAckFlush() {
        if (!frameAckFlushScheduled.compareAndSet(false, true)) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            frameAckFlushScheduled.set(false);
            int count = pendingFrameAckCount.getAndSet(0);
            if (count > 0 && connected.get() && inActiveSession.get()) {
                try {
                    PacketWriter writer = this.packetWriter;
                    if (writer != null) {
                        writer.writePacket(new FrameAckPayload(count).toPacket());
                    }
                } catch (IOException ignored) {
                }
            }
            if (pendingFrameAckCount.get() > 0) {
                scheduleFrameAckFlush();
            }
        });
    }

    /**
     * Gửi sự kiện chuột từ cửa sổ {@code RemoteSessionStage} của Controller.
     * Gộp các sự kiện {@code MOVE} liên tiếp (chỉ giữ tọa độ mới nhất) để không bao giờ gây ứ đọng hàng đợi trên mạng 4G,
     * đồng thời luôn xả tọa độ mới nhất trước khi thực thi {@code PRESS}/{@code RELEASE}/{@code WHEEL} theo thứ tự FIFO.
     */
    public void sendMouseEventAsync(MouseEventPayload mouseEvent) {
        if (!connected.get() || !inActiveSession.get() || mouseEvent == null) {
            return;
        }
        if (mouseEvent.getActionType() == MouseActionType.MOVE) {
            pendingOutgoingMouseMove.set(mouseEvent);
            scheduleMouseMoveFlush();
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    MouseEventPayload latestMove = pendingOutgoingMouseMove.getAndSet(null);
                    if (latestMove != null) {
                        writer.writePacket(latestMove.toPacket());
                    }
                    writer.writePacket(mouseEvent.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    private void scheduleMouseMoveFlush() {
        if (!mouseMoveFlushScheduled.compareAndSet(false, true)) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            mouseMoveFlushScheduled.set(false);
            MouseEventPayload latest = pendingOutgoingMouseMove.getAndSet(null);
            if (latest != null && connected.get() && inActiveSession.get()) {
                try {
                    PacketWriter writer = this.packetWriter;
                    if (writer != null) {
                        writer.writePacket(latest.toPacket());
                    }
                } catch (IOException ignored) {
                }
            }
            if (pendingOutgoingMouseMove.get() != null) {
                scheduleMouseMoveFlush();
            }
        });
    }

    /**
     * Gửi sự kiện bàn phím từ cửa sổ {@code RemoteSessionStage} theo đúng thứ tự FIFO.
     */
    public void sendKeyEventAsync(KeyEventPayload keyEvent) {
        if (!connected.get() || !inActiveSession.get() || keyEvent == null) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    MouseEventPayload latestMove = pendingOutgoingMouseMove.getAndSet(null);
                    if (latestMove != null) {
                        writer.writePacket(latestMove.toPacket());
                    }
                    writer.writePacket(keyEvent.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    public void sendReleaseAllModifiersAsync() {
        sendKeyEventAsync(KeyEventPayload.release(0));
    }

    public void sendSpecialShortcutAsync(int shortcutCode) {
        sendKeyEventAsync(KeyEventPayload.press(shortcutCode));
    }

    public void sendStreamConfigAsync(StreamConfigPayload config) {
        if (!connected.get() || !inActiveSession.get() || config == null) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(config.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    private void startPingMonitor() {
        Thread.ofVirtual().name("rdp-ping-monitor").start(() -> {
            while (connected.get() && inActiveSession.get() && !actingAsHost) {
                try {
                    asyncSenderExecutor.submit(() -> {
                        try {
                            PacketWriter writer = this.packetWriter;
                            if (writer != null && connected.get() && inActiveSession.get()) {
                                writer.writePacket(PingPayload.now().toPingPacket());
                            }
                        } catch (IOException ignored) {
                        }
                    });
                    Thread.sleep(1500L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    private void clearPendingRealtimeQueues() {
        pendingOutgoingMouseMove.set(null);
        mouseMoveFlushScheduled.set(false);
        pendingOutgoingCursorPos.set(null);
        cursorPosFlushScheduled.set(false);
        pendingFrameAckCount.set(0);
        frameAckFlushScheduled.set(false);
    }

    private void handleNetworkDrop(long attemptId, String statusMessage) {
        if (connectionAttemptId.get() != attemptId) {
            return;
        }
        boolean wasConnected = connected.getAndSet(false);
        boolean wasInSession = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        clearPendingRealtimeQueues();
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();
        closeSocketQuietly();

        if (wasInSession) {
            listener.onSessionDisconnected(currentPartnerId, "Mất kết nối tới Relay Server");
        }
        if (wasConnected || !statusMessage.isEmpty()) {
            listener.onConnectionStatusChanged(false, statusMessage);
        }
    }

    public void disconnectFromServer() {
        connected.set(false);
        inActiveSession.set(false);
        this.hostConsentApproved = false;
        clearPendingRealtimeQueues();
        this.currentPartnerId = "";
        this.myClientId = "--- ---";
        this.myPassword = "----";
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();
        closeSocketQuietly();
    }

    public void shutdown() {
        connectionAttemptId.incrementAndGet();
        stopCurrentSessionLocally("Ứng dụng Client đóng");
        disconnectFromServer();
        asyncSenderExecutor.shutdownNow();
        fileTransferExecutor.shutdownNow();
    }

    private void closeQuietly(Socket s) {
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void closeSocketQuietly() {
        Socket s = this.socket;
        this.socket = null;
        this.packetReader = null;
        this.packetWriter = null;
        closeQuietly(s);
    }

    public boolean isConnected() {
        return connected.get();
    }

    public boolean isInActiveSession() {
        return inActiveSession.get();
    }

    public String getMyClientId() {
        return myClientId;
    }

    public String getMyPassword() {
        return myPassword;
    }

    public String getCurrentServerHost() {
        return currentServerHost;
    }

    public int getCurrentServerPort() {
        return currentServerPort;
    }
}
