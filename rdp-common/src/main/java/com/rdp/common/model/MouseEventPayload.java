package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Objects;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#MOUSE_EVENT} (0x06).
 * <p>
 * Chứa loại sự kiện chuột ({@link MouseActionType}: MOVE, PRESS, RELEASE, WHEEL),
 * mã nút chuột ({@code button}), lượng cuộn chuột ({@code wheelAmt}),
 * và tọa độ chuẩn hóa ({@code ratioX}, {@code ratioY} kiểu float từ 0.0 đến 1.0).
 * <p>
 * Cấu trúc nhị phân cố định 17 bytes:
 * {@code [1 byte: actionType] + [4 bytes int: button] + [4 bytes int: wheelAmt] + [4 bytes float: ratioX] + [4 bytes float: ratioY]}
 */
public class MouseEventPayload {

    public static final int PAYLOAD_BYTE_LENGTH = 17;

    private final MouseActionType actionType;
    private final int button;
    private final int wheelAmt;
    private final float ratioX;
    private final float ratioY;

    public MouseEventPayload(MouseActionType actionType, int button, int wheelAmt, float ratioX, float ratioY) {
        this.actionType = Objects.requireNonNull(actionType, "MouseActionType không được phép null");
        this.button = button;
        this.wheelAmt = wheelAmt;
        this.ratioX = clampRatio(ratioX);
        this.ratioY = clampRatio(ratioY);
    }

    public static MouseEventPayload move(float ratioX, float ratioY) {
        return new MouseEventPayload(MouseActionType.MOVE, 0, 0, ratioX, ratioY);
    }

    public static MouseEventPayload press(int button, float ratioX, float ratioY) {
        return new MouseEventPayload(MouseActionType.PRESS, button, 0, ratioX, ratioY);
    }

    public static MouseEventPayload release(int button, float ratioX, float ratioY) {
        return new MouseEventPayload(MouseActionType.RELEASE, button, 0, ratioX, ratioY);
    }

    public static MouseEventPayload wheel(int wheelAmt, float ratioX, float ratioY) {
        return new MouseEventPayload(MouseActionType.WHEEL, 0, wheelAmt, ratioX, ratioY);
    }

    private static float clampRatio(float value) {
        if (Float.isNaN(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    public MouseActionType getActionType() {
        return actionType;
    }

    public int getButton() {
        return button;
    }

    public int getWheelAmt() {
        return wheelAmt;
    }

    public float getRatioX() {
        return ratioX;
    }

    public float getRatioY() {
        return ratioY;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(PAYLOAD_BYTE_LENGTH);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeByte(actionType.getCode());
            dos.writeInt(button);
            dos.writeInt(wheelAmt);
            dos.writeFloat(ratioX);
            dos.writeFloat(ratioY);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.MOUSE_EVENT, toBytes());
    }

    public static MouseEventPayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            MouseActionType actionType = MouseActionType.fromByte(dis.readByte());
            int button = dis.readInt();
            int wheelAmt = dis.readInt();
            float ratioX = dis.readFloat();
            float ratioY = dis.readFloat();
            return new MouseEventPayload(actionType, button, wheelAmt, ratioX, ratioY);
        }
    }

    public static MouseEventPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.MOUSE_EVENT) {
            throw new IllegalArgumentException("Loại gói tin không khớp MOUSE_EVENT: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "MouseEventPayload{" +
                "actionType=" + actionType +
                ", button=" + button +
                ", wheelAmt=" + wheelAmt +
                ", ratioX=" + ratioX +
                ", ratioY=" + ratioY +
                '}';
    }
}

