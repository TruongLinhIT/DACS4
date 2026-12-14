package com.rdp.client.network;

import com.rdp.client.host.HostInputExecutor;
import com.rdp.client.host.HostSystemInfoCollector;
import com.rdp.client.host.ScreenCaptureTask;
import com.rdp.common.model.ChatMessagePayload;
import com.rdp.common.model.ClipboardPayload;
import com.rdp.common.model.ConnectRequestPayload;
import com.rdp.common.model.ConnectResponsePayload;
import com.rdp.common.model.DisconnectPayload;
import com.rdp.common.model.FileTransferPayload;
import com.rdp.common.model.KeyEventPayload;
import com.rdp.common.model.MouseEventPayload;
import com.rdp.common.model.PingPayload;
import com.rdp.common.model.RegisterRequestPayload;
import com.rdp.common.model.RegisterResponsePayload;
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
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Quản lý kết nối mạng TCP hai chiều giữa {@code rdp-client-agent} và Central Relay Server.
 * <p>
 * Tích hợp đầy đủ:
 * <ul>
 *   <li>Xác nhận kết nối từ chủ máy 15 giây (Host Consent Dialog) &amp; Quyền "Chỉ Xem" (View-Only Authorization).</li>
 *   <li>Truy vấn Thông tin Hệ thống Đối tác từ xa ({@code SYSTEM_INFO_REQ} / {@code SYSTEM_INFO_RES}).</li>
 *   <li>Truyền hình ảnh JPEG 0.6f, điều khiển Chuột/Phím, Chat trực tiếp, Đồng bộ Clipboard và Truyền File 32KB.</li>
 * </ul>
 */
public class RelayNetworkClient {

    private static final int SOCKET_CONNECT_TIMEOUT_MS = 5000;
    private static final int STREAM_BUFFER_SIZE = 64 * 1024;
    private static final int SOCKET_IO_BUFFER_SIZE = 256 * 1024;
    private static final long FILE_PROGRESS_THROTTLE_MS = 100L;
    private static final long SYSTEM_INFO_COOLDOWN_MS = 1000L;

