package com.rdp.client.host;

import com.rdp.common.model.DiskDriveInfo;
import com.rdp.common.model.SystemInfoResponsePayload;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

/**
 * Thu thập thông tin cấu hình phần cứng &amp; hệ điều hành thực tế trên máy HOST
 * khi nhận yêu cầu {@code SYSTEM_INFO_REQ} từ phía Controller.
 */
public final class HostSystemInfoCollector {

    private HostSystemInfoCollector() {
    }

    public static SystemInfoResponsePayload collectCurrentSystemInfo() {
        String hostname = "Unknown-PC";
        String localIp = "127.0.0.1";
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            hostname = localHost.getHostName();
            localIp = localHost.getHostAddress();
        } catch (Exception ignored) {
        }

        String userName = System.getProperty("user.name", "Unknown");
        String osName = System.getProperty("os.name", "Unknown OS");
        String osVersion = System.getProperty("os.version", "");
        String osArch = System.getProperty("os.arch", "");
        int cpuCores = Runtime.getRuntime().availableProcessors();

        long totalRam = Runtime.getRuntime().totalMemory();
        long freeRam = Runtime.getRuntime().freeMemory();
        try {
            OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
            if (osBean instanceof com.sun.management.OperatingSystemMXBean sunOsBean) {
                long physicalTotal = sunOsBean.getTotalMemorySize();
                long physicalFree = sunOsBean.getFreeMemorySize();
                if (physicalTotal > 0) {
                    totalRam = physicalTotal;
                    freeRam = physicalFree;
                }
            }
        } catch (Throwable ignored) {
        }

        String screenResolution = "Unknown";
        try {
            Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
            screenResolution = screenSize.width + " x " + screenSize.height + " px";
        } catch (Throwable ignored) {
        }

        List<DiskDriveInfo> drives = new ArrayList<>();
        try {
            File[] roots = File.listRoots();
            if (roots != null) {
                for (File root : roots) {
                    long totalSpace = root.getTotalSpace();
                    long freeSpace = root.getUsableSpace();
                    if (totalSpace > 0) {
                        drives.add(new DiskDriveInfo(root.getAbsolutePath(), totalSpace, freeSpace));
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        return new SystemInfoResponsePayload(
                hostname,
                localIp,
                userName,
                osName,
                osVersion,
                osArch,
                cpuCores,
                totalRam,
                freeRam,
                screenResolution,
                drives
        );
    }
}

