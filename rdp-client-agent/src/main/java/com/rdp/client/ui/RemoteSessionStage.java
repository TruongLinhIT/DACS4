package com.rdp.client.ui;

import com.rdp.client.network.RelayNetworkClient;
import com.rdp.common.model.ChatMessagePayload;
import com.rdp.common.model.KeyEventPayload;
import com.rdp.common.model.MouseEventPayload;
import com.rdp.common.model.SessionPermissionPayload;
import com.rdp.common.model.SystemInfoResponsePayload;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Giao diện 3: Cửa sổ điều khiển từ xa ({@code RemoteSessionStage} dành cho vai trò CONTROLLER).
 * <p>
 * Tích hợp đầy đủ các tính năng thực tế:
 * <ul>
 *   <li>Hiển thị luồng hình ảnh {@code SCREEN_FRAME} kèm bộ đếm FPS thời gian thực.</li>
 *   <li>Điều khiển Chuột chuẩn hóa [0.0, 1.0] và Bàn phím (kèm nút bật/tắt chế độ xem khi test cùng máy).</li>
 *   <li><b>Khung Chat Trực tiếp trong Phiên (In-Session Live Chat)</b> đóng/mở linh hoạt bên phải.</li>
 *   <li><b>Truyền File qua Relay Server (Chunked File Transfer)</b> kèm thanh tiến trình {@code ProgressBar}.</li>
 *   <li><b>Đồng bộ Clipboard (Clipboard Sharing)</b> hai chiều.</li>
 *   <li><b>Chụp ảnh màn hình đối tác (Snapshot)</b> và <b>Chế độ Toàn màn hình (Full Screen)</b>.</li>
 * </ul>
 */
public class RemoteSessionStage extends Stage {

    private static final long MOUSE_MOVE_THROTTLE_MS = 16L; // ~60 Hz tối đa cho sự kiện di chuột
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter SNAPSHOT_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final String hostPartnerId;
    private final RelayNetworkClient networkClient;
    private final Runnable onUserDisconnectCallback;

    private final BorderPane rootPane;
    private final ImageView remoteScreenView;
    private final Label fpsBadgeLabel;
    private final Label resolutionBadgeLabel;
    private final ToggleButton inputControlToggle;
    private final Button fullScreenBtn;
    private final Button toggleChatSidebarBtn;

    // Thành phần Sidebar Chat & File Transfer
    private final VBox chatSidebar;
    private final TextArea chatHistoryArea;
    private final TextField chatInputField;
    private final VBox transferStatusBox;
    private final Label transferStatusLabel;
    private final ProgressBar transferProgressBar;

    private final AtomicInteger framesInCurrentSecond = new AtomicInteger(0);
    private final Timeline fpsTimer;
    private long lastMouseMoveSentTime = 0L;
    private volatile byte[] lastRawJpegBytes;
    private boolean chatSidebarVisible = true;
    private int unreadChatCount = 0;
    private boolean hostForcedViewOnly = false;
    private RemoteSystemInfoStage systemInfoStage;

