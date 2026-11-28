package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#CONNECT_RES} (0x04).
 * <p>
 * Relay Server gửi gói tin này cho cả Host (máy bị điều khiển) và Controller (máy điều khiển)
 * khi thiết lập phiên thành công (hoặc gửi cho Controller khi kết nối thất bại),
 * kèm theo thông tin {@code partnerId} (ID của đối phương) để hiển thị lên giao diện.
 */
public class ConnectResponsePayload {

    private final boolean success;
    private final String partnerId;
    private final boolean hostRole;
    private final String message;

    /**
     * @param success   trạng thái ghép nối thành công hay thất bại
     * @param partnerId ID (6 chữ số) của đối tác ở đầu bên kia phiên điều khiển
     * @param hostRole  {@code true} nếu người nhận gói tin này đóng vai trò là Host (bị điều khiển),
     *                  {@code false} nếu người nhận đóng vai trò là Controller (điều khiển)
     * @param message   thông báo chi tiết để hiển thị lên giao diện
     */
    public ConnectResponsePayload(boolean success, String partnerId, boolean hostRole, String message) {
        this.success = success;
        this.partnerId = (partnerId != null) ? partnerId : "";
        this.hostRole = hostRole;
        this.message = (message != null) ? message : "";
    }

    public static ConnectResponsePayload forControllerSuccess(String hostId) {
        return new ConnectResponsePayload(
                true,
                hostId,
                false,
                "Đã kết nối thành công tới đối tác ID: " + hostId
        );
    }

    public static ConnectResponsePayload forHostNotification(String controllerId) {
        return new ConnectResponsePayload(
                true,
                controllerId,
                true,
                "Đối tác ID " + controllerId + " đã bắt đầu phiên điều khiển máy của bạn"
        );
    }

    public static ConnectResponsePayload failure(String targetId, String reason) {
        return new ConnectResponsePayload(false, targetId, false, reason);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getPartnerId() {
        return partnerId;
    }

    public boolean isHostRole() {
        return hostRole;
    }

    public String getMessage() {
        return message;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeBoolean(success);
            dos.writeUTF(partnerId);
            dos.writeBoolean(hostRole);
            dos.writeUTF(message);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.CONNECT_RES, toBytes());
    }

    public static ConnectResponsePayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            boolean success = dis.readBoolean();
            String partnerId = dis.readUTF();
            boolean hostRole = dis.readBoolean();
            String message = dis.readUTF();
            return new ConnectResponsePayload(success, partnerId, hostRole, message);
        }
    }

    public static ConnectResponsePayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.CONNECT_RES) {
            throw new IllegalArgumentException("Loại gói tin không khớp CONNECT_RES: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "ConnectResponsePayload{" +
                "success=" + success +
                ", partnerId='" + partnerId + '\'' +
                ", hostRole=" + hostRole +
                ", message='" + message + '\'' +
                '}';
    }
}

