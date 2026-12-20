package com.rdp.client.ui;

import com.rdp.client.network.RelayClientListener;
import com.rdp.client.network.RelayNetworkClient;
import com.rdp.client.util.RecentPartnerStore;
import com.rdp.client.util.ServerPresetStore;
import com.rdp.common.model.ChatMessagePayload;
import com.rdp.common.model.SessionPermissionPayload;
import com.rdp.common.model.SystemInfoResponsePayload;
import com.rdp.common.protocol.ProtocolConstants;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.util.Duration;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.net.URL;
import java.nio.file.Path;
import java.util.List;

/**
 * Giao diện 1: Bảng điều khiển chính ({@code MainStage}) của ứng dụng {@code rdp-client-agent}.
 * <p>
 * Thiết kế theo phong cách UltraViewer / TeamViewer hiện đại:
 * <ul>
 *   <li><b>Top Bar</b>: Nhập IP/Port của Relay Server, nút Kết nối lại, đèn LED báo trạng thái kết nối.</li>
 *   <li><b>Card Trái ("Cho phép điều khiển")</b>: Hiển thị rõ nét "ID của bạn" (6 số) và "Mật khẩu phiên" (4 số)
 *       kèm nút Đổi mật khẩu và nút Copy.</li>
 *   <li><b>Card Phải ("Điều khiển máy tính khác")</b>: Ô nhập "ID đối tác", "Mật khẩu" và nút "Bắt đầu điều khiển".</li>
 * </ul>
 */
public class MainStage implements RelayClientListener {

    private final Stage primaryStage;
    private final RelayNetworkClient networkClient;

    // Thành phần Top Bar
    private MenuButton serverPresetMenuBtn;
    private TextField serverIpField;
    private TextField serverPortField;
    private Button reconnectBtn;
    private Circle statusLed;
    private Label connectionStatusLabel;

    // Thành phần Card Trái ("Cho phép điều khiển")
    private Label myIdValueLabel;
    private Label myPasswordValueLabel;
    private Button refreshPasswordBtn;
    private Button copyIdBtn;
    private Button copyPasswordBtn;
    private CheckBox requireConsentCheckBox;
    private CheckBox viewOnlyAuthCheckBox;

    // Thành phần Card Phải ("Điều khiển máy tính khác")
    private TextField partnerIdField;
    private PasswordField partnerPasswordField;
    private Button startControlBtn;
    private FlowPane recentPartnersFlowPane;

    // Thành phần Footer
    private Label footerMessageLabel;

    // Các cửa sổ phiên điều khiển (Host Consent, Host Overlay & Controller Viewer)
    private volatile HostConsentDialogStage hostConsentDialogStage;
    private volatile HostOverlayStage hostOverlayStage;
    private volatile RemoteSessionStage remoteSessionStage;

    // Bộ theo dõi Clipboard thuần JavaFX (500ms/lần trên FX Thread - loại bỏ hoàn toàn AWT WClipboard tránh deadlock Windows)
    private Timeline fxClipboardMonitor;

    public MainStage(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.networkClient = new RelayNetworkClient(this);
        buildUi();
    }

