package com.rdp.client;

/**
 * Điểm khởi chạy của ứng dụng {@code rdp-client-agent} (không kế thừa {@code javafx.application.Application}).
 * <p>
 * Thiết lập {@code java.awt.headless = false} ngay đầu hàm {@code main} để {@link java.awt.Robot}
 * hoạt động ổn định cùng JavaFX, sau đó ủy quyền cho {@link ClientApp#main(String[])}.
 */
public class ClientLauncher {

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "false");
        if (System.getProperty("jdk.virtualThreadScheduler.parallelism") == null) {
            int minParallelism = Math.max(8, Runtime.getRuntime().availableProcessors() * 2);
            System.setProperty("jdk.virtualThreadScheduler.parallelism", String.valueOf(minParallelism));
        }
        ClientApp.main(args);
    }
}

