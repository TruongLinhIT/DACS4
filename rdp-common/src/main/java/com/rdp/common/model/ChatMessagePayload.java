package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#CHAT_MESSAGE} (0x09).
 * Dùng cho chức năng Chat trực tiếp trong phiên giữa Controller và Host.
 */
public class ChatMessagePayload {

    private final String senderId;
    private final String message;
    private final long timestamp;

    public ChatMessagePayload(String senderId, String message) {
        this(senderId, message, System.currentTimeMillis());
    }

    public ChatMessagePayload(String senderId, String message, long timestamp) {
        this.senderId = (senderId != null) ? senderId : "";
        this.message = (message != null) ? message : "";
        this.timestamp = timestamp;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeUTF(senderId);
            dos.writeUTF(message);
            dos.writeLong(timestamp);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.CHAT_MESSAGE, toBytes());
    }

    public static ChatMessagePayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String senderId = dis.readUTF();
            String message = dis.readUTF();
            long timestamp = dis.readLong();
            return new ChatMessagePayload(senderId, message, timestamp);
        }
    }

    public static ChatMessagePayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.CHAT_MESSAGE) {
            throw new IllegalArgumentException("Loại gói tin không khớp CHAT_MESSAGE: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "ChatMessagePayload{" +
                "senderId='" + senderId + '\'' +
                ", message='" + message + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}

