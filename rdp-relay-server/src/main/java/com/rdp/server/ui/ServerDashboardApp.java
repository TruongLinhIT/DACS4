package com.rdp.server.ui;

import com.rdp.common.protocol.ProtocolConstants;
import com.rdp.server.core.ClientHandler;
import com.rdp.server.core.RelayServer;
import com.rdp.server.core.RelayServerListener;
import com.rdp.server.model.ClientState;
import com.rdp.server.model.RelaySession;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URL;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Giao diện Giám sát trực quan cho Central Relay Server (JavaFX 21 Server Dashboard).
 * <p>
 * Bao gồm 4 khu vực chính:
 * <ol>
 *   <li>Top Control Bar: Cấu hình Port, nút Khởi động / Dừng Server, và các thẻ thống kê nhanh.</li>
 *   <li>Bảng 1: Danh sách Client đang Online ({@code TableView}).</li>
 *   <li>Bảng 2: Các phiên ghép cặp hoạt động ({@code TableView}) kèm nút "Ngắt phiên".</li>
 *   <li>Khung Nhật ký hệ thống ({@code TextArea} Log Console) theo thời gian thực.</li>
 * </ol>
 */
public class ServerDashboardApp extends Application implements RelayServerListener {

    private static final int MAX_LOG_CHARS = 80_000;
    private static final long TRAFFIC_UI_THROTTLE_MS = 120L;

    private final RelayServer relayServer = new RelayServer();

    // Danh sách Observable phục vụ TableView (chỉ thao tác trên luồng JavaFX Application Thread)
    private final ObservableList<ClientTableModel> clientList = FXCollections.observableArrayList();
    private final ObservableList<SessionTableModel> sessionList = FXCollections.observableArrayList();

    // Map tra cứu nhanh trên luồng JavaFX UI
    private final Map<String, ClientTableModel> clientModelMap = new HashMap<>();
    private final Map<String, SessionTableModel> sessionModelMap = new HashMap<>();

    // Throttle cập nhật băng thông trên UI nhằm giữ mượt 60 FPS khi truyền khung hình tốc độ cao
    private final ConcurrentHashMap<String, Long> lastTrafficUiUpdateMap = new ConcurrentHashMap<>();
    private final AtomicLong cumulativeServerTrafficBytes = new AtomicLong(0L);

    // Các thành phần điều khiển trên giao diện
    private TextField portField;
    private Button toggleServerBtn;
    private Label serverStatusBadge;
    private Label onlineClientCountLabel;
    private Label activeSessionCountLabel;
    private Label totalTrafficLabel;
    private TextArea logConsoleArea;

