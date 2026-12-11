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
 * Dữ liệu Payload cho gói tin {@link PacketType#KEY_EVENT} (0x07).
 * <p>
 * Chứa loại sự kiện bàn phím ({@link KeyActionType}: PRESS, RELEASE)
 * và mã phím {@code keyCode} kiểu {@code int} tương thích với {@code java.awt.event.KeyEvent}.
 * <p>
 * Cấu trúc nhị phân cố định 5 bytes:
 * {@code [1 byte: actionType] + [4 bytes int: keyCode]}
 */
public class KeyEventPayload {

    public static final int PAYLOAD_BYTE_LENGTH = 5;

    // Mã phím tắt hệ thống đặc biệt (keyCode < 0) để máy Host thực thi trực tiếp với độ trễ chuẩn
    public static final int SHORTCUT_WIN_D = -1;
    public static final int SHORTCUT_TASK_MANAGER = -2;
    public static final int SHORTCUT_WIN_E = -3;
    public static final int SHORTCUT_WIN_R = -4;
    public static final int SHORTCUT_ALT_TAB = -5;
    public static final int SHORTCUT_ALT_F4 = -6;

    private final KeyActionType actionType;
    private final int keyCode;

    public KeyEventPayload(KeyActionType actionType, int keyCode) {
        this.actionType = Objects.requireNonNull(actionType, "KeyActionType không được phép null");
        this.keyCode = keyCode;
    }

    public static KeyEventPayload press(int keyCode) {
        return new KeyEventPayload(KeyActionType.PRESS, keyCode);
    }

    public static KeyEventPayload release(int keyCode) {
        return new KeyEventPayload(KeyActionType.RELEASE, keyCode);
    }

    public KeyActionType getActionType() {
        return actionType;
    }

    public int getKeyCode() {
        return keyCode;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(PAYLOAD_BYTE_LENGTH);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeByte(actionType.getCode());
            dos.writeInt(keyCode);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.KEY_EVENT, toBytes());
    }

    public static KeyEventPayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            KeyActionType actionType = KeyActionType.fromByte(dis.readByte());
            int keyCode = dis.readInt();
            return new KeyEventPayload(actionType, keyCode);
        }
    }

    public static KeyEventPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.KEY_EVENT) {
            throw new IllegalArgumentException("Loại gói tin không khớp KEY_EVENT: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "KeyEventPayload{" +
                "actionType=" + actionType +
                ", keyCode=" + keyCode +
                '}';
    }
}

