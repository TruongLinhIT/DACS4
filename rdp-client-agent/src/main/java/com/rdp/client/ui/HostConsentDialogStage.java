package com.rdp.client.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Hộp thoại Xác nhận Kết nối từ Chủ máy (Host Consent Dialog) với bộ đếm ngược 15 giây.
 * <p>
 * Hiển thị khi đối tác nhập đúng ID và Mật khẩu trong trường hợp chủ máy bật tùy chọn
 * <i>"Yêu cầu tôi xác nhận trước khi cho phép điều khiển"</i>.
 */
public class HostConsentDialogStage extends Stage {

    private static final int COUNTDOWN_SECONDS = 15;

    private final Timeline countdownTimeline;
    private final AtomicBoolean decisionMade = new AtomicBoolean(false);
    private final BiConsumer<Boolean, Boolean> decisionCallback;

    /**
     * @param controllerPartnerId ID 6 chữ số của đối tác đang xin quyền điều khiển
     * @param initialViewOnly     trạng thái mặc định của tùy chọn "Chỉ cho phép xem màn hình"
     * @param decisionCallback    callback nhận {@code (accepted, viewOnly)}
     */
    public HostConsentDialogStage(
            String controllerPartnerId,
            boolean initialViewOnly,
            BiConsumer<Boolean, Boolean> decisionCallback) {

        this.decisionCallback = decisionCallback;

        initStyle(StageStyle.UTILITY);
        setAlwaysOnTop(true);
        setResizable(false);
        setTitle("Xác nhận Yêu cầu Điều khiển từ xa");

        String formattedId = formatId(controllerPartnerId);

        Label badgeLabel = new Label("🛡️ BẢO MẬT PHIÊN ĐIỀU KHIỂN");
        badgeLabel.getStyleClass().add("card-badge-host");

        Label titleLabel = new Label("Đối tác ID [" + formattedId + "] đang yêu cầu điều khiển máy bạn. Cho phép?");
        titleLabel.getStyleClass().add("card-header-title");
        titleLabel.setWrapText(true);
        titleLabel.setStyle("-fx-font-size: 16px;");

        Label subLabel = new Label("Nếu bạn không phản hồi trong 15 giây, hệ thống sẽ tự động từ chối kết nối này để bảo vệ an toàn.");
        subLabel.getStyleClass().add("card-header-desc");
        subLabel.setWrapText(true);

        // Checkbox cấp quyền "Chỉ xem màn hình" ngay trong hộp thoại xác nhận
        CheckBox viewOnlyCheck = new CheckBox("Chỉ cho phép xem màn hình (Khóa chuột & bàn phím đối tác)");
        viewOnlyCheck.setSelected(initialViewOnly);
        viewOnlyCheck.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

        // Thanh tiến trình và nhãn đếm ngược 15 giây
        Label countdownLabel = new Label("Tự động từ chối sau: " + COUNTDOWN_SECONDS + " giây");
        countdownLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-font-size: 12.5px;");

        ProgressBar countdownBar = new ProgressBar(1.0);
        countdownBar.setMaxWidth(Double.MAX_VALUE);
        countdownBar.setPrefHeight(10);

        VBox timerBox = new VBox(5, countdownLabel, countdownBar);

        // 2 nút "Đồng ý" và "Từ chối"
        Button acceptBtn = new Button("✓ Đồng ý (" + COUNTDOWN_SECONDS + "s)");
        acceptBtn.getStyleClass().add("btn-send-chat");
        acceptBtn.setPrefWidth(165);
        acceptBtn.setOnAction(e -> submitDecision(true, viewOnlyCheck.isSelected()));

        Button rejectBtn = new Button("✕ Từ chối");
        rejectBtn.getStyleClass().add("btn-stop-sharing");
        rejectBtn.setPrefWidth(135);
        rejectBtn.setOnAction(e -> submitDecision(false, true));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox buttonRow = new HBox(12, spacer, rejectBtn, acceptBtn);
        buttonRow.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(14, badgeLabel, titleLabel, subLabel, viewOnlyCheck, timerBox, buttonRow);
        card.getStyleClass().add("main-card");
        card.setPadding(new Insets(22));
        card.setPrefWidth(470);

        Scene scene = new Scene(card);
        URL cssUrl = getClass().getResource("/com/rdp/client/ui/client.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        setScene(scene);

        AtomicInteger remainingSeconds = new AtomicInteger(COUNTDOWN_SECONDS);
        countdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int left = remainingSeconds.decrementAndGet();
            if (left <= 0) {
                submitDecision(false, true);
            } else {
                countdownLabel.setText("Tự động từ chối sau: " + left + " giây");
                acceptBtn.setText("✓ Đồng ý (" + left + "s)");
                countdownBar.setProgress((double) left / COUNTDOWN_SECONDS);
            }
        }));
        countdownTimeline.setCycleCount(COUNTDOWN_SECONDS);
        countdownTimeline.play();

        setOnCloseRequest(e -> submitDecision(false, true));
    }

    private void submitDecision(boolean accepted, boolean viewOnly) {
        if (decisionMade.compareAndSet(false, true)) {
            countdownTimeline.stop();
            if (isShowing()) {
                close();
            }
            if (decisionCallback != null) {
                decisionCallback.accept(accepted, viewOnly);
            }
        }
    }

    public void closeDialogQuietly() {
        decisionMade.set(true);
        countdownTimeline.stop();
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

