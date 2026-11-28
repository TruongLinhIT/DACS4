package com.rdp.client.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Quản lý lưu trữ và truy xuất danh sách Lịch sử ID Đối tác vừa kết nối gần đây (Recent Partner History).
 * Lưu tự động tại đường dẫn {@code ~/.rdp_recent_partners.txt}.
 */
public final class RecentPartnerStore {

    private static final int MAX_RECENT_COUNT = 6;
    private static final Path HISTORY_FILE_PATH = Paths.get(
            System.getProperty("user.home", "."),
            ".rdp_recent_partners.txt"
    );

    private RecentPartnerStore() {
    }

    /**
     * Đọc danh sách các ID đối tác (6 chữ số) đã kết nối gần đây theo thứ tự mới nhất lên đầu.
     */
    public static synchronized List<String> loadRecentPartnerIds() {
        if (!Files.exists(HISTORY_FILE_PATH)) {
            return Collections.emptyList();
        }
        try {
            List<String> lines = Files.readAllLines(HISTORY_FILE_PATH, StandardCharsets.UTF_8);
            List<String> validIds = new ArrayList<>();
            for (String line : lines) {
                String clean = line.replaceAll("\\s+", "");
                if (clean.matches("\\d{6}") && !validIds.contains(clean)) {
                    validIds.add(clean);
                    if (validIds.size() >= MAX_RECENT_COUNT) {
                        break;
                    }
                }
            }
            return validIds;
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    /**
     * Ghi nhận một ID đối tác vừa kết nối thành công vào đầu danh sách lịch sử.
     */
    public static synchronized List<String> recordPartnerConnection(String partnerId) {
        if (partnerId == null) {
            return loadRecentPartnerIds();
        }
        String cleanId = partnerId.replaceAll("\\s+", "");
        if (!cleanId.matches("\\d{6}")) {
            return loadRecentPartnerIds();
        }

        List<String> current = new ArrayList<>(loadRecentPartnerIds());
        current.remove(cleanId);
        current.add(0, cleanId);
        while (current.size() > MAX_RECENT_COUNT) {
            current.remove(current.size() - 1);
        }

        try {
            Files.write(HISTORY_FILE_PATH, current, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
        return current;
    }

    /**
     * Xóa toàn bộ lịch sử kết nối gần đây.
     */
    public static synchronized void clearHistory() {
        try {
            Files.deleteIfExists(HISTORY_FILE_PATH);
        } catch (IOException ignored) {
        }
    }
}

