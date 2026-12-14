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
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Thu thập thông tin cấu hình phần cứng &amp; hệ điều hành thực tế trên máy HOST
 * khi nhận yêu cầu {@code SYSTEM_INFO_REQ} từ phía Controller.
 * <p>
 * Tích hợp cơ chế bảo vệ chống treo (bounded timeout 1.5s) khi truy vấn DNS hoặc ổ đĩa mạng SMB bị ngắt kết nối.
 */
public final class HostSystemInfoCollector {

    private static final long PROBE_TIMEOUT_MS = 1500L;

    private HostSystemInfoCollector() {
    }

    public static SystemInfoResponsePayload collectCurrentSystemInfo() {
        String envHost = System.getenv("COMPUTERNAME");
        if (envHost == null || envHost.isBlank()) {
            envHost = System.getenv("HOSTNAME");
        }
        String hostname = (envHost != null && !envHost.isBlank()) ? envHost.trim() : "Unknown-PC";
        String localIp = "127.0.0.1";

        final String fallbackHostname = hostname;
        try {
            String[] netInfo = CompletableFuture.supplyAsync(() -> {
                String h = fallbackHostname;
                String ip = "127.0.0.1";
                try {
                    InetAddress localHost = InetAddress.getLocalHost();
                    ip = localHost.getHostAddress();
                    if ("Unknown-PC".equals(h)) {
                        h = localHost.getHostName();
                    }
                } catch (Throwable ignored) {
                }
                return new String[]{h, ip};
            }, r -> Thread.ofVirtual().name("rdp-netinfo-probe").start(r)).get(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            hostname = netInfo[0];
            localIp = netInfo[1];
        } catch (Throwable ignored) {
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

        List<DiskDriveInfo> drives = Collections.emptyList();
        try {
            drives = CompletableFuture.supplyAsync(() -> {
                List<DiskDriveInfo> result = new ArrayList<>();
                try {
                    File[] roots = File.listRoots();
                    if (roots != null) {
                        for (File root : roots) {
                            long totalSpace = root.getTotalSpace();
                            long freeSpace = root.getUsableSpace();
                            if (totalSpace > 0) {
                                result.add(new DiskDriveInfo(root.getAbsolutePath(), totalSpace, freeSpace));
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
                return result;
            }, r -> Thread.ofVirtual().name("rdp-disk-probe").start(r)).get(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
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