    public RemoteSessionStage(
            String hostPartnerId,
            RelayNetworkClient networkClient,
            Runnable onUserDisconnectCallback) {

        this.hostPartnerId = hostPartnerId;
        this.networkClient = networkClient;
        this.onUserDisconnectCallback = onUserDisconnectCallback;

        setTitle("Đang điều khiển từ xa - Đối tác ID: " + formatId(hostPartnerId));
        setMinWidth(980);
        setMinHeight(600);

        // 1. Thanh công cụ phía trên (Top Toolbar)
        Label partnerLabel = new Label("ID: " + formatId(hostPartnerId));
        partnerLabel.getStyleClass().add("remote-partner-label");

        fpsBadgeLabel = new Label("0 FPS");
        fpsBadgeLabel.getStyleClass().add("remote-fps-badge");

        resolutionBadgeLabel = new Label("Đang kết nối...");
        resolutionBadgeLabel.getStyleClass().add("remote-info-badge");

        // Nút bật/tắt điều khiển chuột/phím (hỗ trợ test 2 cửa sổ trên cùng 1 máy)
        inputControlToggle = new ToggleButton("🎮 Điều khiển: BẬT");
        inputControlToggle.setSelected(true);
        inputControlToggle.setFocusTraversable(false);
        inputControlToggle.getStyleClass().add("btn-toolbar-highlight");
        inputControlToggle.setOnAction(e -> {
            if (inputControlToggle.isSelected()) {
                inputControlToggle.setText("🎮 Điều khiển: BẬT");
                inputControlToggle.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white;");
            } else {
                inputControlToggle.setText("👁️ Chế độ xem (Test cùng máy)");
                inputControlToggle.setStyle("-fx-background-color: #475569; -fx-text-fill: #cbd5e1;");
            }
        });

        // Nút Xem Thông tin Hệ thống Đối tác (Remote System Information)
        Button systemInfoBtn = new Button("ℹ️ Thông tin máy");
        systemInfoBtn.getStyleClass().add("btn-toolbar-action");
        systemInfoBtn.setFocusTraversable(false);
        systemInfoBtn.setOnAction(e -> {
            appendSystemNotice("Đang truy vấn cấu hình hệ thống của máy đối tác...");
            networkClient.requestRemoteSystemInfoAsync();
        });

        // Nút Chụp ảnh màn hình đối tác (Snapshot)
        Button snapshotBtn = new Button("📸 Chụp ảnh");
        snapshotBtn.getStyleClass().add("btn-toolbar-action");
        snapshotBtn.setFocusTraversable(false);
        snapshotBtn.setOnAction(e -> takeSnapshot());

        // Nút Đồng bộ Clipboard
        Button clipboardBtn = new Button("📋 Gửi Clipboard");
        clipboardBtn.getStyleClass().add("btn-toolbar-action");
        clipboardBtn.setFocusTraversable(false);
        clipboardBtn.setOnAction(e -> sendControllerClipboardToHost());

        // Nút Gửi File
        Button sendFileBtn = new Button("📁 Gửi File");
        sendFileBtn.getStyleClass().add("btn-toolbar-action");
        sendFileBtn.setFocusTraversable(false);
        sendFileBtn.setOnAction(e -> chooseAndSendFile());

        // Nút đóng/mở khung Chat trực tiếp
        toggleChatSidebarBtn = new Button("💬 Ẩn Chat");
        toggleChatSidebarBtn.getStyleClass().add("btn-toolbar-action");
        toggleChatSidebarBtn.setFocusTraversable(false);
        toggleChatSidebarBtn.setOnAction(e -> toggleChatSidebar());

        // Nút Toàn màn hình (Full Screen)
        fullScreenBtn = new Button("⛶ Toàn màn hình");
        fullScreenBtn.getStyleClass().add("btn-toolbar-action");
        fullScreenBtn.setFocusTraversable(false);
        fullScreenBtn.setOnAction(e -> setFullScreen(!isFullScreen()));

        fullScreenProperty().addListener((obs, wasFull, isNowFull) ->
                fullScreenBtn.setText(isNowFull ? "🗗 Thoát toàn màn hình" : "⛶ Toàn màn hình"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button disconnectBtn = new Button("Ngắt kết nối");
        disconnectBtn.getStyleClass().add("btn-stop-sharing");
        disconnectBtn.setFocusTraversable(false);
        disconnectBtn.setOnAction(e -> disconnectAndClose());

        HBox topToolbar = new HBox(7,
                partnerLabel,
                fpsBadgeLabel,
                resolutionBadgeLabel,
                spacer,
                inputControlToggle,
                systemInfoBtn,
                snapshotBtn,
                clipboardBtn,
                sendFileBtn,
                toggleChatSidebarBtn,
                fullScreenBtn,
                disconnectBtn
        );
        topToolbar.getStyleClass().add("remote-toolbar");
        topToolbar.setAlignment(Pos.CENTER_LEFT);

        // 2. Khu vực hiển thị màn hình đối tác (ImageView)
        remoteScreenView = new ImageView();
        remoteScreenView.setPreserveRatio(true);
        remoteScreenView.setSmooth(true);
        remoteScreenView.setFocusTraversable(true);
        remoteScreenView.setCursor(Cursor.CROSSHAIR);

        StackPane canvasContainer = new StackPane(remoteScreenView);
        canvasContainer.getStyleClass().add("remote-canvas-container");
        canvasContainer.setAlignment(Pos.CENTER);

        remoteScreenView.fitWidthProperty().bind(canvasContainer.widthProperty());
        remoteScreenView.fitHeightProperty().bind(canvasContainer.heightProperty());

        // 3. Khung Sidebar bên phải: Live Chat & Tiến trình Truyền File
        chatHistoryArea = new TextArea();
        chatHistoryArea.setEditable(false);
        chatHistoryArea.setWrapText(true);
        chatHistoryArea.getStyleClass().add("chat-history-area");
        chatHistoryArea.appendText("[Hệ thống] Đã kết nối tới đối tác ID " + formatId(hostPartnerId) + ".\n");
        VBox.setVgrow(chatHistoryArea, Priority.ALWAYS);

        chatInputField = new TextField();
        chatInputField.setPromptText("Nhập tin nhắn chat...");
        chatInputField.getStyleClass().add("chat-input-field");
        chatInputField.setOnAction(e -> sendChatMessage());
        HBox.setHgrow(chatInputField, Priority.ALWAYS);

        Button sendChatBtn = new Button("Gửi");
        sendChatBtn.getStyleClass().add("btn-send-chat");
        sendChatBtn.setFocusTraversable(false);
        sendChatBtn.setOnAction(e -> sendChatMessage());

        HBox chatInputRow = new HBox(6, chatInputField, sendChatBtn);
        chatInputRow.setAlignment(Pos.CENTER_LEFT);

        transferStatusLabel = new Label("Đang truyền file...");
        transferStatusLabel.getStyleClass().add("transfer-status-label");

        transferProgressBar = new ProgressBar(0.0);
        transferProgressBar.setMaxWidth(Double.MAX_VALUE);
        transferProgressBar.setPrefHeight(12);

        transferStatusBox = new VBox(5, transferStatusLabel, transferProgressBar);
        transferStatusBox.getStyleClass().add("transfer-status-box");
        transferStatusBox.setVisible(false);
        transferStatusBox.setManaged(false);

        Label chatTitle = new Label("💬 Chat & Truyền File trực tiếp");
        chatTitle.getStyleClass().add("chat-sidebar-title");

        chatSidebar = new VBox(10, chatTitle, transferStatusBox, chatHistoryArea, chatInputRow);
        chatSidebar.getStyleClass().add("chat-sidebar");
        chatSidebar.setPrefWidth(295);

        rootPane = new BorderPane();
        rootPane.setTop(topToolbar);
        rootPane.setCenter(canvasContainer);
        rootPane.setRight(chatSidebar);

        Scene scene = new Scene(rootPane, 1280, 720);
        java.net.URL cssUrl = getClass().getResource("/com/rdp/client/ui/client.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        setScene(scene);

        // 4. Đăng ký bộ lắng nghe sự kiện Chuột và Bàn phím
        registerMouseListeners();
        registerKeyboardListeners(scene);

        // 5. Bộ đếm FPS cập nhật mỗi 1 giây
        fpsTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int fps = framesInCurrentSecond.getAndSet(0);
            fpsBadgeLabel.setText(fps + " FPS");
        }));
        fpsTimer.setCycleCount(Timeline.INDEFINITE);
        fpsTimer.play();

        setOnCloseRequest(e -> {
            fpsTimer.stop();
            if (onUserDisconnectCallback != null) {
                onUserDisconnectCallback.run();
            }
        });
    }

