package com.rdp.client.ui;

import com.rdp.common.model.DiskDriveInfo;
import com.rdp.common.model.SystemInfoResponsePayload;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;

/**
 * Hộp thoại hiển thị Bảng Thông tin Hệ thống Đối tác (Remote System Information)
 * dành cho vai trò CONTROLLER (IT Helpdesk / Quản trị hệ thống từ xa).
 */
public class RemoteSystemInfoStage extends Stage {

    private final String partnerId;
    private final Runnable onRefreshRequest;
    private final VBox contentContainer;
    private SystemInfoResponsePayload currentInfo;

    public RemoteSystemInfoStage(String partnerId, Runnable onRefreshRequest) {
        this.partnerId = partnerId;
        this.onRefreshRequest = onRefreshRequest;

        setTitle("Thông tin Hệ thống Đối tác - ID: " + formatId(partnerId));
        setMinWidth(560);
        setMinHeight(520);

        contentContainer = new VBox(14);
        contentContainer.setPadding(new Insets(20));

        ScrollPane scrollPane = new ScrollPane(contentContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #f1f5f9; -fx-background: #f1f5f9;");

        Scene scene = new Scene(scrollPane, 580, 560);
        URL cssUrl = getClass().getResource("/com/rdp/client/ui/client.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        setScene(scene);
    }

    /**
     * Cập nhật và vẽ lại toàn bộ bảng thông tin hệ thống từ gói {@link SystemInfoResponsePayload}.
     */
    public void updateSystemInfo(SystemInfoResponsePayload info) {
        this.currentInfo = info;
        contentContainer.getChildren().clear();

        // 1. Header & Nút Làm mới / Copy báo cáo
        Label badge = new Label("REMOTE HELPDESK DIAGNOSTICS");
        badge.getStyleClass().add("card-badge-controller");

        Label title = new Label("Cấu hình Hệ thống Máy Đối tác [" + formatId(partnerId) + "]");
        title.getStyleClass().add("card-header-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button copyReportBtn = new Button("📋 Copy Báo cáo");
        copyReportBtn.getStyleClass().add("btn-secondary-action");
        copyReportBtn.setOnAction(e -> copyFullReportToClipboard());

        Button refreshBtn = new Button("🔄 Làm mới");
        refreshBtn.getStyleClass().add("btn-reconnect");
        refreshBtn.setOnAction(e -> {
            if (onRefreshRequest != null) {
                onRefreshRequest.run();
            }
        });

        HBox topActionRow = new HBox(8, badge, spacer, copyReportBtn, refreshBtn);
        topActionRow.setAlignment(Pos.CENTER_LEFT);

        // 2. Bảng Thông tin định danh & Hệ điều hành
        GridPane generalGrid = new GridPane();
        generalGrid.setHgap(18);
        generalGrid.setVgap(10);

        addInfoRow(generalGrid, 0, "🖥️ Tên máy tính (Hostname):", info.getHostname());
        addInfoRow(generalGrid, 1, "🌐 Địa chỉ IP nội bộ:", info.getLocalIp());
        addInfoRow(generalGrid, 2, "👤 Tài khoản người dùng:", info.getUserName());
        addInfoRow(generalGrid, 3, "🪟 Hệ điều hành:",
                info.getOsName() + " (Ver: " + info.getOsVersion() + " • Arch: " + info.getOsArch() + ")");
        addInfoRow(generalGrid, 4, "⚙️ Số nhân CPU (Logical Cores):", info.getCpuCores() + " Cores");
        addInfoRow(generalGrid, 5, "🖵 Độ phân giải màn hình:", info.getScreenResolution());

        VBox generalBox = new VBox(10,
                createSectionLabel("1. THÔNG TIN MÁY TÍNH & HỆ ĐIỀU HÀNH"),
                new Separator(),
                generalGrid
        );
        generalBox.getStyleClass().add("credential-box");

        // 3. Thông tin Bộ nhớ RAM vật lý
        long totalRam = info.getTotalRamBytes();
        long freeRam = info.getFreeRamBytes();
        long usedRam = Math.max(0L, totalRam - freeRam);
        double ramRatio = (totalRam > 0) ? Math.min(1.0, (double) usedRam / totalRam) : 0.0;
        int ramPercent = (int) Math.round(ramRatio * 100);

        Label ramTextLabel = new Label(String.format(
                "Đang dùng: %s / %s (%d%%) — Còn trống: %s",
                formatGb(usedRam), formatGb(totalRam), ramPercent, formatGb(freeRam)
        ));
        ramTextLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

        ProgressBar ramBar = new ProgressBar(ramRatio);
        ramBar.setMaxWidth(Double.MAX_VALUE);
        ramBar.setPrefHeight(14);

        VBox ramBox = new VBox(8,
                createSectionLabel("2. DUNG LƯỢNG BỘ NHỚ RAM VẬT LÝ"),
                new Separator(),
                ramTextLabel,
                ramBar
        );
        ramBox.getStyleClass().add("credential-box");

        // 4. Danh sách các Ổ đĩa (C:, D:, ...)
        VBox drivesListContainer = new VBox(10);
        if (info.getDrives().isEmpty()) {
            drivesListContainer.getChildren().add(new Label("Không đọc được danh sách ổ đĩa."));
        } else {
            for (DiskDriveInfo drive : info.getDrives()) {
                double usedRatio = drive.getUsedRatio();
                int usedPct = (int) Math.round(usedRatio * 100);

                Label driveTitle = new Label(String.format(
                        "💾 Ổ đĩa [%s] — Trống: %s / Tổng: %s (Đã dùng %d%%)",
                        drive.getDrivePath(),
                        formatGb(drive.getFreeBytes()),
                        formatGb(drive.getTotalBytes()),
                        usedPct
                ));
                driveTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #1e293b;");

                ProgressBar driveBar = new ProgressBar(usedRatio);
                driveBar.setMaxWidth(Double.MAX_VALUE);
                driveBar.setPrefHeight(12);

                VBox singleDriveBox = new VBox(4, driveTitle, driveBar);
                drivesListContainer.getChildren().add(singleDriveBox);
            }
        }

        VBox drivesSection = new VBox(10,
                createSectionLabel("3. DANH SÁCH Ổ ĐĨA & DUNG LƯỢNG LƯU TRỮ"),
                new Separator(),
                drivesListContainer
        );
        drivesSection.getStyleClass().add("credential-box");

        VBox mainCard = new VBox(14, topActionRow, title, generalBox, ramBox, drivesSection);
        mainCard.getStyleClass().add("main-card");

        contentContainer.getChildren().add(mainCard);
    }

    private void addInfoRow(GridPane grid, int row, String key, String value) {
        Label kLbl = new Label(key);
        kLbl.setStyle("-fx-text-fill: #475569; -fx-font-weight: bold;");

        Label vLbl = new Label(value);
        vLbl.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold; -fx-font-family: 'Consolas', 'Segoe UI', sans-serif;");
        vLbl.setWrapText(true);

        grid.add(kLbl, 0, row);
        grid.add(vLbl, 1, row);
    }

    private Label createSectionLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("field-caption");
        return lbl;
    }

    private void copyFullReportToClipboard() {
        if (currentInfo == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("=== THÔNG TIN HỆ THỐNG ĐỐI TÁC [").append(formatId(partnerId)).append("] ===\n");
        sb.append("Tên máy tính: ").append(currentInfo.getHostname()).append(" (").append(currentInfo.getLocalIp()).append(")\n");
        sb.append("Người dùng: ").append(currentInfo.getUserName()).append("\n");
        sb.append("Hệ điều hành: ").append(currentInfo.getOsName()).append(" ").append(currentInfo.getOsVersion())
                .append(" (").append(currentInfo.getOsArch()).append(")\n");
        sb.append("Số nhân CPU: ").append(currentInfo.getCpuCores()).append(" Cores\n");
        sb.append("Độ phân giải: ").append(currentInfo.getScreenResolution()).append("\n");
        sb.append("Bộ nhớ RAM: Trống ").append(formatGb(currentInfo.getFreeRamBytes()))
                .append(" / Tổng ").append(formatGb(currentInfo.getTotalRamBytes())).append("\n");
        for (DiskDriveInfo d : currentInfo.getDrives()) {
            sb.append("Ổ đĩa ").append(d.getDrivePath()).append(": Trống ")
                    .append(formatGb(d.getFreeBytes())).append(" / Tổng ")
                    .append(formatGb(d.getTotalBytes())).append("\n");
        }

        ClipboardContent content = new ClipboardContent();
        content.putString(sb.toString());
        Clipboard.getSystemClipboard().setContent(content);
    }

    private static String formatGb(long bytes) {
        double gb = bytes / (1024.0 * 1024.0 * 1024.0);
        if (gb >= 1.0) {
            return String.format("%.2f GB", gb);
        }
        double mb = bytes / (1024.0 * 1024.0);
        return String.format("%.0f MB", mb);
    }

    private static String formatId(String id) {
        if (id != null && id.length() == 6) {
            return id.substring(0, 3) + " " + id.substring(3);
        }
        return id != null ? id : "";
    }
}

