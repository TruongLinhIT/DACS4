package com.rdp.common.protocol;

import java.io.Closeable;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Objects;

/**
 * Bộ ghi gói tin ra luồng TCP ({@link DataOutputStream}) theo cơ chế Length-Prefixed Framing.
 * <p>
 * Mọi thao tác ghi đều được đồng bộ hóa ({@code synchronized}) trên khóa nội bộ nhằm đảm bảo
 * an toàn đa luồng (Thread-Safe) khi nhiều luồng cùng gửi dữ liệu qua một kết nối TCP duy nhất
 * (ví dụ: luồng gửi khung hình màn hình và luồng phản hồi điều khiển).
 */
public class PacketWriter implements Closeable {

    private final DataOutputStream outputStream;
    private final Object writeLock = new Object();

    /**
     * Khởi tạo {@code PacketWriter} từ một {@link OutputStream} bất kỳ.
     *
     * @param outputStream luồng đầu ra của Socket
     */
    public PacketWriter(OutputStream outputStream) {
        Objects.requireNonNull(outputStream, "OutputStream không được phép null");
        this.outputStream = (outputStream instanceof DataOutputStream dos)
                ? dos
                : new DataOutputStream(outputStream);
    }

    /**
     * Khởi tạo {@code PacketWriter} từ một {@link DataOutputStream}.
     *
     * @param dataOutputStream luồng DataOutputStream đầu ra
     */
    public PacketWriter(DataOutputStream dataOutputStream) {
        this.outputStream = Objects.requireNonNull(dataOutputStream, "DataOutputStream không được phép null");
    }

    /**
     * Ghi một đối tượng {@link Packet} ra luồng TCP một cách an toàn đa luồng.
     *
     * @param packet gói tin cần gửi
     * @throws IOException nếu có lỗi xảy ra khi ghi xuống Socket
     */
    public void writePacket(Packet packet) throws IOException {
        Objects.requireNonNull(packet, "Packet không được phép null");
        writePacket(packet.getType(), packet.getPayload());
    }

    /**
     * Ghi trực tiếp loại gói tin và mảng byte payload ra luồng TCP một cách an toàn đa luồng.
     * Cấu trúc ghi: {@code [1 byte: PacketType] + [4 bytes: Payload Length] + [N bytes: Payload Data]}.
     *
     * @param type    loại gói tin (không được null)
     * @param payload mảng byte payload (nếu null sẽ được coi là mảng rỗng 0 byte)
     * @throws IOException nếu xảy ra lỗi I/O trên kết nối
     */
    public void writePacket(PacketType type, byte[] payload) throws IOException {
        Objects.requireNonNull(type, "PacketType không được phép null");
        byte[] safePayload = (payload != null) ? payload : Packet.EMPTY_PAYLOAD;

        if (safePayload.length > Packet.MAX_PAYLOAD_SIZE) {
            throw new IOException(String.format(
                    "Kích thước Payload vượt quá giới hạn cho phép (%d > %d bytes)",
                    safePayload.length, Packet.MAX_PAYLOAD_SIZE));
        }

        synchronized (writeLock) {
            outputStream.writeByte(type.getCode());
            outputStream.writeInt(safePayload.length);
            if (safePayload.length > 0) {
                outputStream.write(safePayload);
            }
            outputStream.flush();
        }
    }

    /**
     * Gửi nhanh một gói tin không có payload (Payload Length = 0).
     *
     * @param type loại gói tin
     * @throws IOException nếu xảy ra lỗi I/O
     */
    public void writeEmptyPacket(PacketType type) throws IOException {
        writePacket(type, Packet.EMPTY_PAYLOAD);
    }

    public DataOutputStream getOutputStream() {
        return outputStream;
    }

    @Override
    public void close() throws IOException {
        synchronized (writeLock) {
            outputStream.close();
        }
    }
}