    /**
     * Nhận ảnh {@link Image} đã giải mã trên luồng mạng và cập nhật lên {@link ImageView} qua {@code Platform.runLater()}.
     */
    public void updateFrame(Image decodedImage, byte[] rawJpegBytes) {
        this.lastRawJpegBytes = rawJpegBytes;
        framesInCurrentSecond.incrementAndGet();
        int byteLength = (rawJpegBytes != null) ? rawJpegBytes.length : 0;

        Platform.runLater(() -> {
            remoteScreenView.setImage(decodedImage);
            int w = (int) decodedImage.getWidth();
            int h = (int) decodedImage.getHeight();
            int kb = Math.max(1, byteLength / 1024);
            resolutionBadgeLabel.setText(w + "x" + h + " (" + kb + " KB)");
        });
    }

    // =========================================================================
    // CÁC TÍNH NĂNG MỞ RỘNG: CHAT, FILE TRANSFER, CLIPBOARD, SNAPSHOT
    // =========================================================================

    private void toggleChatSidebar() {
        chatSidebarVisible = !chatSidebarVisible;
        if (chatSidebarVisible) {
            unreadChatCount = 0;
            rootPane.setRight(chatSidebar);
            toggleChatSidebarBtn.setText("💬 Ẩn Chat");
        } else {
            rootPane.setRight(null);
            toggleChatSidebarBtn.setText("💬 Mở Chat");
        }
    }