    @Override
    public void start(Stage primaryStage) {
        relayServer.addListener(this);

        BorderPane root = new BorderPane();
        root.setTop(createTopControlBar());
        root.setCenter(createMainCenterSplitPane());

        Scene scene = new Scene(root, 1220, 760);
        URL cssUrl = getClass().getResource("/com/rdp/server/ui/dashboard.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setTitle("RDP Central Relay Server - Hệ thống Giám sát & Điều phối Phiên");
        primaryStage.setMinWidth(980);
        primaryStage.setMinHeight(640);
        primaryStage.setScene(scene);
        primaryStage.show();

        // Tự động khởi động Server ở cổng mặc định (9000) khi mở Dashboard
        Platform.runLater(this::startServerFromUi);
    }

    /**
     * Khu vực 1: Top Control Bar (Ô nhập Port, nút Khởi động/Dừng Server và các thẻ thống kê nhanh).
     */
    private HBox createTopControlBar() {
        HBox topBar = new HBox(20);
        topBar.getStyleClass().add("top-control-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);

        // Khối Tiêu đề & Badge trạng thái
        Label titleLabel = new Label("CENTRAL RELAY SERVER");
        titleLabel.getStyleClass().add("app-title");

        serverStatusBadge = new Label("ĐÃ DỪNG");
        serverStatusBadge.getStyleClass().addAll("server-status-badge", "status-stopped");

        HBox titleRow = new HBox(12, titleLabel, serverStatusBadge);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label subtitleLabel = new Label("Điều phối kết nối Remote Desktop đa luồng (Java 21 Virtual Threads & Zero-Parsing Relay)");
        subtitleLabel.getStyleClass().add("app-subtitle");

        VBox brandBox = new VBox(4, titleRow, subtitleLabel);
        brandBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Khối Thẻ thống kê nhanh (Stat Cards)
        onlineClientCountLabel = new Label("0");
        onlineClientCountLabel.getStyleClass().add("stat-value-online");
        VBox onlineCard = createStatCard("TỔNG CLIENT ONLINE", onlineClientCountLabel);

        activeSessionCountLabel = new Label("0");
        activeSessionCountLabel.getStyleClass().add("stat-value-session");
        VBox sessionCard = createStatCard("SỐ PHIÊN ĐANG ĐIỀU KHIỂN", activeSessionCountLabel);

        totalTrafficLabel = new Label("0 B");
        totalTrafficLabel.getStyleClass().add("stat-value-traffic");
        VBox trafficCard = createStatCard("DỮ LIỆU ĐANG RELAY", totalTrafficLabel);

        HBox statsBox = new HBox(12, onlineCard, sessionCard, trafficCard);
        statsBox.setAlignment(Pos.CENTER);

        // Khối điều khiển Port & Nút bấm
        Label portLabel = new Label("Port:");
        portLabel.getStyleClass().add("port-label");

        portField = new TextField(String.valueOf(ProtocolConstants.DEFAULT_SERVER_PORT));
        portField.setPrefWidth(82);
        portField.getStyleClass().add("port-input");

        toggleServerBtn = new Button("Khởi động Server");
        toggleServerBtn.getStyleClass().add("btn-start");
        toggleServerBtn.setOnAction(e -> {
            if (relayServer.isRunning()) {
                stopServerFromUi();
            } else {
                startServerFromUi();
            }
        });

        HBox controlBox = new HBox(10, portLabel, portField, toggleServerBtn);
        controlBox.setAlignment(Pos.CENTER_RIGHT);

        topBar.getChildren().addAll(brandBox, spacer, statsBox, controlBox);
        return topBar;
    }

    private VBox createStatCard(String title, Label valueLabel) {
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("stat-title");
        VBox card = new VBox(2, titleLbl, valueLabel);
        card.getStyleClass().add("stat-card");
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    /**
     * Khu vực trung tâm chia làm 2 phần:
     * - Phần trên: 2 bảng TableView (Client đang Online & Phiên ghép cặp hoạt động).
     * - Phần dưới: Khung Nhật ký hệ thống (Log Console).
     */
    private SplitPane createMainCenterSplitPane() {
        SplitPane verticalSplit = new SplitPane();
        verticalSplit.setOrientation(javafx.geometry.Orientation.VERTICAL);
        verticalSplit.setDividerPositions(0.68);
        verticalSplit.setPadding(new Insets(14));
        verticalSplit.setStyle("-fx-background-color: transparent;");

        // Hàng ngang chứa Bảng 1 và Bảng 2
        SplitPane tablesSplit = new SplitPane();
        tablesSplit.setOrientation(javafx.geometry.Orientation.HORIZONTAL);
        tablesSplit.setDividerPositions(0.45);
        tablesSplit.setStyle("-fx-background-color: transparent;");

        VBox clientPanel = createOnlineClientsPanel();
        VBox sessionPanel = createActiveSessionsPanel();
        tablesSplit.getItems().addAll(clientPanel, sessionPanel);

        // Khung Nhật ký hệ thống ở dưới cùng
        VBox logPanel = createLogConsolePanel();

        verticalSplit.getItems().addAll(tablesSplit, logPanel);
        return verticalSplit;
    }

    /**
     * Khu vực 2: Bảng 1 - Danh sách Client đang Online (TableView).
     * Cột: Client ID (6 số), Địa chỉ IP:Port, Trạng thái, Thời gian kết nối.
     */
    private VBox createOnlineClientsPanel() {
        Label headerTitle = new Label("1. Danh sách Client đang Online");
        headerTitle.getStyleClass().add("panel-header-title");

        Label headerSub = new Label("Quản lý các máy trạm đã đăng ký ID 6 chữ số với Relay Server");
        headerSub.getStyleClass().add("panel-header-subtitle");

        VBox headerBox = new VBox(2, headerTitle, headerSub);

        TableView<ClientTableModel> table = new TableView<>(clientList);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Chưa có Client nào đang kết nối"));
        VBox.setVgrow(table, Priority.ALWAYS);

        // Cột 1: Client ID (6 số)
        TableColumn<ClientTableModel, String> idCol = new TableColumn<>("Client ID (6 số)");
        idCol.setCellValueFactory(data -> data.getValue().clientIdProperty());
        idCol.setMinWidth(115);
        idCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(formatSixDigitId(item));
                    getStyleClass().add("id-cell-text");
                    setAlignment(Pos.CENTER);
                }
            }
        });

