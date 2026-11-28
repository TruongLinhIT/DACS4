package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#CONNECT_REQ} (0x03).
 * Controller gửi yêu cầu kết nối tới ID đối tác (6 chữ số) kèm theo Password.
 */
public class ConnectRequestPayload {

    private final String targetId;
    private final String password;

    public ConnectRequestPayload(String targetId, String password) {
        this.targetId = (targetId != null) ? targetId.trim() : "";
        this.password = (password != null) ? password.trim() : "";
    }

    public String getTargetId() {
        return targetId;
    }

    public String getPassword() {
        return password;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeUTF(targetId);
            dos.writeUTF(password);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.CONNECT_REQ, toBytes());
    }

    public static ConnectRequestPayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String targetId = dis.readUTF();
            String password = dis.readUTF();
            return new ConnectRequestPayload(targetId, password);
        }
    }

    public static ConnectRequestPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.CONNECT_REQ) {
            throw new IllegalArgumentException("Loại gói tin không khớp CONNECT_REQ: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "ConnectRequestPayload{" +
                "targetId='" + targetId + '\'' +
                ", password='***'" +
                '}';
    }
}

