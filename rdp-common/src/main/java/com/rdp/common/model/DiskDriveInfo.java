package com.rdp.common.model;

/**
 * Thông tin dung lượng của một phân vùng ổ đĩa (ví dụ C:\, D:\) trên máy Host.
 */
public class DiskDriveInfo {

    private final String drivePath;
    private final long totalBytes;
    private final long freeBytes;

    public DiskDriveInfo(String drivePath, long totalBytes, long freeBytes) {
        this.drivePath = (drivePath != null) ? drivePath : "";
        this.totalBytes = Math.max(0L, totalBytes);
        this.freeBytes = Math.max(0L, freeBytes);
    }

    public String getDrivePath() {
        return drivePath;
    }

    public long getTotalBytes() {
        return totalBytes;
    }

    public long getFreeBytes() {
        return freeBytes;
    }

    public long getUsedBytes() {
        return Math.max(0L, totalBytes - freeBytes);
    }

    public double getUsedRatio() {
        if (totalBytes <= 0) {
            return 0.0;
        }
        return Math.min(1.0, Math.max(0.0, (double) getUsedBytes() / totalBytes));
    }
}

