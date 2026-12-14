package com.rdp.client;

import com.rdp.client.ui.MainStage;
import com.rdp.client.util.ServerPresetStore;
import javafx.application.Application;
import javafx.stage.Stage;

import java.util.List;

/**
 * Lớp ứng dụng JavaFX chính của module {@code rdp-client-agent}.
 * Khởi tạo {@link MainStage} tích hợp cả hai vai trò Host (Chia sẻ màn hình) và Controller (Điều khiển từ xa).
 * Hỗ trợ tùy chọn tham số khởi động {@code --server=<ip[:port]>} hoặc {@code <ip[:port]>}.
 */
public class ClientApp extends Application {

    private MainStage mainStage;

    public static void main(String[] args) {
        // Đảm bảo AWT Robot và Toolkit hoạt động ổn định song song với JavaFX
        System.setProperty("java.awt.headless", "false");
        if (System.getProperty("jdk.virtualThreadScheduler.parallelism") == null) {
            int minParallelism = Math.max(8, Runtime.getRuntime().availableProcessors() * 2);
            System.setProperty("jdk.virtualThreadScheduler.parallelism", String.valueOf(minParallelism));
        }
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.mainStage = new MainStage(primaryStage);
        ServerPresetStore.ServerEntry startupServer = parseStartupServerArg();
        if (startupServer != null) {
            this.mainStage.showAndAutoConnect(startupServer.host(), startupServer.port());
        } else {
            this.mainStage.showAndAutoConnect();
        }
    }

    private ServerPresetStore.ServerEntry parseStartupServerArg() {
        List<String> rawArgs = getParameters().getRaw();
        for (int i = 0; i < rawArgs.size(); i++) {
            String arg = rawArgs.get(i).trim();
            if (arg.startsWith("--server=")) {
                return ServerPresetStore.parseEndpoint(arg.substring("--server=".length()));
            } else if ("--server".equalsIgnoreCase(arg) && i + 1 < rawArgs.size()) {
                return ServerPresetStore.parseEndpoint(rawArgs.get(i + 1));
            } else if (!arg.startsWith("-")) {
                return ServerPresetStore.parseEndpoint(arg);
            }
        }
        return null;
    }

    @Override
    public void stop() {
        if (mainStage != null) {
            mainStage.shutdownAll();
        }
    }
}

