package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Payload 4 bytes cho gói {@link PacketType#FRAME_ACK} (0x13):
 * Controller báo cho Host biết số lượng khung hình vừa nhận xong để điều khiển luồng (Sliding-Window Flow Control),
 * ngăn chặn triệt để hiện tượng dồn ứ bộ đệm TCP (Bufferbloat) trên mạng 4G yếu.
 */
public class FrameAckPayload {

    private final int ackCount;

    public FrameAckPayload(int ackCount) {
        this.ackCount = Math.max(1, ackCount);
    }

    public int getAckCount() {
        return ackCount;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(4);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeInt(ackCount);
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.FRAME_ACK, toBytes());
    }

    public static FrameAckPayload fromPacket(Packet packet) throws IOException {
        byte[] payload = packet.getPayload();
        if (payload == null || payload.length < 4) {
            return new FrameAckPayload(1);
        }
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(payload))) {
            return new FrameAckPayload(dis.readInt());
        }
    }
}
