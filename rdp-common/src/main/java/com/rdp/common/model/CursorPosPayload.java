package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Payload 8 bytes cho gói {@link PacketType#CURSOR_POS} (0x14):
 * Tách riêng tọa độ con trỏ chuột của máy Host khỏi ảnh chụp màn hình để khi di chuột trên nền tĩnh,
 * hệ thống chỉ gửi 8 bytes thay vì phải nén lại toàn bộ khung hình JPEG hàng trăm KB.
 */
public class CursorPosPayload {

    private final float ratioX;
    private final float ratioY;

    public CursorPosPayload(float ratioX, float ratioY) {
        this.ratioX = clamp(ratioX);
        this.ratioY = clamp(ratioY);
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    public float getRatioX() {
        return ratioX;
    }

    public float getRatioY() {
        return ratioY;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(8);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeFloat(ratioX);
            dos.writeFloat(ratioY);
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.CURSOR_POS, toBytes());
    }

    public static CursorPosPayload fromPacket(Packet packet) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(packet.getPayload()))) {
            return new CursorPosPayload(dis.readFloat(), dis.readFloat());
        }
    }
}