        // Cột 2: Địa chỉ IP:Port
        TableColumn<ClientTableModel, String> ipCol = new TableColumn<>("Địa chỉ IP:Port");
        ipCol.setCellValueFactory(data -> data.getValue().remoteAddressProperty());
        ipCol.setMinWidth(135);

        // Cột 3: Trạng thái (Đang rảnh / Đang điều khiển / Đang bị điều khiển)
        TableColumn<ClientTableModel, String> stateCol = new TableColumn<>("Trạng thái");
        stateCol.setCellValueFactory(data -> data.getValue().stateProperty());
        stateCol.setMinWidth(145);
        stateCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(item);
                    if (ClientState.CONTROLLING.getDisplayText().equals(item)) {
                        badge.getStyleClass().add("badge-controlling");
                    } else if (ClientState.BEING_CONTROLLED.getDisplayText().equals(item)) {
                        badge.getStyleClass().add("badge-controlled");
                    } else {
                        badge.getStyleClass().add("badge-idle");
                    }
                    setGraphic(badge);
                    setText(null);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        // Cột 4: Thời gian kết nối
        TableColumn<ClientTableModel, String> timeCol = new TableColumn<>("Thời gian kết nối");
        timeCol.setCellValueFactory(data -> data.getValue().connectedTimeProperty());
        timeCol.setMinWidth(135);

        table.getColumns().add(idCol);
        table.getColumns().add(ipCol);
        table.getColumns().add(stateCol);
        table.getColumns().add(timeCol);

