package com.rdp.client.ui;

import com.rdp.client.network.RelayNetworkClient;
import com.rdp.common.model.ChatMessagePayload;
import com.rdp.common.model.KeyEventPayload;
import com.rdp.common.model.MouseEventPayload;
import com.rdp.common.model.SessionPermissionPayload;
import com.rdp.common.model.StreamConfigPayload;
import com.rdp.common.model.SystemInfoResponsePayload;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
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
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Giao diện 3: Cửa sổ điều khiển từ xa ({@code RemoteSessionStage} dành cho vai trò CONTROLLER).
 * <p>
 * Kiến trúc hiển thị &amp; điều khiển độ trễ thấp (mô phỏng TeamViewer / UltraViewer):
 * <ul>
 *   <li>Ghép mảnh vùng ảnh thay đổi ({@code SCREEN_REGION}) trực tiếp lên {@link WritableImage} với tối đa
 *       1 lệnh {@code Platform.runLater()} mỗi xung nhịp JavaFX (khử hoàn toàn lỗi đơ giao diện).</li>
 *   <li>Hiển thị lớp phủ con trỏ chuột từ xa bằng Vector GPU ({@code CURSOR_POS} 8 bytes) mượt mà,
 *       tự ẩn khi người điều khiển đang trực tiếp rê chuột để đạt cảm giác con trỏ tức thời 0 ms.</li>
 *   <li>Mặc định bật chế độ <b>Tự động thích ứng mạng (4G/LAN)</b> kết hợp {@code FRAME_ACK} Flow Control.</li>
 * </ul>
 */
public class RemoteSessionStage extends Stage {

    private static final long MOUSE_MOVE_THROTTLE_MS = 16L; // ~60 Hz tối đa cho sự kiện di chuột
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter SNAPSHOT_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private record VisualUpdate(
            boolean fullFrame,
            Image image,
            int fullW,
            int fullH,
            int x,
            int y,
            int w,
            int h
    ) {
    }

    private final String hostPartnerId;
    private final RelayNetworkClient networkClient;
    private final Runnable onUserDisconnectCallback;

    private final BorderPane rootPane;
    private final StackPane canvasContainer;
    private final ImageView remoteScreenView;
    private final Polygon remoteCursorOverlay;
    private WritableImage compositeCanvas;

    private final Label fpsBadgeLabel;
    private final Label pingBadgeLabel;
    private final Label bandwidthBadgeLabel;
    private final Label resolutionBadgeLabel;
    private final ToggleButton inputControlToggle;
    private final ComboBox<String> qualityComboBox;
    private final MenuButton shortcutMenuBtn;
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
    private final AtomicLong bytesInCurrentSecond = new AtomicLong(0L);
    private final ConcurrentLinkedQueue<VisualUpdate> visualUpdateQueue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean frameRenderScheduled = new AtomicBoolean(false);
    private final AtomicBoolean cursorRenderScheduled = new AtomicBoolean(false);
    private final AtomicLong lastLocalMouseControlMs = new AtomicLong(0L);

    private volatile float remoteCursorRatioX = 0.5f;
    private volatile float remoteCursorRatioY = 0.5f;
    private volatile boolean hasRemoteCursorPos = false;
    private long lastKeyframeSyncRequestMs = 0L;
    private int consecutiveNoInitialFrameSeconds = 0;

    private final Timeline telemetryTimer;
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

        pingBadgeLabel = new Label("Ping: -- ms");
        pingBadgeLabel.getStyleClass().add("remote-ping-badge");
        pingBadgeLabel.setTooltip(new Tooltip("Độ trễ khứ hồi (RTT) từ Controller tới Host qua Central Relay Server"));

        bandwidthBadgeLabel = new Label("⬇ 0 KB/s");
        bandwidthBadgeLabel.getStyleClass().add("remote-bw-badge");
        bandwidthBadgeLabel.setTooltip(new Tooltip("Lưu lượng vùng thay đổi thời gian thực (0 KB/s khi màn hình đứng yên)"));

