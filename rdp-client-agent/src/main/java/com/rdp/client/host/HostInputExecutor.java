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
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Bộ thực thi thao tác điều khiển Chuột và Bàn phím độ trễ thấp trên máy HOST ({@link java.awt.Robot}).
 * <p>
 * Thiết kế chống đơ chuột trên mạng 4G / Ping cao:
 * <ul>
 *   <li>Chạy trên một luồng thực thi ưu tiên cao riêng biệt ({@code host-input-dispatcher}),
 *       tách rời hoàn toàn khỏi luồng đọc Socket TCP để không bao giờ làm nghẽn kênh mạng.</li>
 *   <li><b>Gộp sự kiện di chuột (Latest-Move Coalescing)</b>: Nếu mạng 4G dồn 20 gói {@code MOVE} đến cùng lúc,
 *       tự động bỏ qua 19 tọa độ cũ và nhảy thẳng con trỏ tới vị trí mới nhất tức thời.</li>
 *   <li>Các sự kiện Click ({@code PRESS}/{@code RELEASE}), Cuộn chuột ({@code WHEEL}) và Bàn phím ({@code KEY_EVENT})
 *       luôn được đảm bảo thực thi đúng thứ tự FIFO ngay tại tọa độ chuột mới nhất.</li>
 * </ul>
 */
public class HostInputExecutor {

    private static final int[] MODIFIER_KEYS = {
            KeyEvent.VK_CONTROL,
            KeyEvent.VK_SHIFT,
            KeyEvent.VK_ALT,
            KeyEvent.VK_WINDOWS,
            KeyEvent.VK_ALT_GRAPH
    };

    private final Robot robot;
    private final Object robotLock = new Object();
    private final Object wakeMonitor = new Object();
    private final Set<Integer> pressedKeys = ConcurrentHashMap.newKeySet();

    private final AtomicReference<MouseEventPayload> pendingLatestMove = new AtomicReference<>();
    private final ConcurrentLinkedQueue<Runnable> discreteInputQueue = new ConcurrentLinkedQueue<>();

    public HostInputExecutor() throws AWTException {
        this.robot = new Robot();
        this.robot.setAutoWaitForIdle(false);
        this.robot.setAutoDelay(0);

        Thread dispatcher = Thread.ofPlatform()
                .daemon(true)
                .priority(Thread.MAX_PRIORITY)
                .name("host-input-dispatcher")
                .start(this::inputDispatchLoop);
    }

    private void inputDispatchLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            Runnable discreteTask;
            boolean didWork = false;

            while ((discreteTask = discreteInputQueue.poll()) != null) {
                // Trước khi click/cuộn/gõ phím, luôn áp dụng tọa độ di chuột mới nhất đang chờ (nếu có)
                MouseEventPayload moveBeforeClick = pendingLatestMove.getAndSet(null);
                if (moveBeforeClick != null) {
                    applyMouseImmediate(moveBeforeClick);
                }
                try {
                    discreteTask.run();
                } catch (Throwable ignored) {
                }
                didWork = true;
            }

            MouseEventPayload latestMove = pendingLatestMove.getAndSet(null);
            if (latestMove != null) {
                applyMouseImmediate(latestMove);
                didWork = true;
            }

            if (!didWork) {
                synchronized (wakeMonitor) {
                    if (discreteInputQueue.isEmpty() && pendingLatestMove.get() == null) {
                        try {
                            wakeMonitor.wait(50L);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            }
        }
    }

    private void signalDispatcher() {
        synchronized (wakeMonitor) {
            wakeMonitor.notify();
        }
    }

    /**
     * Đưa gói sự kiện chuột {@link MouseEventPayload} vào bộ điều phối không chặn (Non-blocking).
     */
    public void executeMouseEvent(MouseEventPayload event) {
        if (event == null) {
            return;
        }
        if (event.getActionType() == MouseActionType.MOVE) {
            pendingLatestMove.set(event);
            signalDispatcher();
        } else {
            discreteInputQueue.offer(() -> applyMouseImmediate(event));
            signalDispatcher();
        }
    }

    private void applyMouseImmediate(MouseEventPayload event) {
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int screenWidth = Math.max(1, screenSize.width);
        int screenHeight = Math.max(1, screenSize.height);

        int targetX = Math.min(screenWidth - 1, Math.max(0, Math.round(event.getRatioX() * (screenWidth - 1))));
        int targetY = Math.min(screenHeight - 1, Math.max(0, Math.round(event.getRatioY() * (screenHeight - 1))));

        MouseActionType action = event.getActionType();
        synchronized (robotLock) {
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
            }
        }
    }

