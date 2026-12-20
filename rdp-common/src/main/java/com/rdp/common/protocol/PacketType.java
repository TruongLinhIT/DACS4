package com.rdp.common.protocol;

/**
 * Định nghĩa các loại gói tin (Packet Type) trong giao thức Remote Desktop.
 * Mỗi gói tin bắt đầu bằng 1 byte định danh loại gói tin này.
 */
public enum PacketType {

    /**
     * Client gửi yêu cầu đăng ký lên Relay Server để nhận ID (6 chữ số) và Password.
     */
    REGISTER_REQ((byte) 0x01),

    /**
     * Relay Server phản hồi kết quả đăng ký gồm ID (6 chữ số) và Password được cấp.
     */
    REGISTER_RES((byte) 0x02),

    /**
     * Controller gửi yêu cầu kết nối tới ID đối tác kèm theo Password xác thực.
     */
    CONNECT_REQ((byte) 0x03),

    /**
     * Relay Server phản hồi trạng thái ghép nối cho cả Host và Controller,
     * kèm thông tin ID của đối phương để hiển thị lên giao diện.
     */
    CONNECT_RES((byte) 0x04),

    /**
     * Gói tin chứa mảng byte ảnh JPEG chụp màn hình từ Host gửi sang Controller.
     */
    SCREEN_FRAME((byte) 0x05),

    /**
     * Gói tin sự kiện chuột (MOVE, PRESS, RELEASE, WHEEL) kèm tọa độ chuẩn hóa (0.0 -> 1.0).
     */
    MOUSE_EVENT((byte) 0x06),

    /**
     * Gói tin sự kiện bàn phím (PRESS, RELEASE) kèm keyCode tương thích java.awt.event.KeyEvent.
     */
    KEY_EVENT((byte) 0x07),

    /**
     * Gói tin thông báo ngắt phiên điều khiển từ một trong hai phía hoặc từ Relay Server.
     */
    DISCONNECT((byte) 0x08),

    /**
     * Gói tin nhắn Chat trực tiếp trong phiên giữa Controller và Host.
     */
    CHAT_MESSAGE((byte) 0x09),

    /**
     * Gói tin đồng bộ nội dung văn bản Clipboard giữa hai máy trong phiên.
     */
    CLIPBOARD_SYNC((byte) 0x0A),

    /**
     * Gói tin truyền file theo từng phân mảnh (Chunked File Transfer: START, CHUNK, COMPLETE).
     */
    FILE_TRANSFER((byte) 0x0B),

    /**
     * Gói tin đồng bộ quyền điều khiển trong phiên từ Host sang Controller
     * (Trạng thái chờ xác nhận, Chấp nhận kết nối, hoặc bật/tắt chế độ Chỉ xem - View Only).
     */
    SESSION_PERMISSION((byte) 0x0C),

    /**
     * Controller gửi yêu cầu truy vấn thông tin cấu hình phần cứng & hệ điều hành của máy Host.
     */
    SYSTEM_INFO_REQ((byte) 0x0D),

    /**
     * Host phản hồi bảng thông tin chi tiết hệ thống (Hostname, OS, CPU, RAM, danh sách ổ đĩa).
     */
    SYSTEM_INFO_RES((byte) 0x0E),

    /**
     * Controller gửi gói đo độ trễ mạng (RTT Ping) chứa timestamp nano-giây sang máy Host qua Relay Server.
     */
    PING((byte) 0x0F),

    /**
     * Host phản hồi nguyên vẹn timestamp của gói {@code PING} về cho Controller để tính độ trễ mạng (ms).
     */
    PONG((byte) 0x10),

    /**
     * Controller gửi cấu hình chất lượng luồng màn hình (JPEG quality, tỷ lệ scale, FPS, vẽ con trỏ) sang Host.
     */
    STREAM_CONFIG((byte) 0x11),

    /**
     * Gói tin chỉ truyền vùng chữ nhật thay đổi trên màn hình (Dirty-Rectangle JPEG Patch) từ Host sang Controller.
     */
    SCREEN_REGION((byte) 0x12),

    /**
     * Controller gửi xác nhận đã nhận/xử lý khung hình (Sliding-Window Flow Control & đo băng thông ABR) về Host.
     */
    FRAME_ACK((byte) 0x13),

    /**
     * Host gửi tọa độ con trỏ chuột chuẩn hóa siêu nhẹ (8 bytes) tách rời khỏi luồng ảnh màn hình.
     */
    CURSOR_POS((byte) 0x14);

    private final byte code;

    PacketType(byte code) {
        this.code = code;
    }

    public byte getCode() {
        return code;
    }

    /**
     * Ánh xạ từ giá trị byte sang enum {@link PacketType}.
     *
     * @param code byte định danh gói tin đọc từ TCP stream
     * @return {@link PacketType} tương ứng
     * @throws IllegalArgumentException nếu mã byte không hợp lệ
     */
    public static PacketType fromByte(byte code) {
        for (PacketType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException(
                String.format("Mã PacketType không hợp lệ: 0x%02X", code));
    }
}

