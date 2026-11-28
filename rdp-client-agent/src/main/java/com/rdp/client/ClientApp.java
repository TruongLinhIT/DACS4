package com.rdp.client;

import com.rdp.client.ui.MainStage;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Lớp ứng dụng JavaFX chính của module {@code rdp-client-agent}.
 * Khởi tạo {@link MainStage} tích hợp cả hai vai trò Host (Chia sẻ màn hình) và Controller (Điều khiển từ xa).
 */
public class ClientApp extends Application {

    private MainStage mainStage;

    public static void main(String[] args) {
        // Đảm bảo AWT Robot và Toolkit hoạt động ổn định song song với JavaFX
        System.setProperty("java.awt.headless", "false");
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.mainStage = new MainStage(primaryStage);
        this.mainStage.showAndAutoConnect();
    }

    @Override
    public void stop() {
        if (mainStage != null) {
            mainStage.shutdownAll();
        }
    }
}

