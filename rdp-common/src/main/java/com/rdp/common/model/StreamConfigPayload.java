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
 * tốc độ khung hình mục tiêu (FPS), hiển thị con trỏ chuột và chế độ Tự động thích ứng mạng (ABR).
 */
public class StreamConfigPayload {

    private final float jpegQuality;
    private final float scaleFactor;
    private final int targetFps;
    private final boolean showRemoteCursor;
    private final boolean adaptiveBitrate;

    public StreamConfigPayload(float jpegQuality, float scaleFactor, int targetFps, boolean showRemoteCursor) {
        this(jpegQuality, scaleFactor, targetFps, showRemoteCursor, false);
    }

    public StreamConfigPayload(
            float jpegQuality,
            float scaleFactor,
            int targetFps,
            boolean showRemoteCursor,
            boolean adaptiveBitrate) {
        this.jpegQuality = Math.max(0.2f, Math.min(0.95f, jpegQuality));
        this.scaleFactor = Math.max(0.5f, Math.min(1.0f, scaleFactor));
        this.targetFps = Math.max(5, Math.min(30, targetFps));
        this.showRemoteCursor = showRemoteCursor;
        this.adaptiveBitrate = adaptiveBitrate;
    }

    /** Chế độ Tự động thích ứng (Auto ABR như TeamViewer/UltraViewer): tự co giãn theo tốc độ mạng 4G/LAN. */
    public static StreamConfigPayload autoAdaptive(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.60f, 1.0f, 20, showRemoteCursor, true);
    }

    /** Chế độ Sắc nét (HD): JPEG 0.85, giữ nguyên độ phân giải gốc 100%, 20 FPS. */
    public static StreamConfigPayload highQuality(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.85f, 1.0f, 20, showRemoteCursor, false);
    }

    /** Chế độ Cân bằng: JPEG 0.60, độ phân giải gốc 100%, 18 FPS. */
    public static StreamConfigPayload balanced(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.60f, 1.0f, 18, showRemoteCursor, false);
    }

    /** Chế độ Mượt / Tiết kiệm mạng: JPEG 0.35, thu nhỏ 70% độ phân giải, 20 FPS. */
    public static StreamConfigPayload smoothLowBandwidth(boolean showRemoteCursor) {
        return new StreamConfigPayload(0.35f, 0.70f, 20, showRemoteCursor, false);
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

    public boolean isAdaptiveBitrate() {
        return adaptiveBitrate;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(16);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeFloat(jpegQuality);
            dos.writeFloat(scaleFactor);
            dos.writeInt(targetFps);
            dos.writeBoolean(showRemoteCursor);
            dos.writeBoolean(adaptiveBitrate);
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.STREAM_CONFIG, toBytes());
    }

    public static StreamConfigPayload fromPacket(Packet packet) throws IOException {
        byte[] raw = packet.getPayload();
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(raw))) {
            float quality = dis.readFloat();
            float scale = dis.readFloat();
            int fps = dis.readInt();
            boolean cursor = dis.readBoolean();
            boolean adaptive = (dis.available() > 0) && dis.readBoolean();
            return new StreamConfigPayload(quality, scale, fps, cursor, adaptive);
        }
    }
}
