package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.util.Objects;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#SCREEN_FRAME} (0x05).
 * Chứa trực tiếp mảng byte ảnh JPEG chụp màn hình để tối ưu hóa băng thông và tránh sao chép bộ nhớ dư thừa.
 */
public class ScreenFramePayload {

    private final byte[] jpegData;

    public ScreenFramePayload(byte[] jpegData) {
        this.jpegData = Objects.requireNonNull(jpegData, "Mảng byte ảnh JPEG không được phép null");
    }

    public byte[] getJpegData() {
        return jpegData;
    }

    public int getFrameSize() {
        return jpegData.length;
    }

    public byte[] toBytes() {
        return jpegData;
    }

    public Packet toPacket() {
        return new Packet(PacketType.SCREEN_FRAME, jpegData);
    }

    public static ScreenFramePayload fromBytes(byte[] bytes) {
        return new ScreenFramePayload(bytes != null ? bytes : Packet.EMPTY_PAYLOAD);
    }

    public static ScreenFramePayload fromPacket(Packet packet) {
        if (packet.getType() != PacketType.SCREEN_FRAME) {
            throw new IllegalArgumentException("Loại gói tin không khớp SCREEN_FRAME: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "ScreenFramePayload{jpegBytes=" + jpegData.length + '}';
    }
}

