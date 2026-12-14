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
import com.rdp.common.model.MouseActionType;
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
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Quản lý kết nối mạng TCP hai chiều giữa {@code rdp-client-agent} và Central Relay Server.
 * <p>
 * Kiến trúc chống đơ/nghẽn mạng chuyên dụng cho WAN / Cloud VPS:
 * <ul>
 *   <li><b>Single Dedicated Priority Socket Writer ({@code rdp-socket-writer})</b>: Chỉ dùng duy nhất 1 Platform Thread
 *       ghi xuống {@link PacketWriter} cho mỗi kết nối (triệt tiêu hoàn toàn hiện tượng nhiều Virtual Thread tranh khóa
 *       {@code synchronized} gây ghim luồng trên Java 21–23), phân quyền ưu tiên 3 tầng:
 *       (1) Gói điều khiển/chuột/phím/Ping/SysInfo/Chat khẩn cấp &rarr; (2) Khung hình mới nhất &rarr; (3) Chunk File 32KB đan xen.</li>
 *   <li><b>Non-Blocking Socket Reader ({@code rdp-socket-reader})</b>: Luồng đọc TCP không bao giờ giải mã JPEG hay gọi JNI
 *       {@code java.awt.Robot} trực tiếp, triệt tiêu Head-of-Line Blocking giúp {@code SYSTEM_INFO_RES}, {@code PONG},
 *       {@code CHAT} và {@code SCREEN_FRAME} luôn thông suốt.</li>
 *   <li><b>Background Latest-Frame Decoder ({@code rdp-frame-decoder})</b>: Giải mã JPEG sang JavaFX {@link Image} trên
 *       luồng nền riêng biệt và tự động bỏ qua khung cũ nếu mạng dồn cục.</li>
 * </ul>
 */
public class RelayNetworkClient {

    private static final int SOCKET_CONNECT_TIMEOUT_MS = 5000;
    private static final int STREAM_BUFFER_SIZE = 64 * 1024;
    private static final long FILE_PROGRESS_THROTTLE_MS = 100L;
    private static final int FILE_QUEUE_CAPACITY = 6;
    private static final int MAX_IN_FLIGHT_FRAMES = 2;
    private static final long IN_FLIGHT_FRAME_TIMEOUT_MS = 1200L;

