package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Payload cho gói {@link PacketType#STREAM_CONFIG}:
 * Cho phép máy Controller điều chỉnh động chất lượng hình ảnh JPEG, tỷ lệ thu nhỏ độ phân giải,
 * tốc độ khung hình mục tiêu (FPS) và hiển thị con trỏ chuột của máy Host.
 */
public class StreamConfigPayload {

    private final float jpegQuality;
    private final float scaleFactor;
    private final int targetFps;
    private final boolean showRemoteCursor;

    public StreamConfigPayload(float jpegQuality, float scaleFactor, int targetFps, boolean showRemoteCursor) {
        this.jpegQuality = Math.max(0.2f, Math.min(0.95f, jpegQuality));
        this.scaleFactor = Math.max(0.5f, Math.min(1.0f, scaleFactor));
        this.targetFps = Math.max(5, Math.min(30, targetFps));
        this.showRemoteCursor = showRemoteCursor;
    }

    /** Chế độ Sắc nét (HD): JPEG 0.85, giữ nguyên độ phân giải gốc 100%, 20 FPS. */
    public static StreamConfigPayload highQuality(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.85f, 1.0f, 20, showRemoteCursor);
    }

    /** Chế độ Cân bằng (Mặc định): JPEG 0.60, độ phân giải gốc 100%, 18 FPS. */
    public static StreamConfigPayload balanced(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.60f, 1.0f, 18, showRemoteCursor);
    }

    /** Chế độ Mượt / Tiết kiệm mạng: JPEG 0.35, thu nhỏ 75% độ phân giải, 22 FPS. */
    public static StreamConfigPayload smoothLowBandwidth(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.35f, 0.75f, 22, showRemoteCursor);
    }

    public float getJpegQuality() {
        return jpegQuality;
    }

    public float getScaleFactor() {
        return scaleFactor;
    }

    public int getTargetFps() {
        return targetFps;
    }

    public boolean isShowRemoteCursor() {
        return showRemoteCursor;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(16);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeFloat(jpegQuality);
            dos.writeFloat(scaleFactor);
            dos.writeInt(targetFps);
            dos.writeBoolean(showRemoteCursor);
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.STREAM_CONFIG, toBytes());
    }

    public static StreamConfigPayload fromPacket(Packet packet) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(packet.getPayload()))) {
            float quality = dis.readFloat();
            float scale = dis.readFloat();
            int fps = dis.readInt();
            boolean cursor = dis.readBoolean();
            return new StreamConfigPayload(quality, scale, fps, cursor);
        }
    }
}
