package com.rdp.server.model;

import com.rdp.server.core.ClientHandler;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Đại diện cho một phiên ghép cặp điều khiển từ xa (Active Relay Session)
 * giữa một máy điều khiển (Controller) và một máy bị điều khiển (Host).
 */
public class RelaySession {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy");

    private final String sessionId;
    private final ClientHandler controller;
    private final ClientHandler host;
    private final LocalDateTime startTime;
    private final AtomicLong totalRelayedBytes = new AtomicLong(0L);
    private volatile boolean active = true;

    public RelaySession(String sessionId, ClientHandler controller, ClientHandler host) {
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId không được null");
        this.controller = Objects.requireNonNull(controller, "controller không được null");
        this.host = Objects.requireNonNull(host, "host không được null");
        this.startTime = LocalDateTime.now();
    }

    public String getSessionId() {
        return sessionId;
    }

    public ClientHandler getController() {
        return controller;
    }

    public ClientHandler getHost() {
        return host;
    }

    public String getControllerId() {
        return controller.getClientId();
    }

    public String getHostId() {
        return host.getClientId();
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public String getFormattedStartTime() {
        return startTime.format(TIME_FORMATTER);
    }

    /**
     * Cộng dồn số byte đã được Server chuyển tiếp (Relay) trong phiên này.
     *
     * @param bytes số byte vừa chuyển tiếp
     * @return tổng số byte lũy kế của phiên
     */
    public long addRelayedBytes(long bytes) {
        return totalRelayedBytes.addAndGet(bytes);
    }

    public long getTotalRelayedBytes() {
        return totalRelayedBytes.get();
    }

    /**
     * Trả về đối tác ở đầu bên kia của phiên ghép cặp.
     *
     * @param participant một trong hai Client trong phiên
     * @return Client đối tác tương ứng, hoặc {@code null} nếu không thuộc phiên
     */
    public ClientHandler getPartnerOf(ClientHandler participant) {
        if (participant == controller) {
            return host;
        }
        if (participant == host) {
            return controller;
        }
        return null;
    }

    public boolean isActive() {
        return active;
    }

    public void markInactive() {
        this.active = false;
    }

    /**
     * Định dạng dung lượng dữ liệu đã Relay sang chuỗi trực quan (B / KB / MB / GB).
     */
    public static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return String.format("%.2f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return String.format("%.2f MB", mb);
        }
        double gb = mb / 1024.0;
        return String.format("%.2f GB", gb);
    }

    public String getFormattedTraffic() {
        return formatBytes(totalRelayedBytes.get());
    }
}