    private void buildUi() {
        BorderPane root = new BorderPane();
        root.setTop(createTopBar());
        root.setCenter(createMainTwoCardsContainer());
        root.setBottom(createFooterBar());

        Scene scene = new Scene(root, 1080, 620);
        URL cssUrl = getClass().getResource("/com/rdp/client/ui/client.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setTitle("RDP Client Agent - Điều khiển & Chia sẻ Màn hình từ xa");
        primaryStage.setMinWidth(980);
        primaryStage.setMinHeight(580);
        primaryStage.setScene(scene);

        primaryStage.setOnCloseRequest(e -> shutdownAll());
    }

    public void showAndAutoConnect() {
        primaryStage.show();
        triggerConnectToServer(false);
    }

    public void showAndAutoConnect(String host, int port) {
        serverIpField.setText(host);
        serverPortField.setText(String.valueOf(port));
        primaryStage.show();
        triggerConnectToServer(false);
    }

    /**
     * Thanh Top Bar: Chọn nhanh Server mẫu (VPS / Localhost / LAN / Gần đây), nhập IP/Port,
     * nút Kết nối ngay không cần khởi động lại ứng dụng và đèn báo trạng thái.
     */
    private HBox createTopBar() {
        HBox topBar = new HBox(12);
        topBar.getStyleClass().add("client-top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);

        // Thương hiệu ứng dụng
        Label brandTitle = new Label("RDP REMOTE DESKTOP AGENT");
        brandTitle.getStyleClass().add("brand-title");

        Label brandSub = new Label("Host & Controller • Đổi Relay Server trực tiếp");
        brandSub.getStyleClass().add("brand-subtitle");

        VBox brandBox = new VBox(2, brandTitle, brandSub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Đèn báo trạng thái kết nối
        statusLed = new Circle(6.0, Color.web("#ef4444"));
        connectionStatusLabel = new Label("Chưa kết nối");
        connectionStatusLabel.getStyleClass().add("status-text-disconnected");

        HBox statusPill = new HBox(7, statusLed, connectionStatusLabel);
        statusPill.getStyleClass().add("status-pill");
        statusPill.setAlignment(Pos.CENTER);

        // Menu chọn nhanh Server (Cloud VPS, Localhost, IPv4 LAN máy này, lịch sử tùy chỉnh)
        serverPresetMenuBtn = new MenuButton("Server ▾");
        serverPresetMenuBtn.getStyleClass().add("toolbar-menu-btn");
        serverPresetMenuBtn.setOnShowing(e -> rebuildServerPresetMenu());
        rebuildServerPresetMenu();

        // Ô nhập IP / Port Relay Server & nút Kết nối
        Label ipLbl = new Label("IP:");
        ipLbl.getStyleClass().add("top-bar-label");

        serverIpField = new TextField(ProtocolConstants.DEFAULT_SERVER_HOST);
        serverIpField.setPrefWidth(128);
        serverIpField.getStyleClass().add("top-bar-input");
        serverIpField.setOnAction(e -> triggerConnectToServer(true));

        Label portLbl = new Label("Port:");
        portLbl.getStyleClass().add("top-bar-label");

        serverPortField = new TextField(String.valueOf(ProtocolConstants.DEFAULT_SERVER_PORT));
        serverPortField.setPrefWidth(66);
        serverPortField.getStyleClass().add("top-bar-input");
        serverPortField.setOnAction(e -> triggerConnectToServer(true));

        reconnectBtn = new Button("Kết nối");
        reconnectBtn.getStyleClass().add("btn-reconnect");
        reconnectBtn.setOnAction(e -> triggerConnectToServer(true));

        HBox serverConfigBox = new HBox(7, serverPresetMenuBtn, ipLbl, serverIpField, portLbl, serverPortField, reconnectBtn);
        serverConfigBox.setAlignment(Pos.CENTER_RIGHT);

        topBar.getChildren().addAll(brandBox, spacer, statusPill, serverConfigBox);
        return topBar;
    }

    private void rebuildServerPresetMenu() {
        serverPresetMenuBtn.getItems().clear();
        for (ServerPresetStore.ServerEntry preset : ServerPresetStore.getBuiltInPresets()) {
            MenuItem item = new MenuItem(preset.label());
            item.setOnAction(e -> switchServerTo(preset.host(), preset.port()));
            serverPresetMenuBtn.getItems().add(item);
        }

        List<ServerPresetStore.ServerEntry> recentServers = ServerPresetStore.loadRecentCustomServers();
        if (!recentServers.isEmpty()) {
            serverPresetMenuBtn.getItems().add(new SeparatorMenuItem());
            MenuItem header = new MenuItem("— Server gần đây —");
            header.setDisable(true);
            serverPresetMenuBtn.getItems().add(header);
            for (ServerPresetStore.ServerEntry recent : recentServers) {
                MenuItem item = new MenuItem(recent.endpoint());
                item.setOnAction(e -> switchServerTo(recent.host(), recent.port()));
                serverPresetMenuBtn.getItems().add(item);
            }
        }
    }

    private void switchServerTo(String host, int port) {
        serverIpField.setText(host);
        serverPortField.setText(String.valueOf(port));
        triggerConnectToServer(true);
    }

    /**
     * Khu vực chính gồm 2 Card lớn cân đối: Card Trái (Cho phép điều khiển) & Card Phải (Điều khiển máy tính khác).
     */
    private GridPane createMainTwoCardsContainer() {
        GridPane grid = new GridPane();
        grid.setHgap(24);
        grid.setPadding(new Insets(24));
        grid.setAlignment(Pos.CENTER);

        VBox hostCard = createAllowControlCard();
        VBox controllerCard = createControlRemotePcCard();

        GridPane.setHgrow(hostCard, Priority.ALWAYS);
        GridPane.setVgrow(hostCard, Priority.ALWAYS);
        GridPane.setHgrow(controllerCard, Priority.ALWAYS);
        GridPane.setVgrow(controllerCard, Priority.ALWAYS);

        hostCard.setMaxWidth(Double.MAX_VALUE);
        controllerCard.setMaxWidth(Double.MAX_VALUE);

        grid.add(hostCard, 0, 0);
        grid.add(controllerCard, 1, 0);
        return grid;
    }

    /**
     * Card Trái ("Cho phép điều khiển"): Hiển thị rõ nét "ID của bạn" (6 số) và "Mật khẩu phiên" (4 số).
     */
    private VBox createAllowControlCard() {
        Label badge = new Label("VAI TRÒ HOST - MÁY BỊ ĐIỀU KHIỂN");
        badge.getStyleClass().add("card-badge-host");

        Label title = new Label("Cho phép điều khiển");
        title.getStyleClass().add("card-header-title");

        Label desc = new Label("Hãy gửi ID và Mật khẩu phiên bên dưới cho đối tác để họ kết nối vào máy tính của bạn.");
        desc.getStyleClass().add("card-header-desc");
        desc.setWrapText(true);

        // Khung hiển thị "ID của bạn"
        Label idCaption = new Label("ID CỦA BẠN (6 CHỮ SỐ)");
        idCaption.getStyleClass().add("field-caption");

        myIdValueLabel = new Label("--- ---");
        myIdValueLabel.getStyleClass().add("my-id-value");

        copyIdBtn = new Button("Copy ID");
        copyIdBtn.getStyleClass().add("btn-secondary-action");
        copyIdBtn.setOnAction(e -> {
            copyToClipboard(networkClient.getMyClientId());
            setFooterMessage("Đã sao chép ID của bạn (" + networkClient.getMyClientId() + ") vào Clipboard.");
        });

        Region idSpacer = new Region();
        HBox.setHgrow(idSpacer, Priority.ALWAYS);

        HBox idRow = new HBox(10, myIdValueLabel, idSpacer, copyIdBtn);
        idRow.setAlignment(Pos.CENTER_LEFT);

        VBox idBox = new VBox(6, idCaption, idRow);
        idBox.getStyleClass().add("credential-box");

        // Khung hiển thị "Mật khẩu phiên"
        Label passCaption = new Label("MẬT KHẨU PHIÊN (4 CHỮ SỐ NGẪU NHIÊN)");
        passCaption.getStyleClass().add("field-caption");

        myPasswordValueLabel = new Label("----");
        myPasswordValueLabel.getStyleClass().add("my-password-value");

        refreshPasswordBtn = new Button("Đổi mật khẩu");
        refreshPasswordBtn.getStyleClass().add("btn-secondary-action");
        refreshPasswordBtn.setOnAction(e -> {
            networkClient.requestNewSessionPassword();
            setFooterMessage("Đang yêu cầu cấp mật khẩu phiên 4 số mới từ Relay Server...");
        });

        copyPasswordBtn = new Button("Copy");
        copyPasswordBtn.getStyleClass().add("btn-secondary-action");
        copyPasswordBtn.setOnAction(e -> {
            copyToClipboard(networkClient.getMyPassword());
            setFooterMessage("Đã sao chép mật khẩu phiên vào Clipboard.");
        });

        Region passSpacer = new Region();
        HBox.setHgrow(passSpacer, Priority.ALWAYS);

        HBox passButtons = new HBox(8, refreshPasswordBtn, copyPasswordBtn);
        passButtons.setAlignment(Pos.CENTER_RIGHT);

        HBox passRow = new HBox(10, myPasswordValueLabel, passSpacer, passButtons);
        passRow.setAlignment(Pos.CENTER_LEFT);

        VBox passBox = new VBox(6, passCaption, passRow);
        passBox.getStyleClass().add("credential-box");

        // Khung Tùy chọn Bảo mật & Quyền riêng tư của Chủ máy (Host)
        Label secCaption = new Label("TÙY CHỌN BẢO MẬT & QUYỀN RIÊNG TƯ");
        secCaption.getStyleClass().add("field-caption");

        requireConsentCheckBox = new CheckBox("Yêu cầu tôi xác nhận trước khi cho phép điều khiển (15s)");
        requireConsentCheckBox.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");
        requireConsentCheckBox.setOnAction(e -> {
            boolean req = requireConsentCheckBox.isSelected();
            networkClient.setRequireHostConsent(req);
            setFooterMessage(req
                    ? "Đã BẬT chế độ: Hỏi ý kiến xác nhận 15 giây trước khi cho phép đối tác điều khiển."
                    : "Đã TẮT chế độ xác nhận: Đối tác nhập đúng mật khẩu sẽ kết nối ngay.");
        });

        viewOnlyAuthCheckBox = new CheckBox("Chỉ cho phép xem màn hình (Khóa chuột & phím đối tác)");
        viewOnlyAuthCheckBox.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");
        viewOnlyAuthCheckBox.setOnAction(e -> {
            boolean viewOnly = viewOnlyAuthCheckBox.isSelected();
            networkClient.setHostViewOnlyMode(viewOnly);
            if (hostOverlayStage != null) {
                hostOverlayStage.syncViewOnlyStateFromMainStage(viewOnly);
            }
            setFooterMessage(viewOnly
                    ? "Đã BẬT chế độ Chỉ Xem: Đối tác chỉ được xem màn hình, không thể thao tác chuột/phím."
                    : "Đã CẤP QUYỀN điều khiển chuột & bàn phím cho đối tác.");
        });

        VBox securityBox = new VBox(8, secCaption, requireConsentCheckBox, viewOnlyAuthCheckBox);
        securityBox.getStyleClass().add("credential-box");

        Region bottomSpacer = new Region();
        VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

        Label securityNote = new Label("🔒 Bạn có thể dừng chia sẻ bất kỳ lúc nào từ hộp thoại nổi góc dưới màn hình.");
        securityNote.getStyleClass().add("card-header-desc");
        securityNote.setWrapText(true);

        VBox card = new VBox(12, badge, title, desc, new Separator(), idBox, passBox, securityBox, bottomSpacer, securityNote);
        card.getStyleClass().add("main-card");
        card.setPrefWidth(440);
        return card;
    }

    /**
     * Card Phải ("Điều khiển máy tính khác"): Ô nhập "ID đối tác", "Mật khẩu", Lịch sử kết nối gần đây và nút "Bắt đầu điều khiển".
     */
    private VBox createControlRemotePcCard() {
        Label badge = new Label("VAI TRÒ CONTROLLER - MÁY ĐIỀU KHIỂN");
        badge.getStyleClass().add("card-badge-controller");

        Label title = new Label("Điều khiển máy tính khác");
        title.getStyleClass().add("card-header-title");

        Label desc = new Label("Nhập ID (6 số) và Mật khẩu của đối tác để bắt đầu phiên điều khiển từ xa.");
        desc.getStyleClass().add("card-header-desc");
        desc.setWrapText(true);

        // Ô nhập ID đối tác
        Label partnerIdLbl = new Label("ID ĐỐI TÁC");
        partnerIdLbl.getStyleClass().add("field-caption");

        partnerIdField = new TextField();
        partnerIdField.setPromptText("Nhập 6 chữ số (VD: 123 456)");
        partnerIdField.getStyleClass().add("form-input-large");

        VBox partnerIdGroup = new VBox(6, partnerIdLbl, partnerIdField);

        // Lịch sử Kết nối Gần đây (Recent Partner History)
        Label historyCaption = new Label("LỊCH SỬ KẾT NỐI GẦN ĐÂY (CLICK ĐỂ ĐIỀN NHANH)");
        historyCaption.getStyleClass().add("field-caption");

        Button clearHistoryBtn = new Button("Xóa lịch sử");
        clearHistoryBtn.getStyleClass().add("btn-secondary-action");
        clearHistoryBtn.setStyle("-fx-padding: 3 8 3 8; -fx-font-size: 11px;");
        clearHistoryBtn.setOnAction(e -> {
            RecentPartnerStore.clearHistory();
            refreshRecentPartnersChips();
            setFooterMessage("Đã xóa danh sách lịch sử ID đối tác gần đây.");
        });

        Region histSpacer = new Region();
        HBox.setHgrow(histSpacer, Priority.ALWAYS);

        HBox historyHeader = new HBox(8, historyCaption, histSpacer, clearHistoryBtn);
        historyHeader.setAlignment(Pos.CENTER_LEFT);

        recentPartnersFlowPane = new FlowPane(8, 8);
        refreshRecentPartnersChips();

        VBox historyBox = new VBox(6, historyHeader, recentPartnersFlowPane);
        historyBox.getStyleClass().add("credential-box");

        // Ô nhập Mật khẩu đối tác
        Label partnerPassLbl = new Label("MẬT KHẨU");
        partnerPassLbl.getStyleClass().add("field-caption");

        partnerPasswordField = new PasswordField();
        partnerPasswordField.setPromptText("Nhập mật khẩu 4 số của đối tác");
        partnerPasswordField.getStyleClass().add("form-input-large");
        partnerPasswordField.setOnAction(e -> triggerStartRemoteControl());

        VBox partnerPassGroup = new VBox(6, partnerPassLbl, partnerPasswordField);

        Region bottomSpacer = new Region();
        VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

        // Nút "Bắt đầu điều khiển"
        startControlBtn = new Button("Bắt đầu điều khiển  ➔");
        startControlBtn.getStyleClass().add("btn-start-control");
        startControlBtn.setMaxWidth(Double.MAX_VALUE);
        startControlBtn.setOnAction(e -> triggerStartRemoteControl());

        VBox card = new VBox(12, badge, title, desc, new Separator(), partnerIdGroup, historyBox, partnerPassGroup, bottomSpacer, startControlBtn);
        card.getStyleClass().add("main-card");
        card.setPrefWidth(440);
        return card;
    }

    /**
     * Tải và hiển thị các chip gợi ý ID đối tác vừa kết nối gần đây.
     */
    private void refreshRecentPartnersChips() {
        if (recentPartnersFlowPane == null) {
            return;
        }
        recentPartnersFlowPane.getChildren().clear();
        List<String> recentIds = RecentPartnerStore.loadRecentPartnerIds();
        if (recentIds.isEmpty()) {
            Label emptyLbl = new Label("Chưa có lịch sử kết nối gần đây");
            emptyLbl.getStyleClass().add("card-header-desc");
            recentPartnersFlowPane.getChildren().add(emptyLbl);
            return;
        }

        for (String id : recentIds) {
            String formatted = formatSixDigitId(id);
            Button chipBtn = new Button("🕒 " + formatted);
            chipBtn.getStyleClass().add("btn-secondary-action");
            chipBtn.setStyle("-fx-padding: 4 10 4 10; -fx-font-family: 'Consolas', monospace;");
            chipBtn.setOnAction(e -> {
                partnerIdField.setText(formatted);
                partnerPasswordField.requestFocus();
                setFooterMessage("Đã chọn nhanh ID đối tác [" + formatted + "] từ lịch sử.");
            });
            recentPartnersFlowPane.getChildren().add(chipBtn);
        }
    }

    private HBox createFooterBar() {
        HBox footer = new HBox(10);
        footer.getStyleClass().add("footer-bar");
        footer.setAlignment(Pos.CENTER_LEFT);

        footerMessageLabel = new Label("Sẵn sàng kết nối tới Central Relay Server.");
        footerMessageLabel.getStyleClass().add("footer-info-text");

        footer.getChildren().add(footerMessageLabel);
        return footer;
    }

    // =========================================================================
    // XỬ LÝ SỰ KIỆN TỪ NGƯỜI DÙNG
    // =========================================================================

    private void triggerConnectToServer(boolean confirmIfInSession) {
        String ip = serverIpField.getText().trim();
        String portRaw = serverPortField.getText().trim();

        if (ip.isEmpty()) {
            showWarningAlert("Thiếu địa chỉ IP", "Vui lòng nhập địa chỉ IP của Central Relay Server.");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portRaw);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showWarningAlert("Cổng không hợp lệ", "Số hiệu cổng TCP phải nằm trong khoảng 1 - 65535.");
            return;
        }

        if (confirmIfInSession && networkClient.isInActiveSession()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Chuyển đổi Relay Server");
            confirm.setHeaderText(null);
            confirm.setContentText("Bạn đang trong một phiên điều khiển. Ngắt phiên hiện tại và chuyển sang Server "
                    + ip + ":" + port + "?");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }

        closeActiveSessionWindows();
        myIdValueLabel.setText("--- ---");
        myPasswordValueLabel.setText("----");
        networkClient.connectAsync(ip, port);
    }

    private void triggerStartRemoteControl() {
        if (!networkClient.isConnected()) {
            showWarningAlert("Chưa kết nối Server", "Vui lòng kết nối tới Central Relay Server trước khi điều khiển.");
            return;
        }
        if (networkClient.isInActiveSession()) {
            showWarningAlert("Đang trong phiên", "Máy của bạn hiện đang tham gia một phiên điều khiển.");
            return;
        }

        String targetId = partnerIdField.getText().replaceAll("\\s+", "");
        String password = partnerPasswordField.getText().trim();

        if (!targetId.matches("\\d{6}")) {
            showWarningAlert("ID đối tác không hợp lệ", "Vui lòng nhập đúng ID đối tác gồm 6 chữ số.");
            partnerIdField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            showWarningAlert("Thiếu mật khẩu", "Vui lòng nhập mật khẩu phiên của đối tác.");
            partnerPasswordField.requestFocus();
            return;
        }

        setFooterMessage("Đang gửi yêu cầu ghép nối tới đối tác ID " + formatSixDigitId(targetId) + "...");
        networkClient.sendConnectRequest(targetId, password);
    }

    private void copyToClipboard(String text) {
        if (text == null || text.isBlank() || text.contains("-")) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
    }

    private void setFooterMessage(String msg) {
        footerMessageLabel.setText(msg);
    }

    private void showWarningAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // =========================================================================
    // CÁC CALLBACK TỪ RELAY NETWORK CLIENT (CẬP NHẬT QUA Platform.runLater)
    // =========================================================================

    @Override
    public void onConnecting(String host, int port) {
        Platform.runLater(() -> {
            statusLed.setFill(Color.web("#f59e0b"));
            connectionStatusLabel.setText("Đang kết nối...");
            connectionStatusLabel.getStyleClass().removeAll("status-text-connected", "status-text-disconnected");
            if (!connectionStatusLabel.getStyleClass().contains("status-text-connecting")) {
                connectionStatusLabel.getStyleClass().add("status-text-connecting");
            }
            myIdValueLabel.setText("--- ---");
            myPasswordValueLabel.setText("----");
            setFooterMessage("Đang kết nối tới Relay Server " + host + ":" + port + "...");
        });
    }

    @Override
    public void onConnectionStatusChanged(boolean connected, String statusText) {
        Platform.runLater(() -> {
            connectionStatusLabel.getStyleClass().removeAll("status-text-connecting");
            if (connected) {
                statusLed.setFill(Color.web("#10b981"));
                connectionStatusLabel.setText("Đã kết nối Server");
                connectionStatusLabel.getStyleClass().removeAll("status-text-disconnected");
                if (!connectionStatusLabel.getStyleClass().contains("status-text-connected")) {
                    connectionStatusLabel.getStyleClass().add("status-text-connected");
                }
            } else {
                statusLed.setFill(Color.web("#ef4444"));
                connectionStatusLabel.setText("Mất kết nối");
                connectionStatusLabel.getStyleClass().removeAll("status-text-connected");
                if (!connectionStatusLabel.getStyleClass().contains("status-text-disconnected")) {
                    connectionStatusLabel.getStyleClass().add("status-text-disconnected");
                }
                myIdValueLabel.setText("--- ---");
                myPasswordValueLabel.setText("----");
            }
            setFooterMessage(statusText);
        });
    }

    @Override
    public void onRegistered(String myId, String myPassword) {
        Platform.runLater(() -> {
            String host = networkClient.getCurrentServerHost();
            int port = networkClient.getCurrentServerPort();
            ServerPresetStore.recordServerConnection(host, port);
            myIdValueLabel.setText(formatSixDigitId(myId));
            myPasswordValueLabel.setText(myPassword);
            setFooterMessage("Đã nhận ID [" + formatSixDigitId(myId) + "] từ Server "
                    + host + ":" + port + ". Sẵn sàng kết nối!");
        });
    }

    @Override
    public void onConnectFailed(String targetId, String errorMessage) {
        Platform.runLater(() -> {
            setFooterMessage("Kết nối thất bại: " + errorMessage);
            showWarningAlert("Không thể kết nối tới đối tác", errorMessage);
        });
    }

    @Override
    public void onHostConsentRequested(String controllerPartnerId) {
        Platform.runLater(() -> {
            closeActiveSessionWindows();
            setFooterMessage("Đối tác ID [" + formatSixDigitId(controllerPartnerId) + "] đang yêu cầu điều khiển máy bạn (chờ xác nhận 15s)...");

            hostConsentDialogStage = new HostConsentDialogStage(
                    controllerPartnerId,
                    viewOnlyAuthCheckBox.isSelected(),
                    (accepted, viewOnly) -> Platform.runLater(() -> {
                        hostConsentDialogStage = null;
                        viewOnlyAuthCheckBox.setSelected(viewOnly);
                        networkClient.submitHostConsentDecision(accepted, viewOnly);
                        if (!accepted) {
                            setFooterMessage("Đã từ chối yêu cầu kết nối điều khiển từ đối tác ID " + formatSixDigitId(controllerPartnerId) + ".");
                        }
                    })
            );
            hostConsentDialogStage.show();
        });
    }

    @Override
    public void onHostSessionStarted(String controllerPartnerId) {
        Platform.runLater(() -> {
            closeActiveSessionWindows();
            setFooterMessage("Đang chia sẻ màn hình cho đối tác ID: " + formatSixDigitId(controllerPartnerId));

            // Mở Giao diện 2: Hộp thoại nổi góc dưới bên phải màn hình (HostOverlayStage)
            hostOverlayStage = new HostOverlayStage(controllerPartnerId, networkClient, () -> {
                stopFxClipboardMonitor();
                networkClient.stopCurrentSessionLocally("Chủ máy Host đã bấm Dừng chia sẻ ngay");
                setFooterMessage("Bạn đã chủ động dừng chia sẻ màn hình với ID " + formatSixDigitId(controllerPartnerId) + ".");
            });
            hostOverlayStage.show();
            startFxClipboardMonitor(false);
        });
    }

    @Override
    public void onControllerSessionStarted(String hostPartnerId) {
        Platform.runLater(() -> {
            closeActiveSessionWindows();
            // Lưu ID đối tác vào Lịch sử Kết nối Gần đây
            RecentPartnerStore.recordPartnerConnection(hostPartnerId);
            refreshRecentPartnersChips();

            setFooterMessage("Đang điều khiển từ xa máy đối tác ID: " + formatSixDigitId(hostPartnerId));

            // Mở Giao diện 3: Cửa sổ điều khiển từ xa (RemoteSessionStage)
            remoteSessionStage = new RemoteSessionStage(hostPartnerId, networkClient, () -> {
                stopFxClipboardMonitor();
                networkClient.stopCurrentSessionLocally("Controller đã chủ động ngắt kết nối");
                setFooterMessage("Đã ngắt kết nối phiên điều khiển với đối tác ID " + formatSixDigitId(hostPartnerId) + ".");
            });
            remoteSessionStage.show();
            startFxClipboardMonitor(true);
        });
    }

    @Override
    public void onSessionPermissionUpdated(SessionPermissionPayload permission) {
        Platform.runLater(() -> {
            if (remoteSessionStage != null) {
                remoteSessionStage.applyHostPermission(permission);
            }
            if (!permission.isWaitingForConsent() && !permission.isViewOnly()) {
                pollFxClipboardOnce();
            }
            setFooterMessage(permission.getStatusMessage());
        });
    }

    @Override
    public void onRemoteSystemInfoReceived(SystemInfoResponsePayload systemInfo) {
        Platform.runLater(() -> {
            if (remoteSessionStage != null) {
                remoteSessionStage.showRemoteSystemInfo(systemInfo);
            }
        });
    }

    @Override
    public void onScreenFrameReceived(Image image, byte[] rawJpegBytes) {
        // Giải mã JPEG đã xong trên luồng mạng; khi RemoteSessionStage đã sẵn sàng thì chuyển thẳng
        // vào bộ gộp khung hình (coalescing) để tránh xếp hàng đôi Platform.runLater gây đơ giao diện.
        RemoteSessionStage sessionStage = this.remoteSessionStage;
        if (sessionStage != null) {
            sessionStage.updateFrame(image, rawJpegBytes);
        } else {
            Platform.runLater(() -> {
                RemoteSessionStage lateStage = this.remoteSessionStage;
                if (lateStage != null) {
                    lateStage.updateFrame(image, rawJpegBytes);
                }
            });
        }
    }

    @Override
    public void onScreenRegionReceived(
            Image patchImage,
            int fullWidth,
            int fullHeight,
            int x,
            int y,
            int width,
            int height,
            int packetBytes) {
        RemoteSessionStage sessionStage = this.remoteSessionStage;
        if (sessionStage != null) {
            sessionStage.enqueueRegionPatch(patchImage, fullWidth, fullHeight, x, y, width, height, packetBytes);
        } else {
            Platform.runLater(() -> {
                RemoteSessionStage lateStage = this.remoteSessionStage;
                if (lateStage != null) {
                    lateStage.enqueueRegionPatch(patchImage, fullWidth, fullHeight, x, y, width, height, packetBytes);
                }
            });
        }
    }

    @Override
    public void onRemoteCursorMoved(float ratioX, float ratioY) {
        RemoteSessionStage sessionStage = this.remoteSessionStage;
        if (sessionStage != null) {
            sessionStage.enqueueRemoteCursorPosition(ratioX, ratioY);
        }
    }

    @Override
    public void onPingLatencyMeasured(long rttMs) {
        Platform.runLater(() -> {
            RemoteSessionStage sessionStage = this.remoteSessionStage;
            if (sessionStage != null) {
                sessionStage.updatePingLatency(rttMs);
            }
        });
    }

    @Override
    public void onChatMessageReceived(ChatMessagePayload chatMessage) {
        Platform.runLater(() -> {
            if (remoteSessionStage != null) {
                remoteSessionStage.appendIncomingChatMessage(chatMessage);
            }
            if (hostOverlayStage != null) {
                hostOverlayStage.appendIncomingChatMessage(chatMessage);
            }
        });
    }

    @Override
    public void onClipboardSynced(String senderId, String textContent) {
        Platform.runLater(() -> {
            String currentFxClip = Clipboard.getSystemClipboard().getString();
            if (!textContent.equals(currentFxClip)) {
                ClipboardContent content = new ClipboardContent();
                content.putString(textContent);
                Clipboard.getSystemClipboard().setContent(content);
            }

            String notice = "Đã tự động đồng bộ Clipboard từ đối tác (" + textContent.length() + " ký tự).";
            setFooterMessage(notice);
        });
    }

    @Override
    public void onFileTransferProgress(String fileName, long transferredBytes, long totalBytes, boolean incoming) {
        Platform.runLater(() -> {
            if (remoteSessionStage != null) {
                remoteSessionStage.updateFileProgress(fileName, transferredBytes, totalBytes, incoming);
            }
            if (hostOverlayStage != null) {
                hostOverlayStage.updateFileProgress(fileName, transferredBytes, totalBytes, incoming);
            }
        });
    }

    @Override
    public void onFileTransferCompleted(String fileName, Path savedPath, long totalBytes, boolean incoming) {
        Platform.runLater(() -> {
            if (remoteSessionStage != null) {
                remoteSessionStage.completeFileTransfer(fileName, savedPath, incoming);
            }
            if (hostOverlayStage != null) {
                hostOverlayStage.completeFileTransfer(fileName, savedPath, incoming);
            }
            if (incoming) {
                setFooterMessage("Đã nhận thành công file '" + fileName + "' tại: " + savedPath.toAbsolutePath());
            } else {
                setFooterMessage("Đã gửi thành công file '" + fileName + "' sang đối tác.");
            }
        });
    }

    @Override
    public void onFileTransferError(String fileName, String errorMessage) {
        Platform.runLater(() -> {
            String err = "Lỗi truyền file '" + fileName + "': " + errorMessage;
            setFooterMessage(err);
            if (remoteSessionStage != null) {
                remoteSessionStage.appendSystemNotice(err);
            }
            if (hostOverlayStage != null) {
                hostOverlayStage.appendSystemNotice(err);
            }
        });
    }

    @Override
    public void onSessionDisconnected(String partnerId, String reason) {
        Platform.runLater(() -> {
            closeActiveSessionWindows();
            String formattedId = formatSixDigitId(partnerId);
            String fullMessage = "Phiên điều khiển với ID " + formattedId + " đã kết thúc: " + reason;
            setFooterMessage(fullMessage);

            Alert info = new Alert(Alert.AlertType.INFORMATION);
            info.setTitle("Phiên điều khiển đã kết thúc");
            info.setHeaderText(null);
            info.setContentText(fullMessage);
            info.show();
        });
    }

    private void startFxClipboardMonitor(boolean pushInitialClipboard) {
        stopFxClipboardMonitor();
        if (pushInitialClipboard) {
            networkClient.seedLocalClipboardText("");
            pollFxClipboardOnce();
        } else {
            networkClient.seedLocalClipboardText(readFxClipboardStringSafely());
        }
        fxClipboardMonitor = new Timeline(new KeyFrame(Duration.millis(1200), e -> pollFxClipboardOnce()));
        fxClipboardMonitor.setCycleCount(Timeline.INDEFINITE);
        fxClipboardMonitor.play();
    }

    private void stopFxClipboardMonitor() {
        if (fxClipboardMonitor != null) {
            fxClipboardMonitor.stop();
            fxClipboardMonitor = null;
        }
    }

    private void pollFxClipboardOnce() {
        if (!networkClient.canSyncLocalClipboard()) {
            return;
        }
        String text = readFxClipboardStringSafely();
        if (text != null && !text.isEmpty()) {
            networkClient.pushLocalClipboardTextIfChanged(text);
        }
    }

    private static String readFxClipboardStringSafely() {
        try {
            Clipboard clip = Clipboard.getSystemClipboard();
            return clip.hasString() ? clip.getString() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void closeActiveSessionWindows() {
        stopFxClipboardMonitor();
        if (hostConsentDialogStage != null) {
            hostConsentDialogStage.closeDialogQuietly();
            hostConsentDialogStage = null;
        }
        if (hostOverlayStage != null) {
            hostOverlayStage.closeOverlay();
            hostOverlayStage = null;
        }
        if (remoteSessionStage != null) {
            remoteSessionStage.closeSessionStage();
            remoteSessionStage = null;
        }
    }

    public void shutdownAll() {
        closeActiveSessionWindows();
        networkClient.shutdown();
    }

    private static String formatSixDigitId(String id) {
        if (id != null && id.length() == 6) {
            return id.substring(0, 3) + " " + id.substring(3);
        }
        return id != null ? id : "";
    }
}

