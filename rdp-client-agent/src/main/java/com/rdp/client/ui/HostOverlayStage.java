package com.rdp.client.ui;

import com.rdp.client.network.RelayNetworkClient;
import com.rdp.common.model.ChatMessagePayload;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.io.File;
import java.net.URL;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Giao diện 2: Hộp thoại Trạng thái đang bị điều khiển ({@code HostOverlayStage} dành cho vai trò HOST).
 * <p>
 * Tự động xuất hiện ở góc dưới bên phải màn hình (ngay trên thanh Taskbar) với chế độ {@code AlwaysOnTop},
 * hiển thị chấm tròn đỏ nhấp nháy, ID của đối tác đang điều khiển, nút <b>"Dừng chia sẻ ngay"</b>,
 * đồng thời tích hợp ngăn <b>Chat trực tiếp</b>, <b>Truyền File</b> và <b>Đồng bộ Clipboard</b>.
 */
public class HostOverlayStage extends Stage {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int MAX_CHAT_HISTORY_CHARS = 40_000;
    private static final double OVERLAY_WIDTH = 415.0;
    private static final double COLLAPSED_HEIGHT = 104.0;
    private static final double EXPANDED_HEIGHT = 340.0;
    private static final double SCREEN_MARGIN = 18.0;

    private final String controllerPartnerId;
    private final RelayNetworkClient networkClient;
    private final FadeTransition blinkAnimation;

    private final VBox root;
    private final VBox expandableChatBox;
    private final Button toggleChatBtn;
    private final Button viewOnlyToggleBtn;
    private final TextArea chatHistoryArea;
    private final TextField chatInputField;

    private final VBox fileProgressBox;
    private final Label fileProgressLabel;
    private final ProgressBar fileProgressBar;

    private boolean chatExpanded = false;
    private double dragOffsetX;
    private double dragOffsetY;