        resolutionBadgeLabel = new Label("Đang kết nối...");
        resolutionBadgeLabel.getStyleClass().add("remote-info-badge");

        // Nút bật/tắt điều khiển chuột/phím (hỗ trợ test 2 cửa sổ trên cùng 1 máy)
        inputControlToggle = new ToggleButton("🎮 ĐK: BẬT");
        inputControlToggle.setSelected(true);
        inputControlToggle.setFocusTraversable(false);
        inputControlToggle.getStyleClass().add("btn-toolbar-highlight");
        inputControlToggle.setTooltip(new Tooltip("Bật/Tắt gửi sự kiện chuột và bàn phím sang máy đối tác"));
        inputControlToggle.setOnAction(e -> {
            if (inputControlToggle.isSelected()) {
                inputControlToggle.setText("🎮 ĐK: BẬT");
                inputControlToggle.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white;");
            } else {
                inputControlToggle.setText("👁️ Chỉ xem");
                inputControlToggle.setStyle("-fx-background-color: #475569; -fx-text-fill: #cbd5e1;");
                networkClient.sendReleaseAllModifiersAsync();
                refreshRemoteCursorOverlayOnFxThread();
            }
        });

        // Menu chọn chất lượng hình ảnh động (Mặc định: Tự động thích ứng 4G/LAN như TeamViewer)
        qualityComboBox = new ComboBox<>();
        qualityComboBox.getItems().addAll(
                "🤖 Tự động (4G/LAN)",
                "🎨 Cân bằng",
                "✨ Sắc nét (HD)",
                "⚡ Mượt / Tiết kiệm"
        );
        qualityComboBox.getSelectionModel().selectFirst();
        qualityComboBox.setFocusTraversable(false);
        qualityComboBox.getStyleClass().add("toolbar-combo");
        qualityComboBox.setTooltip(new Tooltip("Tự động co giãn chất lượng & độ phân giải theo tốc độ mạng 4G/LAN"));
        qualityComboBox.setOnAction(e -> {
            requestCurrentStreamConfig();
            appendSystemNotice("Đã chuyển chế độ truyền hình ảnh sang: " + qualityComboBox.getValue());
        });

        // Menu gửi nhanh phím tắt hệ thống & chống kẹt phím (Quick Shortcuts)
        shortcutMenuBtn = createShortcutMenuButton();

        // Nút Xem Thông tin Hệ thống Đối tác (Remote System Information)
        Button systemInfoBtn = new Button("ℹ Thông tin máy");
        systemInfoBtn.getStyleClass().add("btn-toolbar-action");
        systemInfoBtn.setFocusTraversable(false);
        systemInfoBtn.setTooltip(new Tooltip("Xem cấu hình phần cứng, RAM, CPU và ổ đĩa của máy đối tác"));
        systemInfoBtn.setOnAction(e -> {
            appendSystemNotice("Đang truy vấn cấu hình hệ thống của máy đối tác...");
            networkClient.requestRemoteSystemInfoAsync();
        });

        // Nút Chụp ảnh màn hình đối tác (Snapshot)
        Button snapshotBtn = new Button("📸 Chụp");
        snapshotBtn.getStyleClass().add("btn-toolbar-action");
        snapshotBtn.setFocusTraversable(false);
        snapshotBtn.setTooltip(new Tooltip("Chụp ảnh màn hình đối tác (Snapshot PNG/JPG)"));
        snapshotBtn.setOnAction(e -> takeSnapshot());

        // Nút Gửi File
        Button sendFileBtn = new Button("📁 File");
        sendFileBtn.getStyleClass().add("btn-toolbar-action");
        sendFileBtn.setFocusTraversable(false);
        sendFileBtn.setTooltip(new Tooltip("Chọn File hoặc kéo-thả trực tiếp File vào màn hình để gửi"));
        sendFileBtn.setOnAction(e -> chooseAndSendFile());