    private final RelayClientListener listener;
    private final ExecutorService fileTransferExecutor = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("rdp-file-reader").factory());
    private final AtomicBoolean clientShutDown = new AtomicBoolean(false);
    private final ScreenCaptureTask screenCaptureTask;
    private HostInputExecutor hostInputExecutor;

    // Hàng đợi giải mã khung hình phía Controller (tách hoàn toàn khỏi luồng đọc Socket)
    private final AtomicReference<byte[]> latestInboundJpegFrame = new AtomicReference<>();
    private final Semaphore inboundFrameDecodeSignal = new Semaphore(0);

    // Hàng đợi thực thi Chuột/Phím phía Host (tách hoàn toàn JNI Robot khỏi luồng đọc Socket)
    private final ConcurrentLinkedQueue<Object> discreteHostInputQueue = new ConcurrentLinkedQueue<>();
    private final AtomicReference<MouseEventPayload> latestInboundMouseMove = new AtomicReference<>();
    private final Semaphore hostInputSignal = new Semaphore(0);

    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final AtomicBoolean inActiveSession = new AtomicBoolean(false);
    private final AtomicBoolean loggedFirstIncomingFrame = new AtomicBoolean(false);
    private final AtomicLong connectionAttemptId = new AtomicLong(0L);
    private final AtomicLong sessionEpoch = new AtomicLong(0L);
    private final AtomicInteger inFlightScreenFrames = new AtomicInteger(0);
    private volatile long lastScreenFrameSentMs = 0L;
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
    private volatile ConnectionWriter activeWriter;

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
        startInboundFrameDecoderWorker();
        startHostInputWorker();
    }

    /**
     * Luồng nền chuyên giải mã mảng byte JPEG mới nhất sang JavaFX {@link Image} cho vai trò Controller.
     * Giúp luồng đọc Socket luôn rỗng bộ đệm TCP, không bao giờ làm nghẽn {@code SYSTEM_INFO_RES} hay {@code PONG}.
     */
    private void startInboundFrameDecoderWorker() {
        Thread.ofPlatform().daemon(true).name("rdp-frame-decoder").start(() -> {
            while (!clientShutDown.get()) {
                try {
                    inboundFrameDecodeSignal.acquire();
                    if (clientShutDown.get()) {
                        break;
                    }
                    byte[] jpegBytes = latestInboundJpegFrame.getAndSet(null);
                    if (jpegBytes == null || jpegBytes.length == 0 || !inActiveSession.get() || actingAsHost) {
                        continue;
                    }
                    try {
                        Image decodedImage = new Image(new ByteArrayInputStream(jpegBytes));
                        if (!decodedImage.isError()) {
                            if (inActiveSession.get() && !actingAsHost) {
                                if (loggedFirstIncomingFrame.compareAndSet(false, true)) {
                                    System.out.printf("[RelayNetworkClient] Đã nhận khung hình đầu tiên: %.0fx%.0f (%.1f KB)%n",
                                            decodedImage.getWidth(), decodedImage.getHeight(), jpegBytes.length / 1024.0);
                                }
                                listener.onScreenFrameReceived(decodedImage, jpegBytes);
                            }
                        } else {
                            System.err.println("[RelayNetworkClient] Cảnh báo lỗi giải mã Image: "
                                    + (decodedImage.getException() != null ? decodedImage.getException().getMessage() : "unknown error"));
                        }
                    } catch (Throwable t) {
                        System.err.println("[RelayNetworkClient] Lỗi giải mã frame: "
                                + t.getClass().getSimpleName() + ": " + t.getMessage());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    /**
     * Luồng nền chuyên thực thi thao tác {@link java.awt.Robot} trên máy Host.
     * Gộp toàn bộ các sự kiện di chuột bị dồn cục thành 1 vị trí mới nhất và giữ nguyên thứ tự click/phím.
     */
    private void startHostInputWorker() {
        Thread.ofPlatform().daemon(true).name("rdp-host-input").start(() -> {
            while (!clientShutDown.get()) {
                try {
                    hostInputSignal.acquire();
                    if (clientShutDown.get()) {
                        break;
                    }
                    while (!clientShutDown.get()) {
                        boolean didWork = false;
                        Object discreteEvent;
                        while ((discreteEvent = discreteHostInputQueue.poll()) != null) {
                            didWork = true;
                            if (hostInputExecutor != null && inActiveSession.get()
                                    && actingAsHost && hostConsentApproved && !hostViewOnlyMode) {
                                if (discreteEvent instanceof MouseEventPayload me) {
                                    hostInputExecutor.executeMouseEvent(me);
                                } else if (discreteEvent instanceof KeyEventPayload ke) {
                                    hostInputExecutor.executeKeyEvent(ke);
                                }
                            }
                        }

                        MouseEventPayload moveEvent = latestInboundMouseMove.getAndSet(null);
                        if (moveEvent != null) {
                            didWork = true;
                            if (hostInputExecutor != null && inActiveSession.get()
                                    && actingAsHost && hostConsentApproved && !hostViewOnlyMode) {
                                hostInputExecutor.executeMouseEvent(moveEvent);
                            }
                        }

                        if (!didWork) {
                            break;
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /**
     * Bộ điều phối ghi gói tin ưu tiên 3 tầng trên một OS Platform Thread duy nhất cho mỗi kết nối Socket:
     * <ol>
     *   <li><b>Tier 1 (Khẩn cấp)</b>: Điều khiển phiên, Chuột, Phím, Ping/Pong, Thông tin hệ thống, Chat, Clipboard.</li>
     *   <li><b>Tier 2 (Hình ảnh)</b>: Luôn lấy khung hình {@code SCREEN_FRAME} mới nhất (chống trễ hình tích lũy).</li>
     *   <li><b>Tier 3 (Truyền File)</b>: Gửi đan xen từng cặp chunk 32KB để không bao giờ chặn hình ảnh hay Thông tin máy.</li>
     * </ol>
     */
    private final class ConnectionWriter {
        private final long attemptId;
        private final Socket writerSocket;
        private final PacketWriter writer;
        private final ConcurrentLinkedQueue<Packet> urgentQueue = new ConcurrentLinkedQueue<>();
        private final AtomicReference<Packet> latestMouseMovePacket = new AtomicReference<>();
        private final AtomicReference<byte[]> latestScreenFrame = new AtomicReference<>();
        private final LinkedBlockingQueue<Packet> fileChunkQueue = new LinkedBlockingQueue<>(FILE_QUEUE_CAPACITY);
        private final Semaphore wakeSignal = new Semaphore(0);
        private final AtomicBoolean screenWriteInFlight = new AtomicBoolean(false);
        private final AtomicBoolean writerClosed = new AtomicBoolean(false);
        private volatile Thread writerThread;

        ConnectionWriter(long attemptId, Socket writerSocket, PacketWriter writer) {
            this.attemptId = attemptId;
            this.writerSocket = writerSocket;
            this.writer = writer;
        }

        void start() {
            Thread t = Thread.ofPlatform()
                    .daemon(true)
                    .name("rdp-socket-writer-" + attemptId)
                    .unstarted(this::writerLoop);
            this.writerThread = t;
            t.start();
        }

        void enqueueUrgent(Packet packet) {
            if (packet == null || writerClosed.get()) {
                return;
            }
            urgentQueue.offer(packet);
            wakeSignal.release();
        }

        void enqueueMouseMove(Packet movePacket) {
            if (movePacket == null || writerClosed.get()) {
                return;
            }
            if (latestMouseMovePacket.getAndSet(movePacket) == null) {
                wakeSignal.release();
            }
        }

        void clearPendingMouseMove() {
            latestMouseMovePacket.set(null);
        }

        void submitLatestScreenFrame(byte[] jpegBytes) {
            if (jpegBytes == null || jpegBytes.length == 0 || writerClosed.get()) {
                return;
            }
            if (latestScreenFrame.getAndSet(jpegBytes) == null) {
                wakeSignal.release();
            }
        }

        boolean isScreenFrameBusy() {
            return screenWriteInFlight.get() || latestScreenFrame.get() != null;
        }

        boolean offerFileChunkBlocking(Packet chunkPacket, long expectedEpoch) throws InterruptedException {
            while (!writerClosed.get() && connected.get() && inActiveSession.get() && sessionEpoch.get() == expectedEpoch) {
                if (fileChunkQueue.offer(chunkPacket, 150L, TimeUnit.MILLISECONDS)) {
                    wakeSignal.release();
                    return true;
                }
            }
            return false;
        }

        void clearSessionBuffers() {
            latestScreenFrame.set(null);
            latestMouseMovePacket.set(null);
            fileChunkQueue.clear();
        }

        void close() {
            if (writerClosed.compareAndSet(false, true)) {
                urgentQueue.clear();
                clearSessionBuffers();
                wakeSignal.release();
                Thread t = this.writerThread;
                if (t != null) {
                    t.interrupt();
                }
            }
        }

        private void drainUrgentTier() throws IOException {
            while (!writerClosed.get()) {
                Packet urgent = urgentQueue.poll();
                Packet move = latestMouseMovePacket.getAndSet(null);
                if (urgent == null && move == null) {
                    break;
                }
                if (urgent != null) {
                    writer.writePacket(urgent);
                }
                if (move != null && inActiveSession.get()) {
                    writer.writePacket(move);
                }
            }
        }

        private void writerLoop() {
            try {
                while (!writerClosed.get() && !writerSocket.isClosed()) {
                    wakeSignal.acquire();
                    while (!writerClosed.get() && !writerSocket.isClosed()) {
                        boolean didWork = false;

                        // Tier 1: Xả toàn bộ gói điều khiển, chuột, phím, Ping/Pong, Thông tin máy, Chat trước tiên
                        if (!urgentQueue.isEmpty() || latestMouseMovePacket.get() != null) {
                            drainUrgentTier();
                            didWork = true;
                        }

                        // Tier 2: Gửi tối đa 1 khung hình màn hình mới nhất kèm tín hiệu PING xác nhận đầu-cuối
                        byte[] frameBytes = latestScreenFrame.getAndSet(null);
                        if (frameBytes != null && frameBytes.length > 0) {
                            didWork = true;
                            if (connected.get() && inActiveSession.get() && actingAsHost && hostConsentApproved) {
                                screenWriteInFlight.set(true);
                                try {
                                    writer.writePacket(PacketType.SCREEN_FRAME, frameBytes);
                                    inFlightScreenFrames.incrementAndGet();
                                    lastScreenFrameSentMs = System.currentTimeMillis();
                                    writer.writePacket(PingPayload.now().toPingPacket());
                                } finally {
                                    screenWriteInFlight.set(false);
                                }
                            }
                            drainUrgentTier();
                        }

                        // Tier 3: Gửi tối đa 2 phân mảnh File (64 KB) mỗi nhịp rồi nhường lại cho Khung hình & Tier 1
                        for (int i = 0; i < 2; i++) {
                            Packet filePacket = fileChunkQueue.poll();
                            if (filePacket == null) {
                                break;
                            }
                            didWork = true;
                            if (connected.get() && inActiveSession.get()) {
                                writer.writePacket(filePacket);
                            }
                        }

                        if (!didWork) {
                            break;
                        }
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                if (!writerClosed.get() && connectionAttemptId.get() == attemptId && connected.get()) {
                    System.err.println("[RelayNetworkClient] Lỗi luồng ghi Socket: " + e.getMessage());
                    closeQuietly(writerSocket);
                    handleNetworkDrop(attemptId, "Mất kết nối ghi dữ liệu tới Relay Server: " + e.getMessage());
                }
            } catch (Throwable t) {
                if (!writerClosed.get() && connectionAttemptId.get() == attemptId && connected.get()) {
                    System.err.println("[RelayNetworkClient] [FATAL] Lỗi nghiêm trọng ở luồng ghi: "
                            + t.getClass().getSimpleName() + ": " + t.getMessage());
                    closeQuietly(writerSocket);
                    handleNetworkDrop(attemptId, "Lỗi luồng ghi dữ liệu: " + t.getClass().getSimpleName());
                }
            } finally {
                screenWriteInFlight.set(false);
                clearSessionBuffers();
            }
        }
    }

    /**
     * Kết nối (hoặc chuyển sang Relay Server mới) trên một Platform Thread đọc riêng biệt.
     */
    public void connectAsync(String host, int port) {
        final String cleanHost = host.trim();
        final long attemptId = connectionAttemptId.incrementAndGet();
        this.currentServerHost = cleanHost;
        this.currentServerPort = port;

        Thread.ofPlatform().daemon(true).name("rdp-socket-reader-" + attemptId).start(() -> {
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
                // Bắt buộc theo chuẩn kiến trúc: tắt Nagle & bật KeepAlive; giữ nguyên OS TCP Window Auto-Tuning
                newSocket.setTcpNoDelay(true);
                newSocket.setKeepAlive(true);

                DataInputStream dis = new DataInputStream(
                        new BufferedInputStream(newSocket.getInputStream(), STREAM_BUFFER_SIZE));
                DataOutputStream dos = new DataOutputStream(
                        new BufferedOutputStream(newSocket.getOutputStream(), STREAM_BUFFER_SIZE));

                PacketReader reader = new PacketReader(dis);
                PacketWriter writer = new PacketWriter(dos);
                ConnectionWriter connWriter = new ConnectionWriter(attemptId, newSocket, writer);

                this.socket = newSocket;
                this.packetReader = reader;
                this.packetWriter = writer;
                this.activeWriter = connWriter;
                this.connected.set(true);

                connWriter.start();

                listener.onConnectionStatusChanged(true, "Đã kết nối Relay Server (" + cleanHost + ":" + port + ")");

                // Gửi ngay gói REGISTER_REQ qua Tier 1 để nhận ID (6 chữ số) và Password (4 chữ số)
                connWriter.enqueueUrgent(new RegisterRequestPayload().toPacket());

                // Bắt đầu vòng lặp đọc gói tin không chặn (non-blocking dispatch) từ Relay Server
                receiveLoop(attemptId, newSocket, reader);

            } catch (IOException e) {
                closeQuietly(newSocket);
                if (connectionAttemptId.get() == attemptId) {
                    handleNetworkDrop(attemptId, "Không thể kết nối tới " + cleanHost + ":" + port + " (" + e.getMessage() + ")");
                }
            }
        });
    }

    /**
     * Vòng lặp đọc gói tin liên tục từ Relay Server (tuyệt đối không thực hiện tác vụ nặng trên luồng này).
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
     * Phân luồng xử lý gói tin nhận được theo {@link PacketType} mà không làm nghẽn luồng đọc TCP.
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
                    this.sessionEpoch.incrementAndGet();
                    clearSessionTransientQueues();
                    this.currentPartnerId = res.getPartnerId();
                    this.actingAsHost = true;
                    this.inActiveSession.set(true);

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
                    // Máy hiện tại đóng vai trò là CONTROLLER (Điều khiển)
                    long myEpoch = this.sessionEpoch.incrementAndGet();
                    clearSessionTransientQueues();
                    this.currentPartnerId = res.getPartnerId();
                    this.actingAsHost = false;
                    this.loggedFirstIncomingFrame.set(false);
                    this.inActiveSession.set(true);

                    startPingMonitor(myEpoch);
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
                    final long reqEpoch = this.sessionEpoch.get();
                    Thread.ofVirtual().name("rdp-sysinfo-collector").start(() -> {
                        try {
                            SystemInfoResponsePayload sysInfo = HostSystemInfoCollector.collectCurrentSystemInfo();
                            if (connected.get() && inActiveSession.get() && sessionEpoch.get() == reqEpoch) {
                                enqueueUrgentPacket(sysInfo.toPacket());
                            }
                        } catch (Throwable t) {
                            System.err.println("[RelayNetworkClient] Lỗi thu thập SystemInfo: " + t.getMessage());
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
                // Đẩy thẳng mảng byte JPEG sang luồng rdp-frame-decoder (chỉ giữ khung mới nhất, 0ms chặn Socket!)
                if (inActiveSession.get() && !actingAsHost) {
                    byte[] jpegBytes = packet.getPayload();
                    if (jpegBytes.length > 0) {
                        if (latestInboundJpegFrame.getAndSet(jpegBytes) == null) {
                            inboundFrameDecodeSignal.release();
                        }
                    }
                }
            }
            case MOUSE_EVENT -> {
                // Đẩy sang luồng rdp-host-input riêng để luồng đọc TCP không bao giờ bị chặn bởi Win32 Robot JNI
                if (inActiveSession.get() && actingAsHost && hostConsentApproved && !hostViewOnlyMode && hostInputExecutor != null) {
                    MouseEventPayload mouseEvent = MouseEventPayload.fromPacket(packet);
                    if (mouseEvent.getActionType() == MouseActionType.MOVE) {
                        if (latestInboundMouseMove.getAndSet(mouseEvent) == null) {
                            hostInputSignal.release();
                        }
                    } else {
                        latestInboundMouseMove.set(null);
                        discreteHostInputQueue.offer(mouseEvent);
                        hostInputSignal.release();
                    }
                }
            }
            case KEY_EVENT -> {
                if (inActiveSession.get() && actingAsHost && hostConsentApproved && !hostViewOnlyMode && hostInputExecutor != null) {
                    KeyEventPayload keyEvent = KeyEventPayload.fromPacket(packet);
                    discreteHostInputQueue.offer(keyEvent);
                    hostInputSignal.release();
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
                    enqueueUrgentPacket(new Packet(PacketType.PONG, rawTs));
                }
            }
            case PONG -> {
                if (inActiveSession.get()) {
                    if (actingAsHost) {
                        inFlightScreenFrames.updateAndGet(v -> (v > 0) ? (v - 1) : 0);
                    } else {
                        PingPayload pong = PingPayload.fromPacket(packet);
                        long rttMs = Math.max(0L, (System.nanoTime() - pong.getTimestampNanos()) / 1_000_000L);
                        listener.onPingLatencyMeasured(rttMs);
                    }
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

    private void enqueueUrgentPacket(Packet packet) {
        ConnectionWriter w = this.activeWriter;
        if (w != null && connected.get()) {
            w.enqueueUrgent(packet);
        }
    }

    @FunctionalInterface
    private interface PacketBuilder {
        Packet build() throws IOException;
    }

    private void enqueueUrgentBuilt(PacketBuilder builder) {
        if (!connected.get()) {
            return;
        }
        try {
            enqueueUrgentPacket(builder.build());
        } catch (IOException ignored) {
        }
    }

    private void clearSessionTransientQueues() {
        inFlightScreenFrames.set(0);
        latestInboundJpegFrame.set(null);
        latestInboundMouseMove.set(null);
        discreteHostInputQueue.clear();
        ConnectionWriter w = this.activeWriter;
        if (w != null) {
            w.clearSessionBuffers();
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

    /**
     * Cập nhật chế độ "Chỉ cho phép xem màn hình" (View-Only Authorization) từ phía chủ máy Host.
     */
    public void setHostViewOnlyMode(boolean viewOnly) {
        this.hostViewOnlyMode = viewOnly;
        if (viewOnly) {
            latestInboundMouseMove.set(null);
            discreteHostInputQueue.clear();
            if (hostInputExecutor != null) {
                hostInputExecutor.releaseAllPressedKeys();
            }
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
        enqueueUrgentBuilt(payload::toPacket);
    }

    /**
     * Dành cho vai trò CONTROLLER: Gửi gói {@code SYSTEM_INFO_REQ} ở mức ưu tiên cao nhất (Tier 1).
     */
    public void requestRemoteSystemInfoAsync() {
        if (!connected.get() || !inActiveSession.get()) {
            return;
        }
        enqueueUrgentPacket(Packet.empty(PacketType.SYSTEM_INFO_REQ));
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
     * Gửi tin nhắn Chat trực tiếp trong phiên tới đối tác (Tier 1).
     */
    public void sendChatMessageAsync(String messageText) {
        if (!connected.get() || !inActiveSession.get() || messageText == null || messageText.isBlank()) {
            return;
        }
        ChatMessagePayload payload = new ChatMessagePayload(this.myClientId, messageText.trim());
        enqueueUrgentBuilt(payload::toPacket);
    }

    /**
     * Gửi nội dung văn bản trong Clipboard sang máy đối tác (Tier 1).
     */
    public void sendClipboardTextAsync(String textContent) {
        if (!connected.get() || !inActiveSession.get() || textContent == null || textContent.isEmpty()) {
            return;
        }
        this.lastSyncedClipboardText = textContent;
        ClipboardPayload payload = new ClipboardPayload(this.myClientId, textContent);
        enqueueUrgentBuilt(payload::toPacket);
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
        ClipboardPayload payload = new ClipboardPayload(this.myClientId, currentText);
        enqueueUrgentBuilt(payload::toPacket);
    }

    /**
     * Truyền một File sang máy đối tác theo từng phân mảnh 32 KB qua hàng đợi Tier 3 có giới hạn dung lượng,
     * tự động đan xen với khung hình Tier 2 và nhường ưu tiên tuyệt đối cho gói điều khiển Tier 1.
     */
    public void sendFileAsync(File file) {
        if (!connected.get() || !inActiveSession.get() || file == null || !file.isFile()) {
            return;
        }
        final long myEpoch = this.sessionEpoch.get();

        fileTransferExecutor.submit(() -> {
            String transferId = UUID.randomUUID().toString();
            String fileName = file.getName();
            long totalSize = file.length();

            try {
                ConnectionWriter w = this.activeWriter;
                if (w == null || !connected.get() || !inActiveSession.get() || sessionEpoch.get() != myEpoch) {
                    return;
                }

                // 1. Gửi gói START
                if (!w.offerFileChunkBlocking(FileTransferPayload.start(transferId, fileName, totalSize).toPacket(), myEpoch)) {
                    return;
                }
                listener.onFileTransferProgress(fileName, 0L, totalSize, false);

                // 2. Đọc và đẩy từng chunk 32 KB vào hàng đợi đan xen Tier 3
                byte[] buffer = new byte[FileTransferPayload.DEFAULT_CHUNK_SIZE];
                long offset = 0L;
                long lastProgressMs = System.currentTimeMillis();

                try (BufferedInputStream fis = new BufferedInputStream(new FileInputStream(file))) {
                    int bytesRead;
                    while (connected.get() && inActiveSession.get()
                            && sessionEpoch.get() == myEpoch
                            && (bytesRead = fis.read(buffer)) != -1) {
                        byte[] chunkData = (bytesRead == buffer.length)
                                ? buffer
                                : Arrays.copyOf(buffer, bytesRead);

                        FileTransferPayload dataPayload = FileTransferPayload.data(
                                transferId, fileName, totalSize, offset, chunkData);
                        if (!w.offerFileChunkBlocking(dataPayload.toPacket(), myEpoch)) {
                            return;
                        }

                        offset += bytesRead;
                        long now = System.currentTimeMillis();
                        if (now - lastProgressMs >= FILE_PROGRESS_THROTTLE_MS || offset >= totalSize) {
                            lastProgressMs = now;
                            listener.onFileTransferProgress(fileName, offset, totalSize, false);
                        }

                        // Khoảng nghỉ 4ms giúp phân bổ băng thông mượt mà cho luồng hình ảnh trên đường truyền WAN/VPS
                        Thread.sleep(4L);
                    }
                }

                // 3. Gửi gói EOF hoàn tất
                if (connected.get() && inActiveSession.get() && sessionEpoch.get() == myEpoch) {
                    if (w.offerFileChunkBlocking(FileTransferPayload.eof(transferId, fileName, totalSize).toPacket(), myEpoch)) {
                        listener.onFileTransferCompleted(fileName, file.toPath(), totalSize, false);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                listener.onFileTransferError(fileName, "Lỗi khi đọc file gửi: " + e.getMessage());
            }
        });
    }

    /**
     * Xử lý khi nhận gói {@code DISCONNECT} từ phía đối tác hoặc từ Relay Server.
     */
    private void handleRemoteSessionDisconnect(String partnerId, String reason) {
        this.sessionEpoch.incrementAndGet();
        boolean wasActive = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        clearSessionTransientQueues();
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
     * Chủ động ngắt phiên điều khiển hiện tại.
     */
    public void stopCurrentSessionLocally(String reason) {
        this.sessionEpoch.incrementAndGet();
        boolean wasActive = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        clearSessionTransientQueues();
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();

        String partner = this.currentPartnerId;
        this.currentPartnerId = "";

        if (wasActive && connected.get()) {
            enqueueUrgentBuilt(() -> new DisconnectPayload(partner, reason).toPacket());
        }
    }

    public void requestNewSessionPassword() {
        if (!connected.get()) {
            return;
        }
        enqueueUrgentBuilt(() -> new RegisterRequestPayload().toPacket());
    }

    public void sendConnectRequest(String targetId, String password) {
        if (!connected.get()) {
            listener.onConnectFailed(targetId, "Chưa kết nối tới Central Relay Server.");
            return;
        }
        try {
            enqueueUrgentPacket(new ConnectRequestPayload(targetId, password).toPacket());
        } catch (IOException e) {
            listener.onConnectFailed(targetId, "Lỗi tạo gói yêu cầu kết nối: " + e.getMessage());
        }
    }

    /**
     * Kiểm tra luồng ghi Socket đang bận đẩy khung hình hoặc đã có đủ 2 khung đang bay trên đường truyền WAN
     * chưa nhận được xác nhận {@code PONG} từ Controller (chống dồn ứ bộ đệm TCP trên VPS gây nghẽn SysInfo/Chat).
     */
    public boolean isScreenFrameSendInFlight() {
        ConnectionWriter w = this.activeWriter;
        if (w == null) {
            return false;
        }
        if (w.isScreenFrameBusy()) {
            return true;
        }
        int inFlight = inFlightScreenFrames.get();
        if (inFlight >= MAX_IN_FLIGHT_FRAMES) {
            long elapsed = System.currentTimeMillis() - lastScreenFrameSentMs;
            if (elapsed >= IN_FLIGHT_FRAME_TIMEOUT_MS) {
                inFlightScreenFrames.updateAndGet(v -> (v > 0) ? (v - 1) : 0);
                return false;
            }
            return true;
        }
        return false;
    }

    /**
     * Đưa khung hình JPEG mới nhất vào khe Tier 2 của {@code ConnectionWriter}.
     */
    public void submitScreenFrame(byte[] jpegBytes) {
        if (jpegBytes == null || jpegBytes.length == 0 || !connected.get() || !inActiveSession.get() || !hostConsentApproved) {
            return;
        }
        ConnectionWriter w = this.activeWriter;
        if (w != null) {
            w.submitLatestScreenFrame(jpegBytes);
        }
    }

    public void sendScreenFrameSynchronously(byte[] jpegBytes) {
        submitScreenFrame(jpegBytes);
    }

    public void sendMouseEventAsync(MouseEventPayload mouseEvent) {
        if (!connected.get() || !inActiveSession.get() || mouseEvent == null) {
            return;
        }
        ConnectionWriter w = this.activeWriter;
        if (w == null) {
            return;
        }
        try {
            Packet pkt = mouseEvent.toPacket();
            if (mouseEvent.getActionType() == MouseActionType.MOVE) {
                w.enqueueMouseMove(pkt);
            } else {
                w.clearPendingMouseMove();
                w.enqueueUrgent(pkt);
            }
        } catch (IOException ignored) {
        }
    }

    public void sendKeyEventAsync(KeyEventPayload keyEvent) {
        if (!connected.get() || !inActiveSession.get() || keyEvent == null) {
            return;
        }
        enqueueUrgentBuilt(keyEvent::toPacket);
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
        enqueueUrgentBuilt(config::toPacket);
    }

    private void startPingMonitor(long expectedEpoch) {
        Thread.ofVirtual().name("rdp-ping-monitor-" + expectedEpoch).start(() -> {
            while (connected.get() && inActiveSession.get() && !actingAsHost && sessionEpoch.get() == expectedEpoch) {
                try {
                    enqueueUrgentBuilt(() -> PingPayload.now().toPingPacket());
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
        this.sessionEpoch.incrementAndGet();
        boolean wasConnected = connected.getAndSet(false);
        boolean wasInSession = inActiveSession.getAndSet(false);
        this.hostConsentApproved = false;
        clearSessionTransientQueues();
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();
        closeActiveConnectionQuietly();

        if (wasInSession) {
            listener.onSessionDisconnected(currentPartnerId, "Mất kết nối tới Relay Server");
        }
        if (wasConnected || !statusMessage.isEmpty()) {
            listener.onConnectionStatusChanged(false, statusMessage);
        }
    }

    public void disconnectFromServer() {
        this.sessionEpoch.incrementAndGet();
        connected.set(false);
        inActiveSession.set(false);
        this.hostConsentApproved = false;
        clearSessionTransientQueues();
        this.currentPartnerId = "";
        this.myClientId = "--- ---";
        this.myPassword = "----";
        screenCaptureTask.stop();
        if (hostInputExecutor != null) {
            hostInputExecutor.releaseAllPressedKeys();
        }
        closeAllIncomingFileStreams();
        closeActiveConnectionQuietly();
    }

    public void shutdown() {
        clientShutDown.set(true);
        connectionAttemptId.incrementAndGet();
        stopCurrentSessionLocally("Ứng dụng Client đóng");
        disconnectFromServer();
        inboundFrameDecodeSignal.release();
        hostInputSignal.release();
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

    private void closeActiveConnectionQuietly() {
        ConnectionWriter w = this.activeWriter;
        this.activeWriter = null;
        if (w != null) {
            w.close();
        }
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