    private final RelayClientListener listener;
    private final ExecutorService asyncSenderExecutor = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("rdp-async-sender").factory());
    private final ExecutorService fileTransferExecutor = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("rdp-file-sender").factory());
    private final AtomicReference<byte[]> pendingOutgoingScreenFrame = new AtomicReference<>();
    private final Semaphore outgoingScreenFrameSignal = new Semaphore(0);
    private final AtomicBoolean screenFrameWriteInFlight = new AtomicBoolean(false);
    private final AtomicBoolean clientShutDown = new AtomicBoolean(false);
    private final ScreenCaptureTask screenCaptureTask;
    private HostInputExecutor hostInputExecutor;

    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final AtomicBoolean inActiveSession = new AtomicBoolean(false);
    private final AtomicBoolean loggedFirstIncomingFrame = new AtomicBoolean(false);
    private final AtomicLong connectionAttemptId = new AtomicLong(0L);
    private final AtomicLong sessionGeneration = new AtomicLong(0L);
    private final AtomicLong lastSystemInfoRequestMs = new AtomicLong(0L);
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
        startOutgoingScreenFrameWorker();
    }

    /**
     * Luồng ảo chuyên gửi gói {@code SCREEN_FRAME} mới nhất ra Socket trên máy Host.
     * Tách biệt khỏi luồng chụp {@link ScreenCaptureTask} để tránh nghẽn chụp/nén và chỉ giữ khung hình mới nhất.
     */
    private void startOutgoingScreenFrameWorker() {
        Thread.ofVirtual().name("rdp-screen-sender").start(() -> {
            try {
                while (!clientShutDown.get()) {
                    outgoingScreenFrameSignal.acquire();
                    if (clientShutDown.get()) {
                        break;
                    }
                    byte[] frameBytes = pendingOutgoingScreenFrame.getAndSet(null);
                    if (frameBytes == null || frameBytes.length == 0) {
                        continue;
                    }
                    PacketWriter writer = this.packetWriter;
                    if (writer != null && connected.get() && inActiveSession.get() && hostConsentApproved) {
                        screenFrameWriteInFlight.set(true);
                        try {
                            writer.writePacket(PacketType.SCREEN_FRAME, frameBytes);
                        } catch (IOException e) {
                            if (connected.get() && inActiveSession.get()) {
                                System.err.println("[RelayNetworkClient] Lỗi gửi SCREEN_FRAME: " + e.getMessage());
                            }
                        } finally {
                            screenFrameWriteInFlight.set(false);
                        }
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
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
                newSocket.connect(new InetSocketAddress(cleanHost, port), SOCKET_CONNECT_TIMEOUT_MS);
                if (connectionAttemptId.get() != attemptId) {
                    closeQuietly(newSocket);
                    return;
                }
                newSocket.setTcpNoDelay(true);
                newSocket.setKeepAlive(true);
                try {
                    newSocket.setSendBufferSize(SOCKET_IO_BUFFER_SIZE);
                    newSocket.setReceiveBufferSize(SOCKET_IO_BUFFER_SIZE);
                } catch (IOException ignored) {
                }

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
                    // Máy hiện tại đóng vai trò là HOST (Bị điều khiển)
                    this.sessionGeneration.incrementAndGet();
                    this.currentPartnerId = res.getPartnerId();
                    this.actingAsHost = true;
                    this.inActiveSession.set(true);

                    if (this.requireHostConsent) {
                        // Chờ chủ máy xác nhận trong 15 giây (chưa phát màn hình, chưa cho phép chuột/phím)
                        this.hostConsentApproved = false;
                        sendSessionPermissionAsync(SessionPermissionPayload.waitingConsent());
                        listener.onHostConsentRequested(this.currentPartnerId);
                    } else {
                        // Vào phiên ngay và gửi thông báo quyền hiện tại (Cho phép ĐK hoặc Chỉ xem)
                        this.hostConsentApproved = true;
                        sendSessionPermissionAsync(SessionPermissionPayload.granted(this.hostViewOnlyMode));
                        this.screenCaptureTask.start();
                        listener.onHostSessionStarted(this.currentPartnerId);
                    }
                } else {
                    // Máy hiện tại đóng vai trò là CONTROLLER (Điều khiển)
                    long mySessionGen = this.sessionGeneration.incrementAndGet();
                    this.lastSystemInfoRequestMs.set(0L);
                    this.currentPartnerId = res.getPartnerId();
                    this.actingAsHost = false;
                    this.loggedFirstIncomingFrame.set(false);
                    this.inActiveSession.set(true);

                    // Bắt đầu đo độ trễ mạng (RTT Ping) định kỳ tới Host qua Relay Server (gắn theo mã thế hệ phiên)
                    startPingMonitor(mySessionGen);

                    // Mở cửa sổ RemoteSessionStage
                    listener.onControllerSessionStarted(this.currentPartnerId);
                }
            }
            case SESSION_PERMISSION -> {
                if (inActiveSession.get() && !actingAsHost) {
                    SessionPermissionPayload perm = SessionPermissionPayload.fromPacket(packet);
                    if (!perm.isWaitingForConsent() && !perm.isViewOnly()) {
                        // Reset bộ nhớ tạm đã đồng bộ để MainStage đẩy Clipboard JavaFX mới nhất sang Host
                        this.lastSyncedClipboardText = "";
                    }
                    listener.onSessionPermissionUpdated(perm);
                }
            }
            case SYSTEM_INFO_REQ -> {
                if (inActiveSession.get() && actingAsHost && hostConsentApproved) {
                    // Thu thập thông tin hệ thống trên Virtual Thread riêng để tránh chặn asyncSenderExecutor (Ping/Chat)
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
            case MOUSE_EVENT -> {
                // Dành cho vai trò HOST: chỉ thực thi khi đã được chủ máy chấp nhận và KHÔNG ở chế độ "Chỉ xem"
                if (inActiveSession.get() && actingAsHost && hostConsentApproved && !hostViewOnlyMode && hostInputExecutor != null) {
                    MouseEventPayload mouseEvent = MouseEventPayload.fromPacket(packet);
                    hostInputExecutor.executeMouseEvent(mouseEvent);
                }
            }
            case KEY_EVENT -> {
                // Dành cho vai trò HOST: chỉ thực thi khi đã được chủ máy chấp nhận và KHÔNG ở chế độ "Chỉ xem"
                if (inActiveSession.get() && actingAsHost && hostConsentApproved && !hostViewOnlyMode && hostInputExecutor != null) {
                    KeyEventPayload keyEvent = KeyEventPayload.fromPacket(packet);
                    hostInputExecutor.executeKeyEvent(keyEvent);
                }
            }
            case CHAT_MESSAGE -> {
                if (inActiveSession.get()) {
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
                        // Không gọi AWT WClipboard trên luồng mạng (tránh deadlock với JavaFX/FileChooser trên Windows);
                        // giao hoàn toàn cho listener cập nhật an toàn qua JavaFX Clipboard trên Platform.runLater().
                        this.lastSyncedClipboardText = textContent;
                        listener.onClipboardSynced(clipboardPayload.getSenderId(), textContent);
                    }
                }
            }
            case FILE_TRANSFER -> {
                if (inActiveSession.get()) {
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
                    listener.onPingLatencyMeasured(rttMs);
                }
            }
            case STREAM_CONFIG -> {
                if (inActiveSession.get() && actingAsHost) {
                    StreamConfigPayload cfg = StreamConfigPayload.fromPacket(packet);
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
     *
     * @param accepted {@code true} nếu chủ máy bấm "Đồng ý", {@code false} nếu bấm "Từ chối" hoặc hết 15 giây
     * @param viewOnly {@code true} nếu chủ máy chỉ cho phép xem màn hình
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

    /**
     * Cập nhật chế độ "Chỉ cho phép xem màn hình" (View-Only Authorization) từ phía chủ máy Host.
     * Nếu đang trong phiên, lập tức đồng bộ trạng thái sang máy Controller.
     */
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

    /**
     * Dành cho vai trò CONTROLLER: Gửi gói {@code SYSTEM_INFO_REQ} yêu cầu lấy thông tin hệ thống của máy Host.
     * Có giới hạn tối thiểu 1 giây giữa 2 lần yêu cầu để tránh spam làm quá tải máy Host.
     */
    public void requestRemoteSystemInfoAsync() {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        long now = System.currentTimeMillis();
        long prev = lastSystemInfoRequestMs.get();
        if (now - prev < SYSTEM_INFO_COOLDOWN_MS || !lastSystemInfoRequestMs.compareAndSet(prev, now)) {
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

    /**
     * Xử lý nhận từng phân mảnh file ({@code START}, {@code DATA}, {@code EOF}) và lưu vào thư mục Downloads.
     */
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

    /**
     * Mở thư mục lưu File đã nhận ({@code Downloads/RDP_Received_Files}) trong trình quản lý tệp hệ thống.
     */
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

    /**
     * Gửi tin nhắn Chat trực tiếp trong phiên tới đối tác.
     */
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

    /**
     * Gửi nội dung văn bản trong Clipboard sang máy đối tác.
     */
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

    /**
     * Khởi tạo giá trị mốc Clipboard hiện tại (đọc từ JavaFX Clipboard trên luồng UI) để tránh gửi lặp lại.
     */
    public void seedLocalClipboardText(String initialText) {
        this.lastSyncedClipboardText = (initialText != null) ? initialText : "";
    }

    /**
     * Kiểm tra phiên hiện tại có được phép đồng bộ Clipboard đi hay không.
     */
    public boolean canSyncLocalClipboard() {
        if (!connected.get() || !inActiveSession.get()) {
            return false;
        }
        return !actingAsHost || (hostConsentApproved && !hostViewOnlyMode);
    }

    /**
     * Đẩy nội dung văn bản đọc từ JavaFX Clipboard sang đối tác nếu khác với nội dung đồng bộ gần nhất.
     * Gửi tuần tự qua {@code asyncSenderExecutor} nên luôn đến trước tổ hợp {@code Ctrl+V}.
     */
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

    /**
     * Truyền một File sang máy đối tác qua Relay Server theo từng phân mảnh 32 KB (Chunked File Transfer).
     * Thực thi tuần tự trên {@code fileTransferExecutor} và điều tiết 10ms/chunk để không làm đơ hình/chuột/phím.
     */
    public void sendFileAsync(File file) {
        if (!connected.get() || !inActiveSession.get() || file == null || !file.isFile()) {
            return;
        }
        final long mySessionGen = sessionGeneration.get();

        fileTransferExecutor.submit(() -> {
            String transferId = UUID.randomUUID().toString();
            String fileName = file.getName();
            long totalSize = file.length();

            try {
                PacketWriter writer = this.packetWriter;
                if (writer == null || !connected.get() || !inActiveSession.get() || sessionGeneration.get() != mySessionGen) {
                    return;
                }

                // 1. Gửi gói START
                writer.writePacket(FileTransferPayload.start(transferId, fileName, totalSize).toPacket());
                listener.onFileTransferProgress(fileName, 0L, totalSize, false);

                // 2. Đọc và gửi từng chunk 32 KB (điều tiết tiến trình UI & nhường băng thông cho màn hình/chuột/phím)
                byte[] buffer = new byte[FileTransferPayload.DEFAULT_CHUNK_SIZE];
                long offset = 0L;
                long lastProgressMs = System.currentTimeMillis();

                try (BufferedInputStream fis = new BufferedInputStream(new FileInputStream(file))) {
                    int bytesRead;
                    while (connected.get() && inActiveSession.get()
                            && sessionGeneration.get() == mySessionGen
                            && (bytesRead = fis.read(buffer)) != -1) {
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

                        // Điều tiết 10ms giữa các chunk (~3 MB/s) để giữ hình ảnh, chuột, phím và Ping luôn mượt
                        Thread.sleep(10L);
                    }
                }

                // 3. Gửi gói EOF hoàn tất (chỉ khi vẫn còn thuộc đúng phiên đã bắt đầu gửi file)
                if (connected.get() && inActiveSession.get() && sessionGeneration.get() == mySessionGen) {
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

    /**
     * Xử lý khi nhận gói {@code DISCONNECT} từ phía đối tác hoặc từ Relay Server.
     */
    private void handleRemoteSessionDisconnect(String partnerId, String reason) {
        sessionGeneration.incrementAndGet();
        boolean wasActive = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        pendingOutgoingScreenFrame.set(null);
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

    /**
     * Chủ động ngắt phiên điều khiển hiện tại (từ nút "Dừng chia sẻ ngay" của Host hoặc "Ngắt kết nối" của Controller).
     */
    public void stopCurrentSessionLocally(String reason) {
        sessionGeneration.incrementAndGet();
        boolean wasActive = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        pendingOutgoingScreenFrame.set(null);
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

    /**
     * Yêu cầu Relay Server đổi mật khẩu phiên 4 số mới.
     */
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

    /**
     * Gửi yêu cầu kết nối điều khiển tới ID đối tác kèm mật khẩu.
     */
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
     * Kiểm tra luồng gửi khung hình đang bận đẩy khung trước xuống Socket hay không.
     */
    public boolean isScreenFrameSendInFlight() {
        return screenFrameWriteInFlight.get() || pendingOutgoingScreenFrame.get() != null;
    }

    /**
     * Đưa khung hình JPEG mới nhất vào khe gửi bất đồng bộ (chỉ giữ khung mới nhất, không làm treo luồng chụp).
     */
    public void submitScreenFrame(byte[] jpegBytes) {
        if (jpegBytes == null || jpegBytes.length == 0 || !connected.get() || !inActiveSession.get() || !hostConsentApproved) {
            return;
        }
        if (pendingOutgoingScreenFrame.getAndSet(jpegBytes) == null) {
            outgoingScreenFrameSignal.release();
        }
    }

    /**
     * Gửi trực tiếp khung hình JPEG từ luồng {@link ScreenCaptureTask}.
     */
    public void sendScreenFrameSynchronously(byte[] jpegBytes) throws IOException {
        PacketWriter writer = this.packetWriter;
        if (writer != null && connected.get() && inActiveSession.get() && hostConsentApproved) {
            writer.writePacket(PacketType.SCREEN_FRAME, jpegBytes);
        }
    }

    /**
     * Gửi sự kiện chuột từ cửa sổ {@code RemoteSessionStage} của Controller.
     */
    public void sendMouseEventAsync(MouseEventPayload mouseEvent) {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(mouseEvent.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    /**
     * Gửi sự kiện bàn phím từ cửa sổ {@code RemoteSessionStage} của Controller.
     */
    public void sendKeyEventAsync(KeyEventPayload keyEvent) {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        asyncSenderExecutor.submit(() -> {
            try {
                PacketWriter writer = this.packetWriter;
                if (writer != null && inActiveSession.get()) {
                    writer.writePacket(keyEvent.toPacket());
                }
            } catch (IOException ignored) {
            }
        });
    }

    /**
     * Gửi tín hiệu yêu cầu máy Host nhả toàn bộ các phím đang bị giữ (chống kẹt phím Modifier khi mất focus).
     */
    public void sendReleaseAllModifiersAsync() {
        sendKeyEventAsync(KeyEventPayload.release(0));
    }

    /**
     * Gửi mã phím tắt hệ thống đặc biệt (ví dụ: {@link KeyEventPayload#SHORTCUT_WIN_D}) sang máy Host.
     */
    public void sendSpecialShortcutAsync(int shortcutCode) {
        sendKeyEventAsync(KeyEventPayload.press(shortcutCode));
    }

    /**
     * Gửi cấu hình chất lượng luồng màn hình ({@link StreamConfigPayload}) sang máy Host.
     */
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

    /**
     * Khởi chạy luồng ảo gửi gói {@code PING} mỗi 1.5 giây để đo độ trễ RTT thực tế từ Controller tới Host qua Relay Server.
     * Gắn với {@code mySessionGen} để đảm bảo khi kết thúc phiên và mở phiên mới nhanh sẽ không bao giờ bị trùng luồng Ping.
     */
    private void startPingMonitor(long mySessionGen) {
        Thread.ofVirtual().name("rdp-ping-monitor-" + mySessionGen).start(() -> {
            while (connected.get() && inActiveSession.get() && !actingAsHost && sessionGeneration.get() == mySessionGen) {
                try {
                    asyncSenderExecutor.submit(() -> {
                        try {
                            PacketWriter writer = this.packetWriter;
                            if (writer != null && connected.get() && inActiveSession.get() && sessionGeneration.get() == mySessionGen) {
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

    private void handleNetworkDrop(long attemptId, String statusMessage) {
        if (connectionAttemptId.get() != attemptId) {
            return;
        }
        sessionGeneration.incrementAndGet();
        boolean wasConnected = connected.getAndSet(false);
        boolean wasInSession = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        pendingOutgoingScreenFrame.set(null);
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

    /**
     * Đóng hoàn toàn kết nối TCP tới Relay Server và giải phóng phím/luồng đang hoạt động.
     */
    public void disconnectFromServer() {
        sessionGeneration.incrementAndGet();
        connected.set(false);
        inActiveSession.set(false);
        this.hostConsentApproved = false;
        pendingOutgoingScreenFrame.set(null);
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
        clientShutDown.set(true);
        connectionAttemptId.incrementAndGet();
        stopCurrentSessionLocally("Ứng dụng Client đóng");
        disconnectFromServer();
        pendingOutgoingScreenFrame.set(null);
        outgoingScreenFrameSignal.release();
        if (hostInputExecutor != null) {
            hostInputExecutor.shutdown();
        }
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
