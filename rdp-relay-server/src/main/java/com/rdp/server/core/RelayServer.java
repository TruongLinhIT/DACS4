package com.rdp.server.core;

import com.rdp.common.model.ConnectRequestPayload;
import com.rdp.common.model.ConnectResponsePayload;
import com.rdp.common.model.DisconnectPayload;
import com.rdp.common.model.RegisterResponsePayload;
import com.rdp.common.protocol.ProtocolConstants;
import com.rdp.server.model.ClientState;
import com.rdp.server.model.RelaySession;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.security.SecureRandom;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lõi xử lý mạng và quản lý phiên điều khiển của Central Relay Server.
 * <p>
 * Đặc điểm kỹ thuật:
 * <ul>
 *   <li>Sử dụng {@link ServerSocket} lắng nghe trên cổng cấu hình được (mặc định 9000).</li>
 *   <li>Sử dụng Java 21 Virtual Threads ({@link Executors#newVirtualThreadPerTaskExecutor()})
 *       để xử lý hàng nghìn kết nối đồng thời với chi phí bộ nhớ tối thiểu.</li>
 *   <li>Quản lý danh sách Client bằng {@link ConcurrentHashMap} và cấp phát ID 6 chữ số duy nhất.</li>
 *   <li>Ghép cặp Controller - Host an toàn đa luồng và điều phối ngắt phiên tự động.</li>
 * </ul>
 */
public class RelayServer {

    private static final DateTimeFormatter LOG_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Danh sách các Client đang Online: Key = Client ID (6 chữ số), Value = ClientHandler.
     */
    private final ConcurrentHashMap<String, ClientHandler> onlineClients = new ConcurrentHashMap<>();

    /**
     * Danh sách các phiên ghép cặp đang hoạt động: Key = Session ID, Value = RelaySession.
     */
    private final ConcurrentHashMap<String, RelaySession> activeSessions = new ConcurrentHashMap<>();

    /**
     * Danh sách các listener nhận sự kiện cập nhật giao diện / console.
     */
    private final List<RelayServerListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * Khóa đồng bộ hóa khi kiểm tra và tạo phiên ghép cặp nhằm tránh race condition.
     */
    private final Object pairingLock = new Object();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger sessionSequence = new AtomicInteger(1000);

    private volatile int port = ProtocolConstants.DEFAULT_SERVER_PORT;
    private volatile ServerSocket serverSocket;
    private volatile ExecutorService virtualThreadExecutor;

    public RelayServer() {
    }

    public void addListener(RelayServerListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(RelayServerListener listener) {
        listeners.remove(listener);
    }

    /**
     * Khởi động Relay Server trên cổng chỉ định bằng Java 21 Virtual Threads.
     *
     * @param listenPort cổng TCP cần lắng nghe (1 - 65535)
     * @throws IOException nếu không thể mở cổng {@link ServerSocket}
     */
    public synchronized void start(int listenPort) throws IOException {
        if (running.get()) {
            throw new IllegalStateException("Relay Server đang chạy trên cổng " + this.port);
        }
        if (listenPort < 1 || listenPort > 65535) {
            throw new IllegalArgumentException("Cổng không hợp lệ: " + listenPort);
        }

        this.port = listenPort;
        ServerSocket ss = new ServerSocket();
        ss.setReuseAddress(true);
        ss.bind(new InetSocketAddress(listenPort));
        this.serverSocket = ss;
        this.virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();
        this.running.set(true);

        log("Khởi động Central Relay Server thành công trên cổng " + listenPort + " (Java 21 Virtual Threads).");
        notifyServerStatusChanged(true, listenPort);

        // Chạy vòng lặp accept kết nối trên một Virtual Thread riêng biệt
        virtualThreadExecutor.submit(this::acceptConnectionsLoop);
    }

    /**
     * Vòng lặp chấp nhận kết nối TCP mới và phân bổ mỗi Client vào một Virtual Thread.
     */
    private void acceptConnectionsLoop() {
        while (running.get() && serverSocket != null && !serverSocket.isClosed()) {
            try {
                Socket clientSocket = serverSocket.accept();
                clientSocket.setTcpNoDelay(true);
                clientSocket.setKeepAlive(true);
                try {
                    clientSocket.setSendBufferSize(256 * 1024);
                    clientSocket.setReceiveBufferSize(256 * 1024);
                } catch (SocketException ignored) {
                }
                ClientHandler handler = new ClientHandler(clientSocket, this);
                virtualThreadExecutor.submit(handler);
            } catch (SocketException e) {
                if (running.get()) {
                    log("Cảnh báo Socket trên ServerSocket: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                if (running.get()) {
                    log("Lỗi khi tiếp nhận kết nối từ Client: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Dừng Relay Server, ngắt toàn bộ phiên đang hoạt động và đóng tất cả kết nối Client.
     */
    public synchronized void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }

        log("Đang dừng Central Relay Server trên cổng " + port + "...");

        // 1. Đóng ServerSocket để ngừng nhận kết nối mới
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }

        // 2. Kết thúc toàn bộ các phiên đang hoạt động
        List<String> sessionIds = new ArrayList<>(activeSessions.keySet());
        for (String sessionId : sessionIds) {
            terminateSessionByAdmin(sessionId, "Relay Server đang dừng hoạt động");
        }

        // 3. Đóng toàn bộ các kết nối Client đang Online
        List<ClientHandler> clients = new ArrayList<>(onlineClients.values());
        for (ClientHandler client : clients) {
            client.closeAndCleanup("Relay Server dừng hoạt động");
        }
        onlineClients.clear();
        activeSessions.clear();

        // 4. Đóng ExecutorService của Virtual Threads
        if (virtualThreadExecutor != null) {
            virtualThreadExecutor.shutdownNow();
            virtualThreadExecutor = null;
        }

        log("Central Relay Server đã dừng hoàn toàn.");
        notifyServerStatusChanged(false, port);
    }

    /**
     * Xử lý yêu cầu {@code REGISTER_REQ}: Cấp phát ID 6 chữ số duy nhất và Password cho Client.
     */
    public void registerClient(ClientHandler client) throws IOException {
        if (client.getClientId() != null && onlineClients.containsKey(client.getClientId())) {
            // Nếu Client đã đăng ký trước đó gửi lại REGISTER_REQ -> cấp mật khẩu 4 số mới cho phiên
            String refreshedPassword = generateFourDigitPassword();
            client.setCredentials(client.getClientId(), refreshedPassword);
            RegisterResponsePayload response = RegisterResponsePayload.ok(client.getClientId(), refreshedPassword);
            client.sendPacket(response.toPacket());
            log(String.format("Client ID [%s] đã đổi mật khẩu phiên mới.", client.getClientId()));
            return;
        }

        String assignedId = generateUniqueSixDigitId();
        String assignedPassword = generateFourDigitPassword();

        client.setCredentials(assignedId, assignedPassword);
        client.setState(ClientState.IDLE);
        onlineClients.put(assignedId, client);

        RegisterResponsePayload response = RegisterResponsePayload.ok(assignedId, assignedPassword);
        client.sendPacket(response.toPacket());

        log(String.format("Client đăng ký mới: ID [%s] | IP [%s] | Máy [%s - %s]",
                assignedId, client.getRemoteAddress(), client.getHostname(), client.getOsName()));

        for (RelayServerListener listener : listeners) {
            listener.onClientRegistered(client);
        }
    }

    /**
     * Xử lý yêu cầu {@code CONNECT_REQ}: Kiểm tra ID đối tác và Password, thiết lập phiên ghép cặp.
     */
    public void handleConnectRequest(ClientHandler controller, ConnectRequestPayload request) throws IOException {
        if (controller.getClientId() == null) {
            controller.sendPacket(ConnectResponsePayload.failure("", "Bạn chưa đăng ký ID với Relay Server").toPacket());
            return;
        }

        // Loại bỏ khoảng trắng nếu người dùng nhập định dạng "123 456"
        String targetId = request.getTargetId().replaceAll("\\s+", "");
        String password = request.getPassword().trim();

        log(String.format("Yêu cầu ghép cặp: Controller [%s] -> Host [%s]", controller.getClientId(), targetId));

        if (targetId.isEmpty() || !targetId.matches("\\d{6}")) {
            controller.sendPacket(ConnectResponsePayload.failure(
                    targetId, "ID đối tác không hợp lệ (phải gồm đúng 6 chữ số)").toPacket());
            return;
        }

        if (Objects.equals(controller.getClientId(), targetId)) {
            controller.sendPacket(ConnectResponsePayload.failure(
                    targetId, "Không thể tự kết nối điều khiển chính mình").toPacket());
            return;
        }

        ClientHandler host = onlineClients.get(targetId);
        if (host == null || host.isClosed()) {
            log(String.format("Ghép cặp thất bại: Host [%s] không trực tuyến.", targetId));
            controller.sendPacket(ConnectResponsePayload.failure(
                    targetId, "ID đối tác " + targetId + " hiện không trực tuyến").toPacket());
            return;
        }

        if (!Objects.equals(host.getPassword(), password)) {
            log(String.format("Ghép cặp thất bại: Controller [%s] nhập sai mật khẩu của Host [%s].",
                    controller.getClientId(), targetId));
            controller.sendPacket(ConnectResponsePayload.failure(
                    targetId, "Mật khẩu xác thực của đối tác không chính xác").toPacket());
            return;
        }

        RelaySession newSession;
        synchronized (pairingLock) {
            if (controller.getState() != ClientState.IDLE || controller.getCurrentSession() != null) {
                controller.sendPacket(ConnectResponsePayload.failure(
                        targetId, "Máy của bạn đang tham gia một phiên điều khiển khác").toPacket());
                return;
            }

            if (host.getState() != ClientState.IDLE || host.getCurrentSession() != null) {
                log(String.format("Ghép cặp thất bại: Host [%s] đang bận trong phiên khác.", targetId));
                controller.sendPacket(ConnectResponsePayload.failure(
                        targetId, "Đối tác " + targetId + " hiện đang bận trong một phiên điều khiển khác").toPacket());
                return;
            }

            String sessionId = "SES-" + sessionSequence.incrementAndGet();
            newSession = new RelaySession(sessionId, controller, host);

            controller.setCurrentSession(newSession);
            controller.setState(ClientState.CONTROLLING);

            host.setCurrentSession(newSession);
            host.setState(ClientState.BEING_CONTROLLED);

            activeSessions.put(sessionId, newSession);
        }

        // Gửi CONNECT_RES cho cả Controller và Host kèm theo ID của đối phương
        try {
            ConnectResponsePayload controllerRes = ConnectResponsePayload.forControllerSuccess(host.getClientId());
            ConnectResponsePayload hostRes = ConnectResponsePayload.forHostNotification(controller.getClientId());

            controller.sendPacket(controllerRes.toPacket());
            host.sendPacket(hostRes.toPacket());

            log(String.format("Thiết lập phiên [%s] thành công: Controller [%s] ===> Host [%s]",
                    newSession.getSessionId(), controller.getClientId(), host.getClientId()));

            notifyClientStateChanged(controller);
            notifyClientStateChanged(host);
            for (RelayServerListener listener : listeners) {
                listener.onSessionCreated(newSession);
            }
        } catch (IOException e) {
            log("Lỗi khi gửi thông báo bắt đầu phiên " + newSession.getSessionId() + ": " + e.getMessage());
            terminateSessionInternal(newSession, null, "Lỗi khởi tạo kênh truyền giữa hai máy", true);
        }
    }

    /**
     * Ngắt phiên điều khiển khi một trong hai phía gửi gói {@code DISCONNECT} hoặc gặp sự cố socket.
     *
     * @param initiator phía chủ động ngắt phiên hoặc gặp lỗi
     * @param reason    lý do ngắt phiên
     */
    public void endSessionByParticipant(ClientHandler initiator, String reason) {
        RelaySession session = initiator.getCurrentSession();
        if (session != null) {
            terminateSessionInternal(session, initiator, reason, false);
        }
    }

    /**
     * Cho phép Admin trên giao diện Server Dashboard chủ động cắt kết nối của một cặp bất kỳ.
     *
     * @param sessionId mã phiên cần ngắt (ví dụ: {@code SES-1001})
     * @param reason    lý do ngắt phiên từ Admin
     * @return {@code true} nếu tìm thấy và ngắt phiên thành công
     */
    public boolean terminateSessionByAdmin(String sessionId, String reason) {
        RelaySession session = activeSessions.get(sessionId);
        if (session == null) {
            return false;
        }
        String adminReason = (reason != null && !reason.isBlank())
                ? reason
                : "Quản trị viên Relay Server đã chủ động ngắt phiên điều khiển";
        terminateSessionInternal(session, null, adminReason, true);
        return true;
    }

    /**
     * Xử lý nội bộ việc hủy phiên ghép cặp, thông báo gói {@code DISCONNECT} cho các bên liên quan
     * và đưa trạng thái của Controller &amp; Host về {@link ClientState#IDLE} ("Đang rảnh").
     */
    private void terminateSessionInternal(
            RelaySession session,
            ClientHandler initiator,
            String reason,
            boolean notifyBothSides) {

        synchronized (pairingLock) {
            if (!session.isActive() && !activeSessions.containsKey(session.getSessionId())) {
                return;
            }
            session.markInactive();
            activeSessions.remove(session.getSessionId());

            ClientHandler controller = session.getController();
            ClientHandler host = session.getHost();

            if (controller.getCurrentSession() == session) {
                controller.setCurrentSession(null);
                if (!controller.isClosed()) {
                    controller.setState(ClientState.IDLE);
                }
            }
            if (host.getCurrentSession() == session) {
                host.setCurrentSession(null);
                if (!host.isClosed()) {
                    host.setState(ClientState.IDLE);
                }
            }
        }

        ClientHandler controller = session.getController();
        ClientHandler host = session.getHost();

        // Gửi gói DISCONNECT báo cho phía bên kia (hoặc cả hai phía nếu Admin cắt phiên)
        if (notifyBothSides || initiator != controller) {
            sendDisconnectSafely(controller, host.getClientId(), reason);
        }
        if (notifyBothSides || initiator != host) {
            sendDisconnectSafely(host, controller.getClientId(), reason);
        }

        log(String.format("Phiên [%s] kết thúc (Controller [%s] - Host [%s]). Tổng dữ liệu Relay: %s. Lý do: %s",
                session.getSessionId(),
                session.getControllerId(),
                session.getHostId(),
                session.getFormattedTraffic(),
                reason));

        if (!controller.isClosed()) {
            notifyClientStateChanged(controller);
        }
        if (!host.isClosed()) {
            notifyClientStateChanged(host);
        }

        for (RelayServerListener listener : listeners) {
            listener.onSessionEnded(session, reason);
        }
    }

    private void sendDisconnectSafely(ClientHandler receiver, String partnerId, String reason) {
        if (receiver == null || receiver.isClosed()) {
            return;
        }
        try {
            DisconnectPayload payload = new DisconnectPayload(partnerId, reason);
            receiver.sendPacket(payload.toPacket());
        } catch (IOException ignored) {
        }
    }

    /**
     * Được gọi khi một Client đóng kết nối TCP hoàn toàn.
     */
    public void handleClientDisconnected(ClientHandler client, String reason) {
        // Nếu đang trong phiên, ngắt phiên và báo cho đối tác còn lại
        if (client.getCurrentSession() != null) {
            endSessionByParticipant(client,
                    "Đối tác " + (client.getClientId() != null ? client.getClientId() : "") + " đã mất kết nối mạng");
        }

        String id = client.getClientId();
        if (id != null && onlineClients.remove(id, client)) {
            log(String.format("Client ngắt kết nối: ID [%s] | IP [%s]", id, client.getRemoteAddress()));
            for (RelayServerListener listener : listeners) {
                listener.onClientDisconnected(id, client.getRemoteAddress());
            }
        }
    }

    /**
     * Sinh ID gồm đúng 6 chữ số ngẫu nhiên (từ 100000 đến 999999) đảm bảo không trùng với Client đang Online.
     */
    private String generateUniqueSixDigitId() {
        while (true) {
            int number = 100_000 + RANDOM.nextInt(900_000);
            String candidate = String.valueOf(number);
            if (!onlineClients.containsKey(candidate)) {
                return candidate;
            }
        }
    }

    /**
     * Sinh mật khẩu gồm 4 chữ số ngẫu nhiên (từ 1000 đến 9999).
     */
    private String generateFourDigitPassword() {
        int pass = 1000 + RANDOM.nextInt(9000);
        return String.valueOf(pass);
    }

    public void notifySessionTrafficUpdated(RelaySession session) {
        for (RelayServerListener listener : listeners) {
            listener.onSessionTrafficUpdated(session);
        }
    }

    private void notifyClientStateChanged(ClientHandler client) {
        for (RelayServerListener listener : listeners) {
            listener.onClientStateChanged(client);
        }
    }

    private void notifyServerStatusChanged(boolean isRunning, int activePort) {
        for (RelayServerListener listener : listeners) {
            listener.onServerStatusChanged(isRunning, activePort);
        }
    }

    public void log(String message) {
        String timestamped = String.format("[%s] %s", LocalTime.now().format(LOG_TIME_FORMATTER), message);
        for (RelayServerListener listener : listeners) {
            listener.onLog(timestamped);
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getPort() {
        return port;
    }

    public int getOnlineClientCount() {
        return onlineClients.size();
    }

    public int getActiveSessionCount() {
        return activeSessions.size();
    }

    public Collection<ClientHandler> getOnlineClients() {
        return onlineClients.values();
    }

    public Collection<RelaySession> getActiveSessions() {
        return activeSessions.values();
    }
}

