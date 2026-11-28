package com.rdp.server.core;

import com.rdp.server.model.RelaySession;

/**
 * Giao diện lắng nghe các sự kiện theo thời gian thực từ lõi {@link RelayServer}.
 * Dùng để đồng bộ hóa trạng thái lên giao diện JavaFX Dashboard hoặc ghi log ra Console.
 */
public interface RelayServerListener {

    /**
     * Được gọi khi trạng thái hoạt động của Relay Server thay đổi (Khởi động / Dừng).
     */
    default void onServerStatusChanged(boolean running, int port) {
    }

    /**
     * Được gọi khi một Client mới hoàn tất đăng ký và được cấp ID 6 chữ số.
     */
    default void onClientRegistered(ClientHandler client) {
    }

    /**
     * Được gọi khi trạng thái của một Client thay đổi (Đang rảnh / Đang điều khiển / Đang bị điều khiển).
     */
    default void onClientStateChanged(ClientHandler client) {
    }

    /**
     * Được gọi khi một Client ngắt kết nối khỏi Relay Server.
     */
    default void onClientDisconnected(String clientId, String remoteAddress) {
    }

    /**
     * Được gọi khi một phiên ghép cặp điều khiển mới được thiết lập thành công.
     */
    default void onSessionCreated(RelaySession session) {
    }

    /**
     * Được gọi khi lưu lượng dữ liệu Relay của một phiên được cập nhật.
     */
    default void onSessionTrafficUpdated(RelaySession session) {
    }

    /**
     * Được gọi khi một phiên ghép cặp kết thúc.
     */
    default void onSessionEnded(RelaySession session, String reason) {
    }

    /**
     * Được gọi khi hệ thống phát sinh một bản ghi nhật ký (Log).
     */
    default void onLog(String message) {
    }
}

