package com.rdp.common.protocol;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.Arrays;
import java.util.Objects;

/**
 * Đại diện cho một đơn vị gói tin hoàn chỉnh truyền qua giao thức TCP.
 * <p>
 * Cấu trúc khung (Packet Framing):
 * <pre>
 * +-----------------------+-------------------------------+-------------------------+
 * | PacketType (1 byte)   | Payload Length (4 bytes, int) | Payload Data (N bytes)  |
 * +-----------------------+-------------------------------+-------------------------+
 * </pre>
 */
public final class Packet {

    /**
     * Kích thước phần Header cố định: 1 byte (PacketType) + 4 bytes (Payload Length).
     */
    public static final int HEADER_SIZE = 5;

    /**
     * Kích thước Payload tối đa cho phép (16 MB) nhằm bảo vệ bộ nhớ khỏi gói tin hỏng hoặc tấn công.
     */
    public static final int MAX_PAYLOAD_SIZE = 16 * 1024 * 1024;

    /**
     * Mảng byte rỗng dùng chung cho các gói tin không có payload.
     */
    public static final byte[] EMPTY_PAYLOAD = new byte[0];

    private final PacketType type;
    private final byte[] payload;

    /**
     * Khởi tạo gói tin với loại và mảng byte dữ liệu payload.
     *
     * @param type    loại gói tin (không được null)
     * @param payload dữ liệu payload (nếu null sẽ tự động chuyển thành mảng rỗng)
     */
    public Packet(PacketType type, byte[] payload) {
        this.type = Objects.requireNonNull(type, "PacketType không được phép null");
        this.payload = (payload != null) ? payload : EMPTY_PAYLOAD;
        if (this.payload.length > MAX_PAYLOAD_SIZE) {
            throw new IllegalArgumentException(
                    "Kích thước payload vượt quá giới hạn cho phép (" + this.payload.length + " > " + MAX_PAYLOAD_SIZE + " bytes)");
        }
    }

    /**
     * Khởi tạo gói tin không có dữ liệu payload (Payload Length = 0).
     *
     * @param type loại gói tin (không được null)
     */
    public Packet(PacketType type) {
        this(type, EMPTY_PAYLOAD);
    }

    public static Packet of(PacketType type, byte[] payload) {
        return new Packet(type, payload);
    }

    public static Packet empty(PacketType type) {
        return new Packet(type, EMPTY_PAYLOAD);
    }

    public PacketType getType() {
        return type;
    }

    public byte[] getPayload() {
        return payload;
    }

    public int getPayloadLength() {
        return payload.length;
    }

    /**
     * Tạo {@link DataInputStream} bọc trên mảng byte payload để hỗ trợ giải mã dữ liệu nhị phân.
     *
     * @return DataInputStream đọc từ payload
     */
    public DataInputStream createPayloadInputStream() {
        return new DataInputStream(new ByteArrayInputStream(payload));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Packet packet)) return false;
        return type == packet.type && Arrays.equals(payload, packet.payload);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(type);
        result = 31 * result + Arrays.hashCode(payload);
        return result;
    }

    @Override
    public String toString() {
        return "Packet{" +
                "type=" + type +
                " (0x" + String.format("%02X", type.getCode()) + ")" +
                ", payloadLength=" + payload.length +
                '}';
    }
}

