package com.rdp.common.protocol;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Bộ đọc gói tin từ luồng TCP ({@link DataInputStream}) theo cơ chế Length-Prefixed Framing.
 * <p>
 * Đảm bảo đọc chính xác và đầy đủ số byte của từng gói tin bằng {@link DataInputStream#readFully(byte[])},
 * giải quyết triệt để hiện tượng dính gói (packet coalescing) hoặc phân mảnh gói (packet fragmentation) của TCP.
 */
public class PacketReader implements Closeable {

    private final DataInputStream inputStream;

    /**
     * Khởi tạo {@code PacketReader} từ một {@link InputStream} bất kỳ.
     *
     * @param inputStream luồng đầu vào của Socket
     */
    public PacketReader(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "InputStream không được phép null");
        this.inputStream = (inputStream instanceof DataInputStream dis)
                ? dis
                : new DataInputStream(inputStream);
    }

    /**
     * Khởi tạo {@code PacketReader} từ một {@link DataInputStream}.
     *
     * @param dataInputStream luồng DataInputStream đầu vào
     */
    public PacketReader(DataInputStream dataInputStream) {
        this.inputStream = Objects.requireNonNull(dataInputStream, "DataInputStream không được phép null");
    }

    /**
     * Đọc một gói tin hoàn chỉnh tiếp theo từ luồng TCP.
     * Phương thức này sẽ block cho đến khi nhận đủ toàn bộ Header và Payload của gói tin,
     * hoặc ném ra {@link EOFException} khi phía bên kia đóng kết nối.
     *
     * @return đối tượng {@link Packet} đã đọc đầy đủ dữ liệu
     * @throws EOFException nếu luồng kết thúc (đối tác ngắt kết nối)
     * @throws IOException  nếu có lỗi I/O hoặc định dạng khung gói tin không hợp lệ
     */
    public Packet readPacket() throws IOException {
        // 1. Đọc 1 byte PacketType (ném EOFException nếu stream đã đóng)
        byte rawType = inputStream.readByte();
        PacketType packetType;
        try {
            packetType = PacketType.fromByte(rawType);
        } catch (IllegalArgumentException e) {
            throw new IOException("Lỗi đóng khung giao thức (Framing Error) - " + e.getMessage(), e);
        }

        // 2. Đọc 4 bytes Payload Length (kiểu int Big-Endian chuẩn của DataInputStream)
        int payloadLength = inputStream.readInt();
        if (payloadLength < 0 || payloadLength > Packet.MAX_PAYLOAD_SIZE) {
            throw new IOException(String.format(
                    "Kích thước Payload không hợp lệ (%d bytes) cho gói tin %s. Giới hạn tối đa: %d bytes.",
                    payloadLength, packetType, Packet.MAX_PAYLOAD_SIZE));
        }

        // 3. Đọc đầy đủ N bytes Payload Data bằng readFully
        if (payloadLength == 0) {
            return new Packet(packetType, Packet.EMPTY_PAYLOAD);
        }

        byte[] payload = new byte[payloadLength];
        inputStream.readFully(payload);
        return new Packet(packetType, payload);
    }

    public DataInputStream getInputStream() {
        return inputStream;
    }

    @Override
    public void close() throws IOException {
        inputStream.close();
    }
}

