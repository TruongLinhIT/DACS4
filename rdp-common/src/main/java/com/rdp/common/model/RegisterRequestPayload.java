package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#REGISTER_REQ} (0x01).
 * Client gửi thông tin định danh máy (tên máy, hệ điều hành) hoặc gửi gói rỗng để xin cấp ID &amp; Password.
 */
public class RegisterRequestPayload {

    private final String hostname;
    private final String osName;

    public RegisterRequestPayload() {
        this(
                System.getProperty("user.name", "Unknown-PC"),
                System.getProperty("os.name", "Unknown-OS")
        );
    }

    public RegisterRequestPayload(String hostname, String osName) {
        this.hostname = (hostname != null) ? hostname : "";
        this.osName = (osName != null) ? osName : "";
    }

    public String getHostname() {
        return hostname;
    }

    public String getOsName() {
        return osName;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeUTF(hostname);
            dos.writeUTF(osName);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.REGISTER_REQ, toBytes());
    }

    public static RegisterRequestPayload fromBytes(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            return new RegisterRequestPayload("Client", "Unknown");
        }
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String hostname = dis.readUTF();
            String osName = dis.readUTF();
            return new RegisterRequestPayload(hostname, osName);
        }
    }

    public static RegisterRequestPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.REGISTER_REQ) {
            throw new IllegalArgumentException("Loại gói tin không khớp REGISTER_REQ: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "RegisterRequestPayload{" +
                "hostname='" + hostname + '\'' +
                ", osName='" + osName + '\'' +
                '}';
    }
}

