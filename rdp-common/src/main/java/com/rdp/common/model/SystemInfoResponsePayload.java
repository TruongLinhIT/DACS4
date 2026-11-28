package com.rdp.common.model;

import com.rdp.common.protocol.Packet;
import com.rdp.common.protocol.PacketType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Dữ liệu Payload cho gói tin {@link PacketType#SYSTEM_INFO_RES} (0x0E).
 * Chứa toàn bộ thông tin cấu hình phần cứng &amp; hệ điều hành của máy đối tác (Host).
 */
public class SystemInfoResponsePayload {

    private final String hostname;
    private final String localIp;
    private final String userName;
    private final String osName;
    private final String osVersion;
    private final String osArch;
    private final int cpuCores;
    private final long totalRamBytes;
    private final long freeRamBytes;
    private final String screenResolution;
    private final List<DiskDriveInfo> drives;

    public SystemInfoResponsePayload(
            String hostname,
            String localIp,
            String userName,
            String osName,
            String osVersion,
            String osArch,
            int cpuCores,
            long totalRamBytes,
            long freeRamBytes,
            String screenResolution,
            List<DiskDriveInfo> drives) {

        this.hostname = (hostname != null) ? hostname : "Unknown";
        this.localIp = (localIp != null) ? localIp : "127.0.0.1";
        this.userName = (userName != null) ? userName : "Unknown";
        this.osName = (osName != null) ? osName : "Unknown";
        this.osVersion = (osVersion != null) ? osVersion : "";
        this.osArch = (osArch != null) ? osArch : "";
        this.cpuCores = Math.max(1, cpuCores);
        this.totalRamBytes = Math.max(0L, totalRamBytes);
        this.freeRamBytes = Math.max(0L, freeRamBytes);
        this.screenResolution = (screenResolution != null) ? screenResolution : "";
        this.drives = (drives != null) ? new ArrayList<>(drives) : Collections.emptyList();
    }

    public String getHostname() {
        return hostname;
    }

    public String getLocalIp() {
        return localIp;
    }

    public String getUserName() {
        return userName;
    }

    public String getOsName() {
        return osName;
    }

    public String getOsVersion() {
        return osVersion;
    }

    public String getOsArch() {
        return osArch;
    }

    public int getCpuCores() {
        return cpuCores;
    }

    public long getTotalRamBytes() {
        return totalRamBytes;
    }

    public long getFreeRamBytes() {
        return freeRamBytes;
    }

    public String getScreenResolution() {
        return screenResolution;
    }

    public List<DiskDriveInfo> getDrives() {
        return Collections.unmodifiableList(drives);
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(512);
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeUTF(hostname);
            dos.writeUTF(localIp);
            dos.writeUTF(userName);
            dos.writeUTF(osName);
            dos.writeUTF(osVersion);
            dos.writeUTF(osArch);
            dos.writeInt(cpuCores);
            dos.writeLong(totalRamBytes);
            dos.writeLong(freeRamBytes);
            dos.writeUTF(screenResolution);

            dos.writeInt(drives.size());
            for (DiskDriveInfo d : drives) {
                dos.writeUTF(d.getDrivePath());
                dos.writeLong(d.getTotalBytes());
                dos.writeLong(d.getFreeBytes());
            }
            dos.flush();
        }
        return baos.toByteArray();
    }

    public Packet toPacket() throws IOException {
        return new Packet(PacketType.SYSTEM_INFO_RES, toBytes());
    }

    public static SystemInfoResponsePayload fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes))) {
            String hostname = dis.readUTF();
            String localIp = dis.readUTF();
            String userName = dis.readUTF();
            String osName = dis.readUTF();
            String osVersion = dis.readUTF();
            String osArch = dis.readUTF();
            int cpuCores = dis.readInt();
            long totalRam = dis.readLong();
            long freeRam = dis.readLong();
            String screenRes = dis.readUTF();

            int driveCount = Math.max(0, Math.min(64, dis.readInt()));
            List<DiskDriveInfo> drives = new ArrayList<>(driveCount);
            for (int i = 0; i < driveCount; i++) {
                String path = dis.readUTF();
                long total = dis.readLong();
                long free = dis.readLong();
                drives.add(new DiskDriveInfo(path, total, free));
            }

            return new SystemInfoResponsePayload(
                    hostname, localIp, userName, osName, osVersion, osArch,
                    cpuCores, totalRam, freeRam, screenRes, drives
            );
        }
    }

    public static SystemInfoResponsePayload fromPacket(Packet packet) throws IOException {
        if (packet.getType() != PacketType.SYSTEM_INFO_RES) {
            throw new IllegalArgumentException("Loại gói tin không khớp SYSTEM_INFO_RES: " + packet.getType());
        }
        return fromBytes(packet.getPayload());
    }
}