        // Nút đóng/mở khung Chat trực tiếp
        toggleChatSidebarBtn = new Button("💬 Chat");
        toggleChatSidebarBtn.getStyleClass().add("btn-toolbar-action");
        toggleChatSidebarBtn.setFocusTraversable(false);
        toggleChatSidebarBtn.setOnAction(e -> toggleChatSidebar());

        // Nút Toàn màn hình (Full Screen)
        fullScreenBtn = new Button("⛶");
        fullScreenBtn.getStyleClass().add("btn-toolbar-action");
        fullScreenBtn.setFocusTraversable(false);
        fullScreenBtn.setTooltip(new Tooltip("Bật/Tắt chế độ Toàn màn hình"));
        fullScreenBtn.setOnAction(e -> setFullScreen(!isFullScreen()));

        fullScreenProperty().addListener((obs, wasFull, isNowFull) ->
                fullScreenBtn.setText(isNowFull ? "🗗" : "⛶"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button disconnectBtn = new Button("Ngắt");
        disconnectBtn.getStyleClass().add("btn-stop-sharing");
        disconnectBtn.setFocusTraversable(false);
        disconnectBtn.setTooltip(new Tooltip("Ngắt kết nối phiên điều khiển"));
        disconnectBtn.setOnAction(e -> disconnectAndClose());

        HBox topToolbar = new HBox(6,
                partnerLabel,
                fpsBadgeLabel,
                pingBadgeLabel,
                bandwidthBadgeLabel,
                resolutionBadgeLabel,
                spacer,
                inputControlToggle,
                qualityComboBox,
                shortcutMenuBtn,
                systemInfoBtn,
                snapshotBtn,
                sendFileBtn,
                toggleChatSidebarBtn,
                fullScreenBtn,
                disconnectBtn
        );
        topToolbar.getStyleClass().add("remote-toolbar");
        topToolbar.setAlignment(Pos.CENTER_LEFT);

        // 2. Khu vực hiển thị màn hình đối tác (ImageView + Lớp phủ con trỏ Vector GPU)
        remoteScreenView = new ImageView();
        remoteScreenView.setPreserveRatio(true);
        remoteScreenView.setSmooth(true);
        remoteScreenView.setFocusTraversable(true);
        remoteScreenView.setCursor(Cursor.DEFAULT);

        remoteCursorOverlay = createRemoteCursorPolygon();

        canvasContainer = new StackPane(remoteScreenView, remoteCursorOverlay);
        canvasContainer.getStyleClass().add("remote-canvas-container");
        canvasContainer.setAlignment(Pos.CENTER);

        remoteScreenView.fitWidthProperty().bind(canvasContainer.widthProperty());
        remoteScreenView.fitHeightProperty().bind(canvasContainer.heightProperty());

        canvasContainer.widthProperty().addListener((obs, o, n) -> refreshRemoteCursorOverlayOnFxThread());
        canvasContainer.heightProperty().addListener((obs, o, n) -> refreshRemoteCursorOverlayOnFxThread());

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

        Label chatTitle = new Label("💬 Chat & Truyền File");
        chatTitle.getStyleClass().add("chat-sidebar-title");

        Button openReceivedFolderBtn = new Button("📂 Thư mục nhận");
        openReceivedFolderBtn.getStyleClass().add("btn-toolbar-action");
        openReceivedFolderBtn.setFocusTraversable(false);
        openReceivedFolderBtn.setStyle("-fx-padding: 3 8 3 8; -fx-font-size: 11px;");
        openReceivedFolderBtn.setTooltip(new Tooltip("Mở thư mục Downloads/RDP_Received_Files"));
        openReceivedFolderBtn.setOnAction(e -> RelayNetworkClient.openReceivedFilesDirectory());

        Region chatHeaderSpacer = new Region();
        HBox.setHgrow(chatHeaderSpacer, Priority.ALWAYS);

        HBox chatHeaderRow = new HBox(6, chatTitle, chatHeaderSpacer, openReceivedFolderBtn);
        chatHeaderRow.setAlignment(Pos.CENTER_LEFT);

        chatSidebar = new VBox(10, chatHeaderRow, transferStatusBox, chatHistoryArea, chatInputRow);
        chatSidebar.getStyleClass().add("chat-sidebar");
        chatSidebar.setPrefWidth(295);

        attachFileDragAndDrop(canvasContainer);
        attachFileDragAndDrop(chatSidebar);

        rootPane = new BorderPane();
        rootPane.setTop(topToolbar);
        rootPane.setCenter(canvasContainer);
        rootPane.setRight(chatSidebar);

        Scene scene = new Scene(rootPane, 1340, 740);
        java.net.URL cssUrl = getClass().getResource("/com/rdp/client/ui/client.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        setScene(scene);

        // 4. Đăng ký bộ lắng nghe sự kiện Chuột và Bàn phím
        registerMouseListeners();
        registerKeyboardListeners(scene);

        focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
            if (isNowFocused) {
                syncFxClipboardNow();
            } else {
                networkClient.sendReleaseAllModifiersAsync();
            }
        });

        // 5. Bộ đo Telemetry mỗi 1 giây (chỉ xin lại Keyframe nếu chưa nhận được khung hình đầu tiên sau 2 giây)
        telemetryTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int fps = framesInCurrentSecond.getAndSet(0);
            long bytesPerSec = bytesInCurrentSecond.getAndSet(0L);
            fpsBadgeLabel.setText(fps + " FPS");
            bandwidthBadgeLabel.setText("⬇ " + formatBandwidth(bytesPerSec));
            refreshRemoteCursorOverlayOnFxThread();

            if (!hostForcedViewOnly && compositeCanvas == null) {
                consecutiveNoInitialFrameSeconds++;
                if (consecutiveNoInitialFrameSeconds >= 2) {
                    consecutiveNoInitialFrameSeconds = 0;
                    requestCurrentStreamConfig();
                }
            } else {
                consecutiveNoInitialFrameSeconds = 0;
            }
        }));
        telemetryTimer.setCycleCount(Timeline.INDEFINITE);
        telemetryTimer.play();

        // Khởi tạo phiên với chế độ Auto Adaptive (4G/LAN) và yêu cầu Host gửi ngay Keyframe đầu tiên
        requestCurrentStreamConfig();

        setOnCloseRequest(e -> {
            telemetryTimer.stop();
            networkClient.sendReleaseAllModifiersAsync();
            if (onUserDisconnectCallback != null) {
                onUserDisconnectCallback.run();
            }
        });
    }

    private static Polygon createRemoteCursorPolygon() {
        Polygon arrow = new Polygon(
                0.0, 0.0,
                0.0, 17.0,
                4.8, 13.2,
                8.4, 20.0,
                11.0, 18.4,
                7.4, 12.0,
                13.2, 12.0
        );
        arrow.setFill(Color.WHITE);
        arrow.setStroke(Color.web("#0f172a"));
        arrow.setStrokeWidth(1.4);
        arrow.setManaged(false);
        arrow.setMouseTransparent(true);
        arrow.setVisible(false);
        return arrow;
    }

    /**
     * Nhận Keyframe đầy đủ {@code SCREEN_FRAME} (đã giải mã trên luồng mạng).
     * Xóa ngay mọi mảnh ghép cũ chưa kịp vẽ để đảm bảo giao diện luôn bắt kịp thời gian thực.
     */
    public void updateFrame(Image decodedImage, byte[] rawJpegBytes) {
        if (decodedImage == null) {
            return;
        }
        this.lastRawJpegBytes = rawJpegBytes;
        framesInCurrentSecond.incrementAndGet();
        int byteLength = (rawJpegBytes != null) ? rawJpegBytes.length : 0;
        bytesInCurrentSecond.addAndGet(byteLength);

        visualUpdateQueue.clear();
        visualUpdateQueue.offer(new VisualUpdate(true, decodedImage, 0, 0, 0, 0, 0, 0));
        schedulePendingFrameRender();
    }

    /**
     * Nhận mảnh ảnh vùng thay đổi {@code SCREEN_REGION} (đã giải mã trên luồng mạng) và xếp vào bộ ghép WritableImage.
     */
    public void enqueueRegionPatch(
            Image patchImage,
            int fullWidth,
            int fullHeight,
            int x,
            int y,
            int width,
            int height,
            int packetBytes) {
        if (patchImage == null) {
            return;
        }
        framesInCurrentSecond.incrementAndGet();
        bytesInCurrentSecond.addAndGet(Math.max(0, packetBytes));

        visualUpdateQueue.offer(new VisualUpdate(false, patchImage, fullWidth, fullHeight, x, y, width, height));
        schedulePendingFrameRender();
    }

    private void schedulePendingFrameRender() {
        if (frameRenderScheduled.compareAndSet(false, true)) {
            Platform.runLater(this::renderPendingUpdatesOnFxThread);
        }
    }

    private void renderPendingUpdatesOnFxThread() {
        try {
            VisualUpdate op;
            boolean needKeyframeResync = false;

            while ((op = visualUpdateQueue.poll()) != null) {
                PixelReader reader = op.image().getPixelReader();
                if (reader == null) {
                    continue;
                }
                if (op.fullFrame()) {
                    int w = (int) op.image().getWidth();
                    int h = (int) op.image().getHeight();
                    if (w <= 0 || h <= 0) {
                        continue;
                    }
                    if (compositeCanvas == null
                            || (int) compositeCanvas.getWidth() != w
                            || (int) compositeCanvas.getHeight() != h) {
                        compositeCanvas = new WritableImage(reader, w, h);
                        remoteScreenView.setImage(compositeCanvas);
                    } else {
                        compositeCanvas.getPixelWriter().setPixels(0, 0, w, h, reader, 0, 0);
                    }
                    resolutionBadgeLabel.setText(w + "x" + h);
                } else {
                    if (compositeCanvas == null
                            || (int) compositeCanvas.getWidth() != op.fullW()
                            || (int) compositeCanvas.getHeight() != op.fullH()) {
                        needKeyframeResync = true;
                        continue;
                    }
                    int pw = Math.min((int) op.image().getWidth(), op.fullW() - op.x());
                    int ph = Math.min((int) op.image().getHeight(), op.fullH() - op.y());
                    if (pw > 0 && ph > 0 && op.x() >= 0 && op.y() >= 0) {
                        compositeCanvas.getPixelWriter().setPixels(op.x(), op.y(), pw, ph, reader, 0, 0);
                    }
                }
            }

            refreshRemoteCursorOverlayOnFxThread();

            if (needKeyframeResync) {
                long now = System.currentTimeMillis();
                if (now - lastKeyframeSyncRequestMs >= 1500L) {
                    lastKeyframeSyncRequestMs = now;
                    requestCurrentStreamConfig();
                }
            }
        } finally {
            frameRenderScheduled.set(false);
            if (!visualUpdateQueue.isEmpty()) {
                schedulePendingFrameRender();
            }
        }
    }

    /**
     * Nhận tọa độ con trỏ chuột 8 bytes từ Host và cập nhật lớp phủ Vector mượt mà (gộp tối đa 1 lần vẽ mỗi nhịp UI).
     */
    public void enqueueRemoteCursorPosition(float ratioX, float ratioY) {
        this.remoteCursorRatioX = ratioX;
        this.remoteCursorRatioY = ratioY;
        this.hasRemoteCursorPos = true;
        if (cursorRenderScheduled.compareAndSet(false, true)) {
            Platform.runLater(() -> {
                cursorRenderScheduled.set(false);
                refreshRemoteCursorOverlayOnFxThread();
            });
        }
    }

    private void refreshRemoteCursorOverlayOnFxThread() {
        if (!hasRemoteCursorPos || compositeCanvas == null) {
            remoteCursorOverlay.setVisible(false);
            return;
        }
        // Khi người điều khiển đang trực tiếp rê chuột, ẩn bóng con trỏ từ xa trong 700ms để có cảm giác chuột 0ms tức thời
        boolean activelyControllingMouse = isInputControlAllowed()
                && (System.currentTimeMillis() - lastLocalMouseControlMs.get() < 700L);
        if (activelyControllingMouse) {
            remoteCursorOverlay.setVisible(false);
            return;
        }

        Bounds imgBounds = remoteScreenView.getBoundsInParent();
        if (imgBounds.getWidth() <= 1.0 || imgBounds.getHeight() <= 1.0) {
            remoteCursorOverlay.setVisible(false);
            return;
        }
        double px = imgBounds.getMinX() + remoteCursorRatioX * imgBounds.getWidth();
        double py = imgBounds.getMinY() + remoteCursorRatioY * imgBounds.getHeight();
        remoteCursorOverlay.setLayoutX(px);
        remoteCursorOverlay.setLayoutY(py);
        remoteCursorOverlay.setVisible(true);
    }

    /**
     * Cập nhật huy hiệu độ trễ mạng (RTT Ping - ms) lên thanh Toolbar qua {@code Platform.runLater()}.
     */
    public void updatePingLatency(long rttMs) {
        Platform.runLater(() -> {
            pingBadgeLabel.setText("Ping: " + rttMs + " ms");
            if (rttMs < 60) {
                pingBadgeLabel.setStyle("-fx-background-color: rgba(16, 185, 129, 0.16); -fx-text-fill: #34d399; -fx-border-color: #059669;");
            } else if (rttMs < 150) {
                pingBadgeLabel.setStyle("-fx-background-color: rgba(245, 158, 11, 0.2); -fx-text-fill: #fbbf24; -fx-border-color: #d97706;");
            } else {
                pingBadgeLabel.setStyle("-fx-background-color: rgba(239, 68, 68, 0.2); -fx-text-fill: #f87171; -fx-border-color: #dc2626;");
            }
        });
    }

    private MenuButton createShortcutMenuButton() {
        MenuItem winD = new MenuItem("Win + D  (Hiện Desktop)");
        winD.setOnAction(e -> sendRemoteShortcut("Win + D", KeyEventPayload.SHORTCUT_WIN_D));

        MenuItem taskMgr = new MenuItem("Ctrl + Shift + Esc  (Task Manager)");
        taskMgr.setOnAction(e -> sendRemoteShortcut("Ctrl + Shift + Esc", KeyEventPayload.SHORTCUT_TASK_MANAGER));

        MenuItem winE = new MenuItem("Win + E  (File Explorer)");
        winE.setOnAction(e -> sendRemoteShortcut("Win + E", KeyEventPayload.SHORTCUT_WIN_E));

        MenuItem winR = new MenuItem("Win + R  (Hộp thoại Run)");
        winR.setOnAction(e -> sendRemoteShortcut("Win + R", KeyEventPayload.SHORTCUT_WIN_R));

        MenuItem altTab = new MenuItem("Alt + Tab  (Chuyển cửa sổ)");
        altTab.setOnAction(e -> sendRemoteShortcut("Alt + Tab", KeyEventPayload.SHORTCUT_ALT_TAB));

        MenuItem altF4 = new MenuItem("Alt + F4  (Đóng cửa sổ đang chọn)");
        altF4.setOnAction(e -> sendRemoteShortcut("Alt + F4", KeyEventPayload.SHORTCUT_ALT_F4));

        MenuItem releaseKeys = new MenuItem("Nhả toàn bộ phím bị kẹt (Reset Keys)");
        releaseKeys.setOnAction(e -> {
            networkClient.sendReleaseAllModifiersAsync();
            appendSystemNotice("Đã gửi lệnh nhả toàn bộ phím bổ trợ (Ctrl/Shift/Alt/Win) sang máy đối tác.");
        });

        MenuItem refreshScreen = new MenuItem("Làm mới hình ảnh (Refresh Screen)");
        refreshScreen.setOnAction(e -> {
            requestCurrentStreamConfig();
            appendSystemNotice("Đã gửi yêu cầu làm mới toàn bộ khung hình tới máy đối tác.");
        });

        MenuButton menuBtn = new MenuButton("Phím tắt");
        menuBtn.getStyleClass().add("toolbar-menu-btn");
        menuBtn.setFocusTraversable(false);
        menuBtn.setTooltip(new Tooltip("Gửi nhanh tổ hợp phím tắt hệ thống sang máy đối tác"));
        menuBtn.setOnShowing(e -> networkClient.sendReleaseAllModifiersAsync());
        menuBtn.getItems().addAll(winD, taskMgr, winE, winR, altTab, altF4,
                new SeparatorMenuItem(), refreshScreen, releaseKeys);
        return menuBtn;
    }

    private void sendRemoteShortcut(String label, int shortcutCode) {
        if (!isInputControlAllowed()) {
            appendSystemNotice("Không thể gửi phím tắt (" + label + ") khi đang ở chế độ Chỉ xem.");
            return;
        }
        networkClient.sendSpecialShortcutAsync(shortcutCode);
        appendSystemNotice("Đã gửi tổ hợp phím tắt: " + label);
    }

    private void attachFileDragAndDrop(Region dropTarget) {
        dropTarget.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
                if (!dropTarget.getStyleClass().contains("drop-target-active")) {
                    dropTarget.getStyleClass().add("drop-target-active");
                }
            }
            event.consume();
        });
        dropTarget.setOnDragExited(event -> {
            dropTarget.getStyleClass().remove("drop-target-active");
            event.consume();
        });
        dropTarget.setOnDragDropped(event -> {
            dropTarget.getStyleClass().remove("drop-target-active");
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                for (File f : db.getFiles()) {
                    if (f != null && f.isFile()) {
                        appendSystemNotice("Kéo-thả gửi file: " + f.getName() + " (" + Math.max(1, f.length() / 1024) + " KB)");
                        networkClient.sendFileAsync(f);
                        success = true;
                    }
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    private static String formatBandwidth(long bytesPerSec) {
        if (bytesPerSec <= 0) {
            return "0 KB/s";
        }
        if (bytesPerSec < 1024 * 1024) {
            return Math.max(1, bytesPerSec / 1024) + " KB/s";
        }
        return String.format("%.2f MB/s", bytesPerSec / (1024.0 * 1024.0));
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
        networkClient.sendReleaseAllModifiersAsync();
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

    /**
     * Chụp ảnh màn hình đối tác hiện tại từ bộ đệm ghép {@link WritableImage} và lưu thành file PNG/JPEG.
     */
    private void takeSnapshot() {
        if (compositeCanvas == null && (lastRawJpegBytes == null || lastRawJpegBytes.length == 0)) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Chưa có khung hình");
            alert.setHeaderText(null);
            alert.setContentText("Chưa nhận được khung hình nào từ máy đối tác để chụp ảnh.");
            alert.showAndWait();
            return;
        }

        final BufferedImage capturedImage = (compositeCanvas != null)
                ? SwingFXUtils.fromFXImage(compositeCanvas, null)
                : null;
        final byte[] fallbackJpeg = this.lastRawJpegBytes;

        networkClient.sendReleaseAllModifiersAsync();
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

        Thread.ofVirtual().name("rdp-snapshot-saver").start(() -> {
            try {
                boolean saveAsJpg = targetFile.getName().toLowerCase().endsWith(".jpg")
                        || targetFile.getName().toLowerCase().endsWith(".jpeg");
                if (capturedImage != null) {
                    if (saveAsJpg) {
                        BufferedImage rgb = new BufferedImage(
                                capturedImage.getWidth(), capturedImage.getHeight(), BufferedImage.TYPE_INT_RGB);
                        Graphics2D g = rgb.createGraphics();
                        g.drawImage(capturedImage, 0, 0, null);
                        g.dispose();
                        ImageIO.write(rgb, "jpg", targetFile);
                    } else {
                        ImageIO.write(capturedImage, "png", targetFile);
                    }
                } else if (fallbackJpeg != null) {
                    if (saveAsJpg) {
                        Files.write(targetFile.toPath(), fallbackJpeg);
                    } else {
                        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(fallbackJpeg));
                        if (buffered != null) {
                            ImageIO.write(buffered, "png", targetFile);
                        } else {
                            Files.write(targetFile.toPath(), fallbackJpeg);
                        }
                    }
                }
                Platform.runLater(() -> appendSystemNotice("Đã lưu ảnh chụp màn hình tại: " + targetFile.getAbsolutePath()));
            } catch (IOException ex) {
                Platform.runLater(() -> appendSystemNotice("Lỗi khi lưu ảnh chụp màn hình: " + ex.getMessage()));
            }
        });
    }

    private void requestCurrentStreamConfig() {
        int idx = qualityComboBox.getSelectionModel().getSelectedIndex();
        StreamConfigPayload cfg = switch (idx) {
            case 1 -> StreamConfigPayload.balanced(true);
            case 2 -> StreamConfigPayload.highQuality(true);
            case 3 -> StreamConfigPayload.smoothLowBandwidth(true);
            default -> StreamConfigPayload.autoAdaptive(true);
        };
        networkClient.sendStreamConfigAsync(cfg);
    }

    private void syncFxClipboardNow() {
        try {
            Clipboard clip = Clipboard.getSystemClipboard();
            if (clip.hasString()) {
                networkClient.pushLocalClipboardTextIfChanged(clip.getString());
            }
        } catch (Throwable ignored) {
        }
    }

    public void applyHostPermission(SessionPermissionPayload permission) {
        if (permission.isWaitingForConsent()) {
            this.hostForcedViewOnly = true;
            resolutionBadgeLabel.setText("⏳ Chờ xác nhận (15s)...");
            inputControlToggle.setDisable(true);
            shortcutMenuBtn.setDisable(true);
            inputControlToggle.setText("⏳ Chờ xác nhận...");
            inputControlToggle.setStyle("-fx-background-color: #b45309; -fx-text-fill: white;");
            appendSystemNotice(permission.getStatusMessage());
            return;
        }

        if (permission.isViewOnly()) {
            this.hostForcedViewOnly = true;
            inputControlToggle.setDisable(true);
            shortcutMenuBtn.setDisable(true);
            inputControlToggle.setText("🔒 Chỉ XEM");
            inputControlToggle.setStyle("-fx-background-color: #b45309; -fx-text-fill: white;");
            appendSystemNotice("🔒 " + permission.getStatusMessage());
        } else {
            this.hostForcedViewOnly = false;
            inputControlToggle.setDisable(false);
            shortcutMenuBtn.setDisable(false);
            if (inputControlToggle.isSelected()) {
                inputControlToggle.setText("🎮 ĐK: BẬT");
                inputControlToggle.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white;");
            } else {
                inputControlToggle.setText("👁️ Chỉ xem");
                inputControlToggle.setStyle("-fx-background-color: #475569; -fx-text-fill: #cbd5e1;");
            }
            appendSystemNotice("🔓 " + permission.getStatusMessage());
        }
        refreshRemoteCursorOverlayOnFxThread();
    }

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
        return !hostForcedViewOnly && inputControlToggle.isSelected() && compositeCanvas != null;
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
            lastLocalMouseControlMs.set(System.currentTimeMillis());
            remoteCursorOverlay.setVisible(false);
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
            lastLocalMouseControlMs.set(System.currentTimeMillis());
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
            lastLocalMouseControlMs.set(System.currentTimeMillis());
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
        lastLocalMouseControlMs.set(now);
        if (remoteCursorOverlay.isVisible()) {
            remoteCursorOverlay.setVisible(false);
        }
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
                if ((event.isControlDown() || event.isShortcutDown()) && event.getCode() == KeyCode.V) {
                    syncFxClipboardNow();
                }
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
        telemetryTimer.stop();
        visualUpdateQueue.clear();
        compositeCanvas = null;
        lastRawJpegBytes = null;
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
