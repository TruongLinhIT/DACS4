package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#DISCONNECT} (0x08).
 * Thông báo ngắt phiên điều khiển từ một trong hai phía (Host hoặc Controller) hoặc từ Relay Server.
 */
public class DisconnectPayload {

    private final String partnerId;
    private final String reason;

    public DisconnectPayload() {
        this("", "Người dùng chủ động ngắt phiên điều khiển");
    }

    public DisconnectPayload(String partnerId, String reason) {
        this.partnerId = (partnerId != null) ? partnerId : "";
        this.reason = (reason != null) ? reason : "";
    }

    public String getPartnerId() {
        return partnerId;
    }

    public String getReason() {
        return reason;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeUTF(partnerId);
            dos.writeUTF(reason);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.DISCONNECT, toBytes());
    }

    public static DisconnectPayload fromBytes(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            return new DisconnectPayload("", "Phiên điều khiển đã kết thúc");
        }
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String partnerId = dis.readUTF();
            String reason = dis.readUTF();
            return new DisconnectPayload(partnerId, reason);
        }
    }

    public static DisconnectPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.DISCONNECT) {
            throw new IllegalArgumentException("Loại gói tin không khớp DISCONNECT: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "DisconnectPayload{" +
                "partnerId='" + partnerId + '\'' +
                ", reason='" + reason + '\'' +
                '}';
    }
}

