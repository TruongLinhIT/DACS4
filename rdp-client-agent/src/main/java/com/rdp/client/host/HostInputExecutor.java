package com.rdp.client.host;

import com.rdp.common.model.KeyActionType;
import com.rdp.common.model.KeyEventPayload;
import com.rdp.common.model.MouseActionType;
import com.rdp.common.model.MouseEventPayload;

import java.awt.AWTException;
import java.awt.Dimension;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bộ thực thi thao tác điều khiển Chuột và Bàn phím trên máy HOST (Máy bị điều khiển)
 * thông qua {@link java.awt.Robot}.
 * <p>
 * Tự động nhân tỷ lệ chuẩn hóa ({@code ratioX}, {@code ratioY} trong đoạn [0.0, 1.0])
 * với kích thước màn hình thực tế của máy Host để ánh xạ tọa độ chính xác tuyệt đối,
 * đồng thời theo dõi các phím đang nhấn để chống kẹt phím Modifier (Sticky Keys).
 */
public class HostInputExecutor {

    private static final int[] MODIFIER_KEYS = {
            KeyEvent.VK_CONTROL,
            KeyEvent.VK_SHIFT,
            KeyEvent.VK_ALT,
            KeyEvent.VK_WINDOWS,
            KeyEvent.VK_ALT_GRAPH
    };

    private static final long SHORTCUT_COOLDOWN_MS = 350L;

