package com.rdp.common.protocol;

/**
 * Các hằng số cấu hình mặc định của giao thức Remote Desktop qua Central Relay Server.
 */
public final class ProtocolConstants {

    /**
     * Cổng TCP mặc định của Central Relay Server.
     */
    public static final int DEFAULT_SERVER_PORT = 9000;

    /**
     * Địa chỉ Host mặc định của Central Relay Server (Cloud VPS).
     */
    public static final String DEFAULT_SERVER_HOST = "180.93.196.133";

    /**
     * Độ dài chuẩn của ID đối tác (6 chữ số, tương tự UltraViewer/TeamViewer thu nhỏ).
     */
    public static final int CLIENT_ID_LENGTH = 6;

    /**
     * Độ dài mặc định của mật khẩu phiên điều khiển.
     */
    public static final int DEFAULT_PASSWORD_LENGTH = 4;

    private ProtocolConstants() {
        // Ngăn khởi tạo,mvn clean install -DskipTests
    }
}