    public HostOverlayStage(
            String controllerPartnerId,
            RelayNetworkClient networkClient,
            Runnable onStopSharingAction) {

        this.controllerPartnerId = controllerPartnerId;
        this.networkClient = networkClient;

        initStyle(StageStyle.TRANSPARENT);
        setAlwaysOnTop(true);
        setResizable(false);
        setTitle("Đang chia sẻ màn hình - ID đối tác: " + formatId(controllerPartnerId));

        // 1. Chấm tròn đỏ nhấp nháy báo hiệu đang chia sẻ màn hình
        Circle redDot = new Circle(7.0, Color.web("#ef4444"));
        redDot.setStroke(Color.web("#fca5a5"));
        redDot.setStrokeWidth(1.5);

        blinkAnimation = new FadeTransition(Duration.millis(600), redDot);
        blinkAnimation.setFromValue(1.0);
        blinkAnimation.setToValue(0.2);
        blinkAnimation.setCycleCount(Animation.INDEFINITE);
        blinkAnimation.setAutoReverse(true);
        blinkAnimation.play();

        // 2. Dòng chữ thông báo rõ ràng ID đối tác đang điều khiển
        Label statusLabel = new Label("Đang được điều khiển bởi ID: " + formatId(controllerPartnerId));
        statusLabel.getStyleClass().add("overlay-title-text");

        Label dragHintLabel = new Label("Giữ chuột để di chuyển hộp thoại • Hỗ trợ Chat & Gửi File");
        dragHintLabel.getStyleClass().add("overlay-sub-text");

        VBox textGroup = new VBox(2, statusLabel, dragHintLabel);
        textGroup.setAlignment(Pos.CENTER_LEFT);

        HBox topInfoRow = new HBox(10, redDot, textGroup);
        topInfoRow.setAlignment(Pos.CENTER_LEFT);

        // 3. Hàng nút công cụ (Chat, Gửi File, Quyền Chỉ xem, Dừng chia sẻ ngay)
        toggleChatBtn = new Button("💬 Chat");
        toggleChatBtn.getStyleClass().add("btn-toolbar-action");
        toggleChatBtn.setOnAction(e -> setChatExpanded(!chatExpanded));

        Button sendFileBtn = new Button("📁 File");
        sendFileBtn.getStyleClass().add("btn-toolbar-action");
        sendFileBtn.setTooltip(new Tooltip("Chọn hoặc kéo-thả File vào hộp thoại để gửi"));
        sendFileBtn.setOnAction(e -> chooseAndSendFile());

        Button openReceivedDirBtn = new Button("📂");
        openReceivedDirBtn.getStyleClass().add("btn-toolbar-action");
        openReceivedDirBtn.setTooltip(new Tooltip("Mở thư mục File đã nhận (Downloads/RDP_Received_Files)"));
        openReceivedDirBtn.setOnAction(e -> RelayNetworkClient.openReceivedFilesDirectory());

        viewOnlyToggleBtn = new Button();
        viewOnlyToggleBtn.getStyleClass().add("btn-toolbar-action");
        updateViewOnlyButtonAppearance(networkClient.isHostViewOnlyMode());
        viewOnlyToggleBtn.setOnAction(e -> {
            boolean nextMode = !networkClient.isHostViewOnlyMode();
            networkClient.setHostViewOnlyMode(nextMode);
            updateViewOnlyButtonAppearance(nextMode);
            appendSystemNotice(nextMode
                    ? "Đã chuyển sang chế độ CHỈ XEM (Khóa chuột & phím đối tác)."
                    : "Đã cấp lại quyền ĐIỀU KHIỂN chuột & phím cho đối tác.");
        });

        Button stopSharingBtn = new Button("Dừng chia sẻ ngay");
        stopSharingBtn.getStyleClass().add("btn-stop-sharing");
        stopSharingBtn.setOnAction(e -> {
            closeOverlay();
            if (onStopSharingAction != null) {
                onStopSharingAction.run();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actionRow = new HBox(5, toggleChatBtn, sendFileBtn, openReceivedDirBtn, viewOnlyToggleBtn, spacer, stopSharingBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        // 4. Thanh tiến trình truyền File (ẩn khi không truyền file)
        fileProgressLabel = new Label("Đang truyền file...");
        fileProgressLabel.getStyleClass().add("transfer-status-label");

        fileProgressBar = new ProgressBar(0.0);
        fileProgressBar.setMaxWidth(Double.MAX_VALUE);
        fileProgressBar.setPrefHeight(10);

        fileProgressBox = new VBox(4, fileProgressLabel, fileProgressBar);
        fileProgressBox.getStyleClass().add("transfer-status-box");
        fileProgressBox.setVisible(false);
        fileProgressBox.setManaged(false);

        // 5. Khung Chat mở rộng trực tiếp ngay trong HostOverlayStage
        chatHistoryArea = new TextArea();
        chatHistoryArea.setEditable(false);
        chatHistoryArea.setWrapText(true);
        chatHistoryArea.setPrefHeight(145);
        chatHistoryArea.getStyleClass().add("chat-history-area");
        chatHistoryArea.appendText("[Hệ thống] Phiên điều khiển với ID " + formatId(controllerPartnerId) + " đã bắt đầu.\n");

        chatInputField = new TextField();
        chatInputField.setPromptText("Nhập tin nhắn gửi cho đối tác...");
        chatInputField.getStyleClass().add("chat-input-field");
        chatInputField.setOnAction(e -> sendChatMessage());
        HBox.setHgrow(chatInputField, Priority.ALWAYS);

        Button sendChatBtn = new Button("Gửi");
        sendChatBtn.getStyleClass().add("btn-send-chat");
        sendChatBtn.setOnAction(e -> sendChatMessage());

        HBox chatInputRow = new HBox(6, chatInputField, sendChatBtn);
        chatInputRow.setAlignment(Pos.CENTER_LEFT);

        expandableChatBox = new VBox(8, chatHistoryArea, chatInputRow);
        expandableChatBox.setVisible(false);
        expandableChatBox.setManaged(false);

        root = new VBox(10, topInfoRow, actionRow, fileProgressBox, expandableChatBox);
        root.getStyleClass().add("host-overlay-root");
        root.setPrefWidth(OVERLAY_WIDTH);
        root.setCursor(Cursor.MOVE);

        // 6. Cho phép kéo thả (Drag) hộp thoại nếu vướng màn hình
        root.setOnMousePressed(event -> {
            dragOffsetX = event.getScreenX() - getX();
            dragOffsetY = event.getScreenY() - getY();
        });
        root.setOnMouseDragged(event -> {
            setX(event.getScreenX() - dragOffsetX);
            setY(event.getScreenY() - dragOffsetY);
        });

        // Hỗ trợ kéo-thả File trực tiếp vào hộp thoại nổi để gửi cho Controller
        root.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });
        root.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                for (File f : db.getFiles()) {
                    if (f != null && f.isFile()) {
                        appendSystemNotice("Kéo-thả gửi file: " + f.getName());
                        networkClient.sendFileAsync(f);
                        success = true;
                    }
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        URL cssUrl = getClass().getResource("/com/rdp/client/ui/client.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        setScene(scene);

        positionAtBottomRightAboveTaskbar(COLLAPSED_HEIGHT);
    }

    private void setChatExpanded(boolean expanded) {
        this.chatExpanded = expanded;
        expandableChatBox.setVisible(expanded);
        expandableChatBox.setManaged(expanded);
        toggleChatBtn.setText(expanded ? "🔽 Thu gọn" : "💬 Chat");
        sizeToScene();

        // Giữ hộp thoại không bị tràn xuống dưới thanh Taskbar khi mở rộng
        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double expectedHeight = expanded ? EXPANDED_HEIGHT : COLLAPSED_HEIGHT;
        if (getY() + expectedHeight > visualBounds.getMaxY() - SCREEN_MARGIN) {
            setY(Math.max(visualBounds.getMinY(), visualBounds.getMaxY() - expectedHeight - SCREEN_MARGIN));
        }
    }

    private void appendChatLine(String line) {
        if (chatHistoryArea.getLength() > MAX_CHAT_HISTORY_CHARS) {
            chatHistoryArea.deleteText(0, chatHistoryArea.getLength() / 2);
        }
        chatHistoryArea.appendText(line);
    }

    private void sendChatMessage() {
        String text = chatInputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        chatInputField.clear();
        String timeStr = LocalTime.now().format(TIME_FMT);
        appendChatLine("[" + timeStr + "] Bạn: " + text + "\n");
        networkClient.sendChatMessageAsync(text);
    }

    public void appendIncomingChatMessage(ChatMessagePayload msg) {
        if (!chatExpanded) {
            setChatExpanded(true);
        }
        String timeStr = Instant.ofEpochMilli(msg.getTimestamp())
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
                .format(TIME_FMT);
        appendChatLine("[" + timeStr + "] Đối tác (" + formatId(msg.getSenderId()) + "): " + msg.getMessage() + "\n");
    }

    public void appendSystemNotice(String notice) {
        if (!chatExpanded) {
            setChatExpanded(true);
        }
        String timeStr = LocalTime.now().format(TIME_FMT);
        appendChatLine("[" + timeStr + "] ★ " + notice + "\n");
    }

    public void updateFileProgress(String fileName, long transferred, long total, boolean incoming) {
        boolean wasVisible = fileProgressBox.isVisible();
        if (!wasVisible) {
            fileProgressBox.setVisible(true);
            fileProgressBox.setManaged(true);
        }
        double ratio = (total > 0) ? ((double) transferred / total) : 1.0;
        int percent = (int) Math.min(100, Math.round(ratio * 100));
        String prefix = incoming ? "⬇ Đang nhận: " : "⬆ Đang gửi: ";
        fileProgressLabel.setText(prefix + fileName + " (" + percent + "%)");
        fileProgressBar.setProgress(ratio);
        if (!wasVisible) {
            sizeToScene();
            clampWindowAboveTaskbar();
        }
    }

    private void clampWindowAboveTaskbar() {
        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double currentHeight = getHeight() > 0 ? getHeight() : (chatExpanded ? EXPANDED_HEIGHT : COLLAPSED_HEIGHT);
        if (getY() + currentHeight > visualBounds.getMaxY() - SCREEN_MARGIN) {
            setY(Math.max(visualBounds.getMinY(), visualBounds.getMaxY() - currentHeight - SCREEN_MARGIN));
        }
    }

    public void completeFileTransfer(String fileName, Path savedPath, boolean incoming) {
        fileProgressBox.setVisible(false);
        fileProgressBox.setManaged(false);
        sizeToScene();
        if (incoming) {
            appendSystemNotice("Đã nhận file '" + fileName + "' lưu tại: " + savedPath.toAbsolutePath());
        } else {
            appendSystemNotice("Đã gửi thành công file '" + fileName + "' cho đối tác.");
        }
    }

    private void chooseAndSendFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn File để gửi cho Đối tác (" + formatId(controllerPartnerId) + ")");
        File selected = chooser.showOpenDialog(this);
        if (selected != null && selected.isFile()) {
            appendSystemNotice("Bắt đầu gửi file: " + selected.getName());
            networkClient.sendFileAsync(selected);
        }
    }

    private void positionAtBottomRightAboveTaskbar(double heightEstimate) {
        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double targetX = visualBounds.getMaxX() - OVERLAY_WIDTH - SCREEN_MARGIN;
        double targetY = visualBounds.getMaxY() - heightEstimate - SCREEN_MARGIN;
        setX(Math.max(visualBounds.getMinX(), targetX));
        setY(Math.max(visualBounds.getMinY(), targetY));
    }

    public void syncViewOnlyStateFromMainStage(boolean viewOnly) {
        updateViewOnlyButtonAppearance(viewOnly);
    }

    private void updateViewOnlyButtonAppearance(boolean viewOnly) {
        if (viewOnly) {
            viewOnlyToggleBtn.setText("🔒 Chỉ xem");
            viewOnlyToggleBtn.setStyle("-fx-background-color: #b45309; -fx-text-fill: white;");
        } else {
            viewOnlyToggleBtn.setText("🔓 Cho ĐK");
            viewOnlyToggleBtn.setStyle("");
        }
    }

    public void closeOverlay() {
        blinkAnimation.stop();
        if (isShowing()) {
            close();
        }
    }

    private static String formatId(String id) {
        if (id != null && id.length() == 6) {
            return id.substring(0, 3) + " " + id.substring(3);
        }
        return id != null ? id : "";
    }
}
