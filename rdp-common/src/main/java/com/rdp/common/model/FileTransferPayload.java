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
 * Dữ liệu Payload cho gói tin {@link PacketType#FILE_TRANSFER} (0x0B).
 * <p>
 * Hỗ trợ truyền file theo từng phân mảnh (Chunked File Transfer) qua Relay Server
 * nhằm đảm bảo không làm nghẽn luồng truyền hình ảnh {@code SCREEN_FRAME}.
 */
public class FileTransferPayload {

    /**
     * Kích thước mỗi phân mảnh file mặc định (32 KB).
     */
    public static final int DEFAULT_CHUNK_SIZE = 32 * 1024;

    private final FileChunkType chunkType;
    private final String transferId;
    private final String fileName;
    private final long totalFileSize;
    private final long offset;
    private final byte[] chunkData;

    public FileTransferPayload(
            FileChunkType chunkType,
            String transferId,
            String fileName,
            long totalFileSize,
            long offset,
            byte[] chunkData) {

        this.chunkType = Objects.requireNonNull(chunkType, "FileChunkType không được null");
        this.transferId = (transferId != null) ? transferId : "";
        this.fileName = (fileName != null) ? fileName : "unnamed.bin";
        this.totalFileSize = Math.max(0L, totalFileSize);
        this.offset = Math.max(0L, offset);
        this.chunkData = (chunkData != null) ? chunkData : Packet.EMPTY_PAYLOAD;
    }

    public static FileTransferPayload start(String transferId, String fileName, long totalFileSize) {
        return new FileTransferPayload(FileChunkType.START, transferId, fileName, totalFileSize, 0L, Packet.EMPTY_PAYLOAD);
    }

    public static FileTransferPayload data(
            String transferId,
            String fileName,
            long totalFileSize,
            long offset,
            byte[] chunkData) {
        return new FileTransferPayload(FileChunkType.DATA, transferId, fileName, totalFileSize, offset, chunkData);
    }

    public static FileTransferPayload eof(String transferId, String fileName, long totalFileSize) {
        return new FileTransferPayload(FileChunkType.EOF, transferId, fileName, totalFileSize, totalFileSize, Packet.EMPTY_PAYLOAD);
    }

    public FileChunkType getChunkType() {
        return chunkType;
    }

    public String getTransferId() {
        return transferId;
    }

    public String getFileName() {
        return fileName;
    }

    public long getTotalFileSize() {
        return totalFileSize;
    }

    public long getOffset() {
        return offset;
    }

    public byte[] getChunkData() {
        return chunkData;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(64 + chunkData.length);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeByte(chunkType.getCode());
            dos.writeUTF(transferId);
            dos.writeUTF(fileName);
            dos.writeLong(totalFileSize);
            dos.writeLong(offset);
            dos.writeInt(chunkData.length);
            if (chunkData.length > 0) {
                dos.write(chunkData);
            }
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.FILE_TRANSFER, toBytes());
    }

    public static FileTransferPayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            FileChunkType chunkType = FileChunkType.fromByte(dis.readByte());
            String transferId = dis.readUTF();
            String fileName = dis.readUTF();
            long totalFileSize = dis.readLong();
            long offset = dis.readLong();
            int dataLen = dis.readInt();
            byte[] chunkData = (dataLen > 0) ? new byte[dataLen] : Packet.EMPTY_PAYLOAD;
            if (dataLen > 0) {
                dis.readFully(chunkData);
            }
            return new FileTransferPayload(chunkType, transferId, fileName, totalFileSize, offset, chunkData);
        }
    }

    public static FileTransferPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.FILE_TRANSFER) {
            throw new IllegalArgumentException("Loại gói tin không khớp FILE_TRANSFER: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }
}

