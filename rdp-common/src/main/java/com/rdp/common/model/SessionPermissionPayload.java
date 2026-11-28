package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#SESSION_PERMISSION} (0x0C).
 * <p>
 * Dùng để máy Host thông báo cho máy Controller biết:
 * <ul>
 *   <li>Máy Host đang chờ chủ máy bấm "Đồng ý" trên hộp thoại xác nhận 15 giây ({@code waitingForConsent = true}).</li>
 *   <li>Hoặc chủ máy đã chấp nhận phiên và thiết lập quyền điều khiển ({@code viewOnly = true/false}).</li>
 * </ul>
 */
public class SessionPermissionPayload {

    private final boolean waitingForConsent;
    private final boolean viewOnly;
    private final String statusMessage;

    public SessionPermissionPayload(boolean waitingForConsent, boolean viewOnly, String statusMessage) {
        this.waitingForConsent = waitingForConsent;
        this.viewOnly = viewOnly;
        this.statusMessage = (statusMessage != null) ? statusMessage : "";
    }

    public static SessionPermissionPayload waitingConsent() {
        return new SessionPermissionPayload(
                true,
                true,
                "Đang chờ chủ máy đối tác xác nhận cho phép kết nối (15 giây)..."
        );
    }

    public static SessionPermissionPayload granted(boolean viewOnly) {
        String msg = viewOnly
                ? "Chủ máy chỉ cấp quyền XEM màn hình (Khóa điều khiển chuột & bàn phím)"
                : "Chủ máy đã cấp toàn quyền điều khiển chuột & bàn phím";
        return new SessionPermissionPayload(false, viewOnly, msg);
    }

    public boolean isWaitingForConsent() {
        return waitingForConsent;
    }

    public boolean isViewOnly() {
        return viewOnly;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeBoolean(waitingForConsent);
            dos.writeBoolean(viewOnly);
            dos.writeUTF(statusMessage);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.SESSION_PERMISSION, toBytes());
    }

    public static SessionPermissionPayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            boolean waiting = dis.readBoolean();
            boolean viewOnly = dis.readBoolean();
            String msg = dis.readUTF();
            return new SessionPermissionPayload(waiting, viewOnly, msg);
        }
    }

    public static SessionPermissionPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.SESSION_PERMISSION) {
            throw new IllegalArgumentException("Loại gói tin không khớp SESSION_PERMISSION: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }
}