    private void sendChatMessage() {
        String text = chatInputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        chatInputField.clear();
        String timeStr = LocalTime.now().format(TIME_FMT);
        chatHistoryArea.appendText("[" + timeStr + "] Bạn: " + text + "\n");
        networkClient.sendChatMessageAsync(text);
    }

    public void appendIncomingChatMessage(ChatMessagePayload msg) {
        String timeStr = Instant.ofEpochMilli(msg.getTimestamp())
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
                .format(TIME_FMT);
        chatHistoryArea.appendText("[" + timeStr + "] Đối tác (" + formatId(msg.getSenderId()) + "): " + msg.getMessage() + "\n");

        if (!chatSidebarVisible) {
            unreadChatCount++;
            toggleChatSidebarBtn.setText("💬 Mở Chat (" + unreadChatCount + ")");
        }
    }

    public void appendSystemNotice(String notice) {
        String timeStr = LocalTime.now().format(TIME_FMT);
        chatHistoryArea.appendText("[" + timeStr + "] ★ " + notice + "\n");
    }

    private void chooseAndSendFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn File gửi sang máy Đối tác (" + formatId(hostPartnerId) + ")");
        File selected = chooser.showOpenDialog(this);
        if (selected != null && selected.isFile()) {
            appendSystemNotice("Đang gửi file: " + selected.getName() + " (" + (selected.length() / 1024) + " KB)");
            networkClient.sendFileAsync(selected);
        }
    }

    public void updateFileProgress(String fileName, long transferred, long total, boolean incoming) {
        transferStatusBox.setVisible(true);
        transferStatusBox.setManaged(true);
        double ratio = (total > 0) ? ((double) transferred / total) : 1.0;
        int percent = (int) Math.min(100, Math.round(ratio * 100));
        String prefix = incoming ? "⬇ Đang nhận: " : "⬆ Đang gửi: ";
        transferStatusLabel.setText(prefix + fileName + " (" + percent + "%)");
        transferProgressBar.setProgress(ratio);
    }

    public void completeFileTransfer(String fileName, Path savedPath, boolean incoming) {
        transferStatusBox.setVisible(false);
        transferStatusBox.setManaged(false);
        if (incoming) {
            appendSystemNotice("Đã nhận file '" + fileName + "' lưu tại:\n" + savedPath.toAbsolutePath());
        } else {
            appendSystemNotice("Đã gửi hoàn tất file '" + fileName + "' sang máy đối tác.");
        }
    }

    private void sendControllerClipboardToHost() {
        String text = Clipboard.getSystemClipboard().getString();
        if (text == null || text.isEmpty()) {
            appendSystemNotice("Clipboard của bạn hiện không chứa văn bản để gửi.");
            return;
        }
        networkClient.sendClipboardTextAsync(text);
        appendSystemNotice("Đã đồng bộ Clipboard (" + text.length() + " ký tự) sang máy đối tác.");
    }

    /**
     * Chụp ảnh màn hình đối tác hiện tại (Snapshot) và lưu thành file PNG/JPEG.
     */
    private void takeSnapshot() {
        byte[] jpegData = this.lastRawJpegBytes;
        if (jpegData == null || jpegData.length == 0) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Chưa có khung hình");
            alert.setHeaderText(null);
            alert.setContentText("Chưa nhận được khung hình nào từ máy đối tác để chụp ảnh.");
            alert.showAndWait();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu ảnh chụp màn hình đối tác (" + formatId(hostPartnerId) + ")");
        String defaultName = "Snapshot_" + hostPartnerId + "_" + LocalDateTime.now().format(SNAPSHOT_FMT) + ".png";
        chooser.setInitialFileName(defaultName);
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("PNG Image (*.png)", "*.png"),
                new FileChooser.ExtensionFilter("JPEG Image (*.jpg)", "*.jpg")
        );

        File targetFile = chooser.showSaveDialog(this);
        if (targetFile == null) {
            return;
        }

        try {
            if (targetFile.getName().toLowerCase().endsWith(".jpg") || targetFile.getName().toLowerCase().endsWith(".jpeg")) {
                Files.write(targetFile.toPath(), jpegData);
            } else {
                BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(jpegData));
                if (buffered != null) {
                    ImageIO.write(buffered, "png", targetFile);
                } else {
                    Files.write(targetFile.toPath(), jpegData);
                }
            }
            appendSystemNotice("Đã lưu ảnh chụp màn hình tại: " + targetFile.getAbsolutePath());
        } catch (IOException ex) {
            appendSystemNotice("Lỗi khi lưu ảnh chụp màn hình: " + ex.getMessage());
        }
    }

    /**
     * Áp dụng quyền điều khiển nhận từ máy Host (Đang chờ xác nhận 15s, hoặc Chỉ cho phép xem màn hình).
     */
    public void applyHostPermission(SessionPermissionPayload permission) {
        if (permission.isWaitingForConsent()) {
            this.hostForcedViewOnly = true;
            resolutionBadgeLabel.setText("⏳ Đang chờ chủ máy xác nhận (15s)...");
            inputControlToggle.setDisable(true);
            inputControlToggle.setText("⏳ Chờ xác nhận...");
            inputControlToggle.setStyle("-fx-background-color: #b45309; -fx-text-fill: white;");
            appendSystemNotice(permission.getStatusMessage());
            return;
        }

        if (permission.isViewOnly()) {
            this.hostForcedViewOnly = true;
            inputControlToggle.setDisable(true);
            inputControlToggle.setText("🔒 Chủ máy chỉ cho XEM");
            inputControlToggle.setStyle("-fx-background-color: #b45309; -fx-text-fill: white;");
            appendSystemNotice("🔒 " + permission.getStatusMessage());
        } else {
            this.hostForcedViewOnly = false;
            inputControlToggle.setDisable(false);
            if (inputControlToggle.isSelected()) {
                inputControlToggle.setText("🎮 Điều khiển: BẬT");
                inputControlToggle.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white;");
            } else {
                inputControlToggle.setText("👁️ Chế độ xem (Test cùng máy)");
                inputControlToggle.setStyle("-fx-background-color: #475569; -fx-text-fill: #cbd5e1;");
            }
            appendSystemNotice("🔓 " + permission.getStatusMessage());
        }
    }

    /**
     * Hiển thị hộp thoại Bảng Thông tin Hệ thống Đối tác khi nhận gói {@code SYSTEM_INFO_RES}.
     */
    public void showRemoteSystemInfo(SystemInfoResponsePayload sysInfo) {
        appendSystemNotice("Đã nhận bảng thông tin hệ thống của máy " + sysInfo.getHostname() + ".");
        if (systemInfoStage == null) {
            systemInfoStage = new RemoteSystemInfoStage(hostPartnerId, networkClient::requestRemoteSystemInfoAsync);
        }
        systemInfoStage.updateSystemInfo(sysInfo);
        if (!systemInfoStage.isShowing()) {
            systemInfoStage.show();
        } else {
            systemInfoStage.toFront();
        }
    }

    private boolean isInputControlAllowed() {
        return !hostForcedViewOnly && inputControlToggle.isSelected() && remoteScreenView.getImage() != null;
    }

    // =========================================================================
    // XỬ LÝ SỰ KIỆN CHUỘT & BÀN PHÍM ĐIỀU KHIỂN TỪ XA
    // =========================================================================

    private void registerMouseListeners() {
        remoteScreenView.setOnMouseMoved(this::handleMouseMoveOrDrag);
        remoteScreenView.setOnMouseDragged(this::handleMouseMoveOrDrag);

        remoteScreenView.setOnMousePressed(event -> {
            remoteScreenView.requestFocus();
            if (!isInputControlAllowed()) {
                return;
            }
            float[] ratios = computeNormalizedRatios(event.getX(), event.getY());
            int buttonCode = mapMouseButton(event.getButton());
            if (buttonCode > 0) {
                networkClient.sendMouseEventAsync(MouseEventPayload.press(buttonCode, ratios[0], ratios[1]));
            }
        });

        remoteScreenView.setOnMouseReleased(event -> {
            if (!isInputControlAllowed()) {
                return;
            }
            float[] ratios = computeNormalizedRatios(event.getX(), event.getY());
            int buttonCode = mapMouseButton(event.getButton());
            if (buttonCode > 0) {
                networkClient.sendMouseEventAsync(MouseEventPayload.release(buttonCode, ratios[0], ratios[1]));
            }
        });

        remoteScreenView.setOnScroll((ScrollEvent event) -> {
            if (!isInputControlAllowed()) {
                return;
            }
            double deltaY = event.getDeltaY();
            if (Math.abs(deltaY) < 0.01) {
                return;
            }
            int wheelNotches = (deltaY > 0) ? -1 : 1;
            float[] ratios = computeNormalizedRatios(event.getX(), event.getY());
            networkClient.sendMouseEventAsync(MouseEventPayload.wheel(wheelNotches, ratios[0], ratios[1]));
        });
    }

    private void handleMouseMoveOrDrag(MouseEvent event) {
        if (!isInputControlAllowed()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastMouseMoveSentTime < MOUSE_MOVE_THROTTLE_MS) {
            return;
        }
        lastMouseMoveSentTime = now;

        float[] ratios = computeNormalizedRatios(event.getX(), event.getY());
        networkClient.sendMouseEventAsync(MouseEventPayload.move(ratios[0], ratios[1]));
    }

    private float[] computeNormalizedRatios(double localX, double localY) {
        Bounds bounds = remoteScreenView.getBoundsInLocal();
        double viewWidth = Math.max(1.0, bounds.getWidth());
        double viewHeight = Math.max(1.0, bounds.getHeight());

        float ratioX = (float) Math.max(0.0, Math.min(1.0, localX / viewWidth));
        float ratioY = (float) Math.max(0.0, Math.min(1.0, localY / viewHeight));
        return new float[]{ratioX, ratioY};
    }

    /**
     * Bắt sự kiện bàn phím trên {@link Scene}, nhưng bỏ qua nếu người dùng đang gõ chữ trong ô Chat!
     */
    private void registerKeyboardListeners(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getTarget() instanceof TextInputControl || chatInputField.isFocused()) {
                return;
            }
            if (!isInputControlAllowed()) {
                return;
            }
            int keyCode = event.getCode().getCode();
            if (keyCode > 0) {
                networkClient.sendKeyEventAsync(KeyEventPayload.press(keyCode));
                event.consume();
            }
        });

        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getTarget() instanceof TextInputControl || chatInputField.isFocused()) {
                return;
            }
            if (!isInputControlAllowed()) {
                return;
            }
            int keyCode = event.getCode().getCode();
            if (keyCode > 0) {
                networkClient.sendKeyEventAsync(KeyEventPayload.release(keyCode));
                event.consume();
            }
        });
    }

    private void disconnectAndClose() {
        closeSessionStage();
        if (onUserDisconnectCallback != null) {
            onUserDisconnectCallback.run();
        }
    }

    public void closeSessionStage() {
        fpsTimer.stop();
        if (systemInfoStage != null && systemInfoStage.isShowing()) {
            systemInfoStage.close();
            systemInfoStage = null;
        }
        if (isShowing()) {
            close();
        }
    }

    private static int mapMouseButton(MouseButton button) {
        return switch (button) {
            case PRIMARY -> 1;
            case MIDDLE -> 2;
            case SECONDARY -> 3;
            default -> 0;
        };
    }

    private static String formatId(String id) {
        if (id != null && id.length() == 6) {
            return id.substring(0, 3) + " " + id.substring(3);
        }
        return id != null ? id : "";
    }
}
