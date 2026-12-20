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
 * Payload cho gói {@link PacketType#SCREEN_REGION} (0x12):
 * Truyền duy nhất vùng hình chữ nhật có điểm ảnh thay đổi (Dirty-Rectangle Delta Encoding)
 * tương tự cơ chế tối ưu băng thông của TeamViewer / UltraViewer.
 * <p>
 * Cấu trúc nhị phân:
 * {@code [2B short: fullWidth] + [2B short: fullHeight] + [2B short: x] + [2B short: y]
 * + [2B short: width] + [2B short: height] + [N bytes: JPEG patch]}
 */
public class ScreenRegionPayload {

    public static final int REGION_HEADER_BYTES = 12;

    private final int fullWidth;
    private final int fullHeight;
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final byte[] jpegData;

    public ScreenRegionPayload(
            int fullWidth,
            int fullHeight,
            int x,
            int y,
            int width,
            int height,
            byte[] jpegData) {
        this.fullWidth = fullWidth;
        this.fullHeight = fullHeight;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.jpegData = Objects.requireNonNull(jpegData, "Dữ liệu JPEG vùng thay đổi không được null");
    }

    public int getFullWidth() {
        return fullWidth;
    }

    public int getFullHeight() {
        return fullHeight;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public byte[] getJpegData() {
        return jpegData;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(REGION_HEADER_BYTES + jpegData.length);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeShort(fullWidth);
            dos.writeShort(fullHeight);
            dos.writeShort(x);
            dos.writeShort(y);
            dos.writeShort(width);
            dos.writeShort(height);
            if (jpegData.length > 0) {
                dos.write(jpegData);
            }
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.SCREEN_REGION, toBytes());
    }

    public static ScreenRegionPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.SCREEN_REGION) {
            throw new IllegalArgumentException("Loại gói tin không khớp SCREEN_REGION: " + packet.getType());
        }
        byte[] raw = packet.getPayload();
        if (raw.length < REGION_HEADER_BYTES) {
            throw new IOException("Payload SCREEN_REGION không đủ 12 bytes header");
        }
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(raw))) {
            int fullW = Short.toUnsignedInt(dis.readShort());
            int fullH = Short.toUnsignedInt(dis.readShort());
            int rx = Short.toUnsignedInt(dis.readShort());
            int ry = Short.toUnsignedInt(dis.readShort());
            int rw = Short.toUnsignedInt(dis.readShort());
            int rh = Short.toUnsignedInt(dis.readShort());
            int jpegLen = raw.length - REGION_HEADER_BYTES;
            byte[] jpeg = (jpegLen > 0) ? new byte[jpegLen] : Packet.EMPTY_PAYLOAD;
            if (jpegLen > 0) {
                dis.readFully(jpeg);
            }
            return new ScreenRegionPayload(fullW, fullH, rx, ry, rw, rh, jpeg);
        }
    }
}
