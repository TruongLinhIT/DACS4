package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#REGISTER_RES} (0x02).
 * Relay Server trả về ID (6 chữ số) và Password cho Client sau khi đăng ký.
 */
public class RegisterResponsePayload {

    private final boolean success;
    private final String clientId;
    private final String password;
    private final String message;

    public RegisterResponsePayload(boolean success, String clientId, String password, String message) {
        this.success = success;
        this.clientId = (clientId != null) ? clientId : "";
        this.password = (password != null) ? password : "";
        this.message = (message != null) ? message : "";
    }

    public static RegisterResponsePayload ok(String clientId, String password) {
        return new RegisterResponsePayload(true, clientId, password, "Đăng ký thành công");
    }

    public static RegisterResponsePayload fail(String message) {
        return new RegisterResponsePayload(false, "", "", message);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getClientId() {
        return clientId;
    }

    public String getPassword() {
        return password;
    }

    public String getMessage() {
        return message;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeBoolean(success);
            dos.writeUTF(clientId);
            dos.writeUTF(password);
            dos.writeUTF(message);
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.REGISTER_RES, toBytes());
    }

    public static RegisterResponsePayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            boolean success = dis.readBoolean();
            String clientId = dis.readUTF();
            String password = dis.readUTF();
            String message = dis.readUTF();
            return new RegisterResponsePayload(success, clientId, password, message);
        }
    }

    public static RegisterResponsePayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.REGISTER_RES) {
            throw new IllegalArgumentException("Loại gói tin không khớp REGISTER_RES: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }

    @Override
    public String toString() {
        return "RegisterResponsePayload{" +
                "success=" + success +
                ", clientId='" + clientId + '\'' +
                ", password='" + password + '\'' +
                ", message='" + message + '\'' +
                '}';
    }
}