    /**
     * Đưa gói sự kiện bàn phím {@link KeyEventPayload} vào hàng đợi FIFO ưu tiên cao.
     */
    public void executeKeyEvent(KeyEventPayload event) {
        if (event == null) {
            return;
        }
        discreteInputQueue.offer(() -> applyKeyImmediate(event));
        signalDispatcher();
    }

    private void applyKeyImmediate(KeyEventPayload event) {
        int keyCode = event.getKeyCode();
        if (keyCode == 0 && event.getActionType() == KeyActionType.RELEASE) {
            releaseAllPressedKeysImmediate();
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

        synchronized (robotLock) {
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
    }

    /**
     * Thực thi tổ hợp phím tắt hệ thống trực tiếp trên máy Host (trên Virtual Thread riêng).
     */
    private void executeSpecialShortcutAsync(int shortcutCode) {
        Thread.ofVirtual().name("host-shortcut-exec").start(() -> {
            boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
            try {
                switch (shortcutCode) {
                    case KeyEventPayload.SHORTCUT_WIN_D -> {
                        if (isWindows) {
                            new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
                                    "(New-Object -ComObject Shell.Application).ToggleDesktop()").start();
                        } else {
                            pressComboWithDelay(60, KeyEvent.VK_WINDOWS, KeyEvent.VK_D);
                        }
                    }
                    case KeyEventPayload.SHORTCUT_TASK_MANAGER -> {
                        if (isWindows) {
                            new ProcessBuilder("taskmgr.exe").start();
                        } else {
                            pressComboWithDelay(60, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_ESCAPE);
                        }
                    }
                    case KeyEventPayload.SHORTCUT_WIN_E -> {
                        if (isWindows) {
                            new ProcessBuilder("explorer.exe").start();
                        } else {
                            pressComboWithDelay(60, KeyEvent.VK_WINDOWS, KeyEvent.VK_E);
                        }
                    }
                    case KeyEventPayload.SHORTCUT_WIN_R -> {
                        if (isWindows) {
                            new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
                                    "(New-Object -ComObject Shell.Application).FileRun()").start();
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
            } catch (Exception ignored) {
            }
        });
    }

    private void pressComboWithDelay(long holdMs, int... keys) {
        if (keys == null || keys.length == 0) {
            return;
        }
        try {
            for (int k : keys) {
                synchronized (robotLock) {
                    robot.keyPress(k);
                }
                Thread.sleep(35L);
            }
            Thread.sleep(holdMs);
            for (int i = keys.length - 1; i >= 0; i--) {
                synchronized (robotLock) {
                    robot.keyRelease(keys[i]);
                }
                Thread.sleep(25L);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IllegalArgumentException ignored) {
        }
    }

    /**
     * Xóa các thao tác chuột/phím tồn đọng và nhả toàn bộ phím đang giữ để chống kẹt phím (Sticky Keys).
     */
    public void releaseAllPressedKeys() {
        pendingLatestMove.set(null);
        discreteInputQueue.clear();
        releaseAllPressedKeysImmediate();
    }

    private void releaseAllPressedKeysImmediate() {
        synchronized (robotLock) {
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
    }

    private static int toAwtMouseButtonMask(int button) {
        return switch (button) {
            case 1 -> InputEvent.BUTTON1_DOWN_MASK;
            case 2 -> InputEvent.BUTTON2_DOWN_MASK;
            case 3 -> InputEvent.BUTTON3_DOWN_MASK;
            default -> 0;
        };
    }
}