        VBox panel = new VBox(10, headerBox, table);
        panel.getStyleClass().add("panel-card");
        return panel;
    }

    /**
     * Khu vực 3: Bảng 2 - Các phiên ghép cặp hoạt động (TableView).
     * Cột: Session ID, Controller ID, Host ID, Thời gian bắt đầu, Tổng dữ liệu đã Relay (KB/MB), Nút "Ngắt phiên".
     */
    private VBox createActiveSessionsPanel() {
        Label headerTitle = new Label("2. Các phiên ghép cặp hoạt động (Active Sessions)");
        headerTitle.getStyleClass().add("panel-header-title");

        Label headerSub = new Label("Theo dõi băng thông Zero-Parsing Relay và cho phép Admin chủ động ngắt phiên");
        headerSub.getStyleClass().add("panel-header-subtitle");

        VBox headerBox = new VBox(2, headerTitle, headerSub);

        TableView<SessionTableModel> table = new TableView<>(sessionList);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Hiện không có phiên điều khiển nào đang hoạt động"));
        VBox.setVgrow(table, Priority.ALWAYS);

        // Cột 1: Session ID
        TableColumn<SessionTableModel, String> sessionIdCol = new TableColumn<>("Session ID");
        sessionIdCol.setCellValueFactory(data -> data.getValue().sessionIdProperty());
        sessionIdCol.setMinWidth(85);

        // Cột 2: Controller ID (Máy điều khiển)
        TableColumn<SessionTableModel, String> controllerCol = new TableColumn<>("Controller ID (Máy điều khiển)");
        controllerCol.setCellValueFactory(data -> data.getValue().controllerIdProperty());
        controllerCol.setMinWidth(145);
        controllerCol.setCellFactory(col -> createFormattedIdCell());

        // Cột 3: Host ID (Máy bị điều khiển)
        TableColumn<SessionTableModel, String> hostCol = new TableColumn<>("Host ID (Máy bị điều khiển)");
        hostCol.setCellValueFactory(data -> data.getValue().hostIdProperty());
        hostCol.setMinWidth(145);
        hostCol.setCellFactory(col -> createFormattedIdCell());

        // Cột 4: Thời gian bắt đầu
        TableColumn<SessionTableModel, String> startCol = new TableColumn<>("Thời gian bắt đầu");
        startCol.setCellValueFactory(data -> data.getValue().startTimeProperty());
        startCol.setMinWidth(130);

        // Cột 5: Tổng dữ liệu đã Relay (KB/MB)
        TableColumn<SessionTableModel, String> trafficCol = new TableColumn<>("Tổng dữ liệu đã Relay");
        trafficCol.setCellValueFactory(data -> data.getValue().formattedTrafficProperty());
        trafficCol.setMinWidth(130);

        // Cột 6: Nút "Ngắt phiên"
        TableColumn<SessionTableModel, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(105);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button disconnectBtn = new Button("Ngắt phiên");

            {
                disconnectBtn.getStyleClass().add("btn-disconnect-session");
                disconnectBtn.setOnAction(event -> {
                    SessionTableModel sessionModel = getTableView().getItems().get(getIndex());
                    if (sessionModel != null) {
                        String sessionId = sessionModel.getSessionId();
                        relayServer.terminateSessionByAdmin(
                                sessionId,
                                "Admin trên Relay Server đã chủ động ngắt phiên [" + sessionId + "]"
                        );
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(disconnectBtn);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        table.getColumns().add(sessionIdCol);
        table.getColumns().add(controllerCol);
        table.getColumns().add(hostCol);
        table.getColumns().add(startCol);
        table.getColumns().add(trafficCol);
        table.getColumns().add(actionCol);

        VBox panel = new VBox(10, headerBox, table);
        panel.getStyleClass().add("panel-card");
        return panel;
    }

    private TableCell<SessionTableModel, String> createFormattedIdCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(formatSixDigitId(item));
                    getStyleClass().add("id-cell-text");
                    setAlignment(Pos.CENTER);
                }
            }
        };
    }

    /**
     * Khu vực 4: Khung Nhật ký hệ thống (TextArea Log Console ở dưới cùng).
     */
    private VBox createLogConsolePanel() {
        Label headerTitle = new Label("3. Nhật ký Hệ thống (Real-time Server Log Console)");
        headerTitle.getStyleClass().add("panel-header-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button clearLogBtn = new Button("Xóa nhật ký");
        clearLogBtn.getStyleClass().add("btn-clear-log");
        clearLogBtn.setOnAction(e -> logConsoleArea.clear());

        HBox headerBar = new HBox(10, headerTitle, spacer, clearLogBtn);
        headerBar.setAlignment(Pos.CENTER_LEFT);

        logConsoleArea = new TextArea();
        logConsoleArea.setEditable(false);
        logConsoleArea.setWrapText(true);
        logConsoleArea.getStyleClass().add("log-console");
        VBox.setVgrow(logConsoleArea, Priority.ALWAYS);

        VBox panel = new VBox(8, headerBar, logConsoleArea);
        panel.getStyleClass().add("panel-card");
        return panel;
    }

    private void startServerFromUi() {
        String rawPort = portField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(rawPort);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showErrorAlert("Cổng không hợp lệ", "Vui lòng nhập số hiệu cổng TCP hợp lệ từ 1 đến 65535.");
            return;
        }

        try {
            relayServer.start(port);
        } catch (IOException ex) {
            appendLogOnUiThread("[ERROR] Không thể mở cổng " + port + ": " + ex.getMessage());
            showErrorAlert("Không thể khởi động Server",
                    "Không thể lắng nghe trên cổng " + port + ".\nChi tiết: " + ex.getMessage());
        }
    }

    private void stopServerFromUi() {
        Thread.ofVirtual().name("server-stop-worker").start(relayServer::stop);
    }

    private void showErrorAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private static String formatSixDigitId(String id) {
        if (id != null && id.length() == 6) {
            return id.substring(0, 3) + " " + id.substring(3);
        }
        return id;
    }

    // =========================================================================
    // CÁC CALLBACK ĐỒNG BỘ LÊN JAVAFX UI QUA Platform.runLater()
    // =========================================================================

    @Override
    public void onServerStatusChanged(boolean running, int port) {
        Platform.runLater(() -> {
            if (running) {
                String lanIp = detectLocalLanIpv4();
                if (lanIp != null && !lanIp.isBlank()) {
                    String endpoint = lanIp + ":" + port;
                    serverStatusBadge.setText("ĐANG CHẠY (LAN: " + endpoint + ")");
                    serverStatusBadge.setTooltip(new Tooltip("Click để sao chép địa chỉ LAN/Hotspot: " + endpoint));
                    serverStatusBadge.setStyle("-fx-cursor: hand;");
                    serverStatusBadge.setOnMouseClicked(e -> {
                        ClipboardContent cc = new ClipboardContent();
                        cc.putString(lanIp);
                        Clipboard.getSystemClipboard().setContent(cc);
                        appendLogOnUiThread("[INFO] Đã copy IP LAN (" + lanIp + ") vào Clipboard để điền vào Client.");
                    });
                    appendLogOnUiThread("[TIP] Khi demo 2 máy chung Wifi / Hotspot 4G, hãy nhập IP LAN [" + lanIp
                            + "] Port [" + port + "] trên cả 2 Client để kết nối nội bộ siêu mượt (< 5ms, không tốn 4G ra VPS)!");
                } else {
                    serverStatusBadge.setText("ĐANG CHẠY (PORT " + port + ")");
                    serverStatusBadge.setOnMouseClicked(null);
                }
                serverStatusBadge.getStyleClass().removeAll("status-stopped");
                if (!serverStatusBadge.getStyleClass().contains("status-running")) {
                    serverStatusBadge.getStyleClass().add("status-running");
                }
                portField.setDisable(true);
                toggleServerBtn.setText("Dừng Server");
                toggleServerBtn.getStyleClass().removeAll("btn-start");
                if (!toggleServerBtn.getStyleClass().contains("btn-stop")) {
                    toggleServerBtn.getStyleClass().add("btn-stop");
                }
            } else {
                serverStatusBadge.setText("ĐÃ DỪNG");
                serverStatusBadge.getStyleClass().removeAll("status-running");
                if (!serverStatusBadge.getStyleClass().contains("status-stopped")) {
                    serverStatusBadge.getStyleClass().add("status-stopped");
                }
                portField.setDisable(false);
                toggleServerBtn.setText("Khởi động Server");
                toggleServerBtn.getStyleClass().removeAll("btn-stop");
                if (!toggleServerBtn.getStyleClass().contains("btn-start")) {
                    toggleServerBtn.getStyleClass().add("btn-start");
                }
                clientList.clear();
                sessionList.clear();
                clientModelMap.clear();
                sessionModelMap.clear();
                lastTrafficUiUpdateMap.clear();
                updateStatCards();
            }
        });
    }

    @Override
    public void onClientRegistered(ClientHandler client) {
        ClientTableModel model = new ClientTableModel(client);
        Platform.runLater(() -> {
            ClientTableModel existing = clientModelMap.put(client.getClientId(), model);
            if (existing != null) {
                clientList.remove(existing);
            }
            clientList.add(model);
            updateStatCards();
        });
    }

    @Override
    public void onClientStateChanged(ClientHandler client) {
        String clientId = client.getClientId();
        String newStateText = client.getState().getDisplayText();
        Platform.runLater(() -> {
            ClientTableModel model = clientModelMap.get(clientId);
            if (model != null) {
                model.setState(newStateText);
            }
        });
    }

    @Override
    public void onClientDisconnected(String clientId, String remoteAddress) {
        Platform.runLater(() -> {
            ClientTableModel removed = clientModelMap.remove(clientId);
            if (removed != null) {
                clientList.remove(removed);
            }
            updateStatCards();
        });
    }

    @Override
    public void onSessionCreated(RelaySession session) {
        SessionTableModel model = new SessionTableModel(session);
        Platform.runLater(() -> {
            SessionTableModel existing = sessionModelMap.put(session.getSessionId(), model);
            if (existing != null) {
                sessionList.remove(existing);
            }
            sessionList.add(model);
            updateStatCards();
        });
    }

    @Override
    public void onSessionTrafficUpdated(RelaySession session) {
        long now = System.currentTimeMillis();
        String sessionId = session.getSessionId();
        Long lastUpdate = lastTrafficUiUpdateMap.get(sessionId);
        if (lastUpdate != null && (now - lastUpdate) < TRAFFIC_UI_THROTTLE_MS) {
            return;
        }
        lastTrafficUiUpdateMap.put(sessionId, now);

        long currentBytes = session.getTotalRelayedBytes();
        Platform.runLater(() -> {
            SessionTableModel model = sessionModelMap.get(sessionId);
            if (model != null) {
                model.updateTraffic(currentBytes);
                updateTotalTrafficCard();
            }
        });
    }

    @Override
    public void onSessionEnded(RelaySession session, String reason) {
        String sessionId = session.getSessionId();
        lastTrafficUiUpdateMap.remove(sessionId);
        Platform.runLater(() -> {
            SessionTableModel removed = sessionModelMap.remove(sessionId);
            if (removed != null) {
                sessionList.remove(removed);
            }
            updateStatCards();
        });
    }

    @Override
    public void onLog(String message) {
        Platform.runLater(() -> appendLogOnUiThread(message));
    }

    private void appendLogOnUiThread(String message) {
        if (logConsoleArea == null) {
            return;
        }
        if (logConsoleArea.getLength() > MAX_LOG_CHARS) {
            logConsoleArea.deleteText(0, MAX_LOG_CHARS / 2);
        }
        logConsoleArea.appendText(message + "\n");
    }

    private void updateStatCards() {
        onlineClientCountLabel.setText(String.valueOf(clientList.size()));
        activeSessionCountLabel.setText(String.valueOf(sessionList.size()));
        updateTotalTrafficCard();
    }

    private void updateTotalTrafficCard() {
        long activeSum = 0L;
        for (SessionTableModel m : sessionList) {
            activeSum += m.getRawBytes();
        }
        totalTrafficLabel.setText(RelaySession.formatBytes(activeSum));
    }

    @Override
    public void stop() {
        relayServer.stop();
    }

    private static String detectLocalLanIpv4() {
        String fallback = null;
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface nif = interfaces.nextElement();
                if (!nif.isUp() || nif.isLoopback() || nif.isVirtual()) {
                    continue;
                }
                String display = (nif.getDisplayName() != null ? nif.getDisplayName().toLowerCase() : "");
                if (display.contains("virtual") || display.contains("vmware") || display.contains("hyper-v")
                        || display.contains("vbox") || display.contains("loopback") || display.contains("wsl")) {
                    continue;
                }
                Enumeration<InetAddress> addresses = nif.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address ipv4 && !ipv4.isLoopbackAddress() && !ipv4.isLinkLocalAddress()) {
                        String ip = ipv4.getHostAddress();
                        if (ipv4.isSiteLocalAddress()) {
                            return ip;
                        }
                        if (fallback == null) {
                            fallback = ip;
                        }
                    }
                }
            }
        } catch (SocketException ignored) {
        }
        return fallback;
    }
}