    private final Robot robot;
    private final Set<Integer> pressedKeys = ConcurrentHashMap.newKeySet();
    private final AtomicLong lastShortcutExecMs = new AtomicLong(0L);
    private final ExecutorService shortcutExecutor = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("host-shortcut-exec").factory());

    public HostInputExecutor() throws AWTException {
        this.robot = new Robot();
        this.robot.setAutoWaitForIdle(false);
        this.robot.setAutoDelay(0);
    }

    /**
     * Thực thi gói sự kiện chuột {@link MouseEventPayload} nhận từ phía Controller.
     */
    public void executeMouseEvent(MouseEventPayload event) {
        if (event == null) {
            return;
        }

        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int screenWidth = Math.max(1, screenSize.width);
        int screenHeight = Math.max(1, screenSize.height);

        int targetX = Math.min(screenWidth - 1, Math.max(0, Math.round(event.getRatioX() * (screenWidth - 1))));
        int targetY = Math.min(screenHeight - 1, Math.max(0, Math.round(event.getRatioY() * (screenHeight - 1))));

        MouseActionType action = event.getActionType();
        try {
            switch (action) {
                case MOVE -> robot.mouseMove(targetX, targetY);
                case PRESS -> {
                    robot.mouseMove(targetX, targetY);
                    int mask = toAwtMouseButtonMask(event.getButton());
                    if (mask != 0) {
                        robot.mousePress(mask);
                    }
                }
                case RELEASE -> {
                    robot.mouseMove(targetX, targetY);
                    int mask = toAwtMouseButtonMask(event.getButton());
                    if (mask != 0) {
                        robot.mouseRelease(mask);
                    }
                }
                case WHEEL -> {
                    robot.mouseMove(targetX, targetY);
                    if (event.getWheelAmt() != 0) {
                        robot.mouseWheel(event.getWheelAmt());
                    }
                }
            }
        } catch (Throwable ignored) {
            // Bỏ qua nếu nút chuột hoặc thao tác nằm ngoài phạm vi hỗ trợ của hệ điều hành
        }
    }

    /**
     * Thực thi gói sự kiện bàn phím {@link KeyEventPayload} nhận từ phía Controller.
     * Nếu nhận {@code keyCode == 0} với {@code RELEASE}, tự động nhả toàn bộ phím đang bị giữ để chống kẹt phím.
     */
    public void executeKeyEvent(KeyEventPayload event) {
        if (event == null) {
            return;
        }
        int keyCode = event.getKeyCode();
        if (keyCode == 0 && event.getActionType() == KeyActionType.RELEASE) {
            releaseAllPressedKeys();
            return;
        }
        if (keyCode < 0) {
            if (event.getActionType() == KeyActionType.PRESS) {
                executeSpecialShortcutAsync(keyCode);
            }
            return;
        }
        if (keyCode == 0) {
            return;
        }

        try {
            if (event.getActionType() == KeyActionType.PRESS) {
                pressedKeys.add(keyCode);
                robot.keyPress(keyCode);
            } else if (event.getActionType() == KeyActionType.RELEASE) {
                pressedKeys.remove(keyCode);
                robot.keyRelease(keyCode);
            }
        } catch (IllegalArgumentException ignored) {
            pressedKeys.remove(keyCode);
        }
    }

    /**
     * Thực thi tổ hợp phím tắt hệ thống trực tiếp trên máy Host tuần tự trên một Virtual Thread riêng
     * kèm giới hạn tối thiểu 350ms giữa 2 lần gọi để tránh spam chồng chéo phím hoặc mở hàng loạt tiến trình Windows.
     */
    private void executeSpecialShortcutAsync(int shortcutCode) {
        long now = System.currentTimeMillis();
        long prev = lastShortcutExecMs.get();
        if (now - prev < SHORTCUT_COOLDOWN_MS || !lastShortcutExecMs.compareAndSet(prev, now)) {
            return;
        }
        if (shortcutExecutor.isShutdown()) {
            return;
        }
        try {
            shortcutExecutor.submit(() -> {
                boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
                try {
                    switch (shortcutCode) {
                        case KeyEventPayload.SHORTCUT_WIN_D -> {
                            if (isWindows) {
                                new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
                                        "(New-Object -ComObject Shell.Application).ToggleDesktop()")
                                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                                        .start();
                            } else {
                                pressComboWithDelay(60, KeyEvent.VK_WINDOWS, KeyEvent.VK_D);
                            }
                        }
                        case KeyEventPayload.SHORTCUT_TASK_MANAGER -> {
                            if (isWindows) {
                                new ProcessBuilder("taskmgr.exe")
                                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                                        .start();
                            } else {
                                pressComboWithDelay(60, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_ESCAPE);
                            }
                        }
                        case KeyEventPayload.SHORTCUT_WIN_E -> {
                            if (isWindows) {
                                new ProcessBuilder("explorer.exe")
                                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                                        .start();
                            } else {
                                pressComboWithDelay(60, KeyEvent.VK_WINDOWS, KeyEvent.VK_E);
                            }
                        }
                        case KeyEventPayload.SHORTCUT_WIN_R -> {
                            if (isWindows) {
                                new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
                                        "(New-Object -ComObject Shell.Application).FileRun()")
                                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                                        .start();
                            } else {
                                pressComboWithDelay(60, KeyEvent.VK_WINDOWS, KeyEvent.VK_R);
                            }
                        }
                        case KeyEventPayload.SHORTCUT_ALT_TAB ->
                                pressComboWithDelay(70, KeyEvent.VK_ALT, KeyEvent.VK_TAB);
                        case KeyEventPayload.SHORTCUT_ALT_F4 ->
                                pressComboWithDelay(55, KeyEvent.VK_ALT, KeyEvent.VK_F4);
                        default -> {
                        }
                    }
                } catch (Exception ex) {
                    System.err.println("[HostInputExecutor] Lỗi thực thi phím tắt (" + shortcutCode + "): " + ex.getMessage());
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    private void pressComboWithDelay(long holdMs, int... keys) {
        if (keys == null || keys.length == 0) {
            return;
        }
        int pressedCount = 0;
        try {
            for (int k : keys) {
                robot.keyPress(k);
                pressedCount++;
                Thread.sleep(35L);
            }
            Thread.sleep(holdMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IllegalArgumentException ignored) {
        } finally {
            // Luôn nhả toàn bộ phím đã nhấn kể cả khi bị ngắt luồng giữa chừng (chống kẹt phím Alt/Ctrl/Win)
            for (int i = pressedCount - 1; i >= 0; i--) {
                try {
                    robot.keyRelease(keys[i]);
                    Thread.sleep(20L);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    robot.keyRelease(keys[i]);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /**
     * Nhả toàn bộ các phím đang được giữ và các phím bổ trợ (Ctrl, Shift, Alt, Windows)
     * nhằm ngăn chặn tuyệt đối lỗi kẹt phím (Sticky Keys) khi mất focus hoặc kết thúc phiên.
     */
    public void releaseAllPressedKeys() {
        for (Integer code : pressedKeys) {
            try {
                robot.keyRelease(code);
            } catch (Throwable ignored) {
            }
        }
        pressedKeys.clear();

        for (int mod : MODIFIER_KEYS) {
            try {
                robot.keyRelease(mod);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Dừng bộ thực thi phím tắt khi ứng dụng Client tắt hoàn toàn.
     */
    public void shutdown() {
        shortcutExecutor.shutdownNow();
    }

    /**
     * Chuyển đổi mã nút chuột (1: Trái, 2: Giữa, 3: Phải) sang mặt nạ bit của {@link InputEvent}.
     */
    private static int toAwtMouseButtonMask(int button) {
        return switch (button) {
            case 1 -> InputEvent.BUTTON1_DOWN_MASK;
            case 2 -> InputEvent.BUTTON2_DOWN_MASK;
            case 3 -> InputEvent.BUTTON3_DOWN_MASK;
            default -> 0;
        };
    }
}
