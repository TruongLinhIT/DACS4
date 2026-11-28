package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#CLIPBOARD_SYNC} (0x0A).
 * Đồng bộ nội dung văn bản Clipboard hai chiều giữa Controller và Host.
 */
public class ClipboardPayload {

    private final String senderId;
    private final String textContent;

    public ClipboardPayload(String senderId, String textContent) {
        this.senderId = (senderId != null) ? senderId : "";
        this.textContent = (textContent != null) ? textContent : "";
    }

    public String getSenderId() {
        return senderId;
    }

    public String getTextContent() {
        return textContent;
    }

    public byte[] toBytes() throws IOException {
        byte[] contentBytes = textContent.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream baos = new ByteArrayOutputStream(32 + contentBytes.length);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeUTF(senderId);
            dos.writeInt(contentBytes.length);
            if (contentBytes.length > 0) {
                dos.write(contentBytes);
            }
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.CLIPBOARD_SYNC, toBytes());
    }

    public static ClipboardPayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String senderId = dis.readUTF();
            int len = dis.readInt();
            byte[] contentBytes = (len > 0) ? new byte[len] : Packet.EMPTY_PAYLOAD;
            if (len > 0) {
                dis.readFully(contentBytes);
            }
            String textContent = new String(contentBytes, StandardCharsets.UTF_8);
            return new ClipboardPayload(senderId, textContent);
        }
    }

    public static ClipboardPayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.CLIPBOARD_SYNC) {
            throw new IllegalArgumentException("Loại gói tin không khớp CLIPBOARD_SYNC: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }
}

