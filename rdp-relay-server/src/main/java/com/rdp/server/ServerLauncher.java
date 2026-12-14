package com.rdp.server;

import com.rdp.common.protocol.ProtocolConstants;
import com.rdp.server.core.ClientHandler;
import com.rdp.server.core.RelayServer;
import com.rdp.server.core.RelayServerListener;
import com.rdp.server.model.RelaySession;
import com.rdp.server.ui.ServerDashboardApp;
import javafx.application.Application;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Điểm khởi chạy trung tâm của module {@code rdp-relay-server}.
 * <p>
 * Hỗ trợ 2 chế độ vận hành:
 * <ul>
 *   <li><b>Mặc định (GUI Mode)</b>: Khởi chạy giao diện giám sát trực quan JavaFX ({@link ServerDashboardApp}).</li>
 *   <li><b>Chế độ Console thuần ({@code --nogui})</b>: Chạy không giao diện đồ họa, phục vụ khi triển khai
 *       lên máy chủ Cloud VPS Linux qua SSH. Hỗ trợ thêm tham số {@code --port=<so_cong>}.</li>
 * </ul>
 */
public class ServerLauncher {

    public static void main(String[] args) {
        // Đảm bảo máy chủ Cloud VPS 1 vCPU trên Java 21 luôn có tối thiểu 8 carrier threads, chống ghim luồng I/O
        if (System.getProperty("jdk.virtualThreadScheduler.parallelism") == null) {
            int minParallelism = Math.max(8, Runtime.getRuntime().availableProcessors() * 2);
            System.setProperty("jdk.virtualThreadScheduler.parallelism", String.valueOf(minParallelism));
        }

        boolean noGui = false;
        int port = ProtocolConstants.DEFAULT_SERVER_PORT;

        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i].trim();
                if ("--nogui".equalsIgnoreCase(arg) || "-nogui".equalsIgnoreCase(arg)) {
                    noGui = true;
                } else if (arg.startsWith("--port=")) {
                    port = parsePortOrDefault(arg.substring("--port=".length()), port);
                } else if (("-p".equalsIgnoreCase(arg) || "--port".equalsIgnoreCase(arg)) && i + 1 < args.length) {
                    port = parsePortOrDefault(args[++i], port);
                }
            }
        }

        if (noGui) {
            runHeadlessConsoleMode(port);
        } else {
            Application.launch(ServerDashboardApp.class, args);
        }
    }

    /**
     * Khởi chạy Relay Server ở chế độ Console thuần (--nogui) dành cho Cloud VPS Linux.
     */
    private static void runHeadlessConsoleMode(int port) {
        System.out.println("======================================================================");
        System.out.println("   RDP CENTRAL RELAY SERVER - CONSOLE HEADLESS MODE (--nogui)");
        System.out.println("   Runtime: Java " + System.getProperty("java.version") + " (Virtual Threads)");
        System.out.println("======================================================================");

        RelayServer server = new RelayServer();
        server.addListener(new RelayServerListener() {
            @Override
            public void onLog(String message) {
                System.out.println(message);
            }
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (server.isRunning()) {
                server.stop();
            }
        }, "relay-server-shutdown-hook"));

        try {
            server.start(port);
            System.out.println("Gõ 'help' để xem danh sách lệnh quản trị trực tiếp trên Console, hoặc 'stop' để dừng Server.");
        } catch (IOException e) {
            System.err.println("[FATAL] Không thể khởi động Relay Server trên cổng " + port + ": " + e.getMessage());
            System.exit(1);
            return;
        }

        // Vòng lặp đọc lệnh quản trị trên Console (nếu có stdin)
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while (server.isRunning() && (line = reader.readLine()) != null) {
                String cmd = line.trim();
                if (cmd.isEmpty()) {
                    continue;
                }
                if ("stop".equalsIgnoreCase(cmd) || "exit".equalsIgnoreCase(cmd) || "quit".equalsIgnoreCase(cmd)) {
                    server.stop();
                    break;
                } else if ("status".equalsIgnoreCase(cmd)) {
                    System.out.printf("[STATUS] Port: %d | Clients Online: %d | Active Sessions: %d%n",
                            server.getPort(), server.getOnlineClientCount(), server.getActiveSessionCount());
                } else if ("clients".equalsIgnoreCase(cmd)) {
                    System.out.println("--- DANH SÁCH CLIENT ONLINE (" + server.getOnlineClientCount() + ") ---");
                    for (ClientHandler c : server.getOnlineClients()) {
                        System.out.printf("  ID: %s | IP: %-21s | Trạng thái: %-20s | Kết nối lúc: %s%n",
                                c.getClientId(), c.getRemoteAddress(), c.getState().getDisplayText(), c.getFormattedConnectedTime());
                    }
                } else if ("sessions".equalsIgnoreCase(cmd)) {
                    System.out.println("--- DANH SÁCH PHIÊN ĐANG HOẠT ĐỘNG (" + server.getActiveSessionCount() + ") ---");
                    for (RelaySession s : server.getActiveSessions()) {
                        System.out.printf("  Session: %s | Controller: %s -> Host: %s | Bắt đầu: %s | Đã Relay: %s%n",
                                s.getSessionId(), s.getControllerId(), s.getHostId(), s.getFormattedStartTime(), s.getFormattedTraffic());
                    }
                } else if (cmd.toLowerCase().startsWith("kick ")) {
                    String sessionId = cmd.substring(5).trim().toUpperCase();
                    boolean ok = server.terminateSessionByAdmin(sessionId, "Admin ngắt phiên từ Console");
                    System.out.println(ok
                            ? ("Đã ngắt phiên " + sessionId + " thành công.")
                            : ("Không tìm thấy phiên hoạt động với mã: " + sessionId));
                } else if ("help".equalsIgnoreCase(cmd)) {
                    System.out.println("Các lệnh hỗ trợ: status | clients | sessions | kick <SES-ID> | stop");
                } else {
                    System.out.println("Lệnh không hợp lệ. Gõ 'help' để xem hướng dẫn.");
                }
            }
        } catch (IOException ignored) {
            // Trường hợp chạy nền (nohup / systemd) không có stdin mở, giữ tiến trình sống theo Server
        }
    }

    private static int parsePortOrDefault(String raw, int defaultPort) {
        try {
            int p = Integer.parseInt(raw.trim());
            if (p >= 1 && p <= 65535) {
                return p;
            }
        } catch (NumberFormatException ignored) {
        }
        return defaultPort;
    }
}

