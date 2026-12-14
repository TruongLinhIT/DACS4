package com.rdp.client.util;

import com.rdp.common.protocol.ProtocolConstants;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Quản lý danh sách các địa chỉ Relay Server mẫu (Cloud VPS, Localhost, IP LAN tự dò)
 * và lưu lịch sử các Server tùy chỉnh gần đây tại {@code ~/.rdp_recent_servers.txt}.
 */
public final class ServerPresetStore {

    public static final String CLOUD_VPS_HOST = "180.93.196.133";
    public static final int DEFAULT_PORT = ProtocolConstants.DEFAULT_SERVER_PORT;

    private static final int MAX_RECENT_SERVERS = 6;
    private static final Path HISTORY_FILE_PATH = Paths.get(
            System.getProperty("user.home", "."),
            ".rdp_recent_servers.txt"
    );

    public record ServerEntry(String label, String host, int port) {
        public String endpoint() {
            return host + ":" + port;
        }
    }

    private ServerPresetStore() {
    }

    /**
     * Xây dựng danh sách Server chọn nhanh (Cloud VPS, Localhost, IPv4 LAN máy này).
     */
    public static List<ServerEntry> getBuiltInPresets() {
        List<ServerEntry> presets = new ArrayList<>();
        presets.add(new ServerEntry("Cloud VPS (" + CLOUD_VPS_HOST + ":" + DEFAULT_PORT + ")", CLOUD_VPS_HOST, DEFAULT_PORT));
        presets.add(new ServerEntry("Localhost (127.0.0.1:" + DEFAULT_PORT + ")", "127.0.0.1", DEFAULT_PORT));
        String lanIp = detectLocalLanIpv4();
        if (lanIp != null && !lanIp.isBlank() && !lanIp.equals("127.0.0.1") && !lanIp.equals(CLOUD_VPS_HOST)) {
            presets.add(new ServerEntry("LAN máy này (" + lanIp + ":" + DEFAULT_PORT + ")", lanIp, DEFAULT_PORT));
        }
        return presets;
    }

    /**
     * Đọc danh sách các Server tùy chỉnh đã kết nối thành công gần đây (mới nhất lên đầu).
     */
    public static synchronized List<ServerEntry> loadRecentCustomServers() {
        if (!Files.exists(HISTORY_FILE_PATH)) {
            return Collections.emptyList();
        }
        Set<String> builtInEndpoints = new LinkedHashSet<>();
        for (ServerEntry entry : getBuiltInPresets()) {
            builtInEndpoints.add(entry.endpoint());
        }

        List<ServerEntry> result = new ArrayList<>();
        try {
            List<String> lines = Files.readAllLines(HISTORY_FILE_PATH, StandardCharsets.UTF_8);
            for (String line : lines) {
                ServerEntry parsed = parseEndpoint(line);
                if (parsed != null && !builtInEndpoints.contains(parsed.endpoint())) {
                    boolean duplicate = result.stream().anyMatch(e -> e.endpoint().equals(parsed.endpoint()));
                    if (!duplicate) {
                        result.add(parsed);
                        if (result.size() >= MAX_RECENT_SERVERS) {
                            break;
                        }
                    }
                }
            }
        } catch (IOException ignored) {
            return Collections.emptyList();
        }
        return result;
    }

    /**
     * Ghi nhận một Server tùy chỉnh vừa kết nối thành công (bỏ qua nếu đã là preset dựng sẵn).
     */
    public static synchronized void recordServerConnection(String host, int port) {
        if (host == null || host.isBlank() || port < 1 || port > 65535) {
            return;
        }
        String cleanHost = host.trim();
        String endpoint = cleanHost + ":" + port;
        for (ServerEntry preset : getBuiltInPresets()) {
            if (preset.endpoint().equals(endpoint)) {
                return;
            }
        }

        List<String> updated = new ArrayList<>();
        updated.add(endpoint);
        for (ServerEntry existing : loadRecentCustomServers()) {
            if (!existing.endpoint().equals(endpoint)) {
                updated.add(existing.endpoint());
            }
            if (updated.size() >= MAX_RECENT_SERVERS) {
                break;
            }
        }

        try {
            Files.write(HISTORY_FILE_PATH, updated, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    /**
     * Phân tích chuỗi {@code host} hoặc {@code host:port} thành {@link ServerEntry}.
     */
    public static ServerEntry parseEndpoint(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String host = trimmed;
        int port = DEFAULT_PORT;
        int lastColon = trimmed.lastIndexOf(':');
        if (lastColon > 0 && trimmed.indexOf(':') == lastColon) {
            String hostPart = trimmed.substring(0, lastColon).trim();
            String portPart = trimmed.substring(lastColon + 1).trim();
            if (hostPart.isEmpty()) {
                return null;
            }
            try {
                int parsedPort = Integer.parseInt(portPart);
                if (parsedPort < 1 || parsedPort > 65535) {
                    return null;
                }
                host = hostPart;
                port = parsedPort;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new ServerEntry(host + ":" + port, host, port);
    }

    /**
     * Tự động dò địa chỉ IPv4 LAN thực đang hoạt động trên máy hiện tại (ưu tiên dải 192.168/10/172.16-31).
     */
    public static String detectLocalLanIpv4() {
        String fallback = null;
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface nif = interfaces.nextElement();
                if (!nif.isUp() || nif.isLoopback() || nif.isVirtual()) {
                    continue;
                }
                String display = (nif.getDisplayName() != null ? nif.getDisplayName().toLowerCase() : "");
                if (display.contains("virtual") || display.contains("vmware") || display.contains("hyper-v")
                        || display.contains("vbox") || display.contains("loopback") || display.contains("wsl")) {
                    continue;
                }
                Enumeration<InetAddress> addresses = nif.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address ipv4 && !ipv4.isLoopbackAddress() && !ipv4.isLinkLocalAddress()) {
                        String ip = ipv4.getHostAddress();
                        if (ipv4.isSiteLocalAddress()) {
                            return ip;
                        }
                        if (fallback == null) {
                            fallback = ip;
                        }
                    }
                }
            }
        } catch (SocketException ignored) {
        }
        return fallback;
    }
}
