package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Payload 8 bytes cho gói tin đo độ trễ mạng {@link PacketType#PING} và {@link PacketType#PONG}.
 * Chứa dấu thời gian {@code System.nanoTime()} của máy gửi để tính thời gian khứ hồi (RTT - ms).
 */
public class PingPayload {

    private final long timestampNanos;

    public PingPayload(long timestampNanos) {
        this.timestampNanos = timestampNanos;
    }

    public static PingPayload now() {
        return new PingPayload(System.nanoTime());
    }

    public long getTimestampNanos() {
        return timestampNanos;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(8);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeLong(timestampNanos);
        }
        return baos.toByteArray();
    }

    public Packet toPingPacket() throws IOException {
        return new Packet(PacketType.PING, toBytes());
    }

    public Packet toPongPacket() throws IOException {
        return new Packet(PacketType.PONG, toBytes());
    }

    public static PingPayload fromPacket(Packet packet) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(packet.getPayload()))) {
            long ts = dis.readLong();
            return new PingPayload(ts);
        }
    }
}
