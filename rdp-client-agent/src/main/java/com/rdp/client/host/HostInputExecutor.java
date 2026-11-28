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

/**
 * Bộ thực thi thao tác điều khiển Chuột và Bàn phím trên máy HOST (Máy bị điều khiển)
 * thông qua {@link java.awt.Robot}.
 * <p>
 * Tự động nhân tỷ lệ chuẩn hóa ({@code ratioX}, {@code ratioY} trong đoạn [0.0, 1.0])
 * với kích thước màn hình thực tế của máy Host để ánh xạ tọa độ chính xác tuyệt đối.
 */
public class HostInputExecutor {

    private final Robot robot;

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
     */
    public void executeKeyEvent(KeyEventPayload event) {
        if (event == null) {
            return;
        }
        int keyCode = event.getKeyCode();
        if (keyCode <= 0) {
            return;
        }

        try {
            if (event.getActionType() == KeyActionType.PRESS) {
                robot.keyPress(keyCode);
            } else if (event.getActionType() == KeyActionType.RELEASE) {
                robot.keyRelease(keyCode);
            }
        } catch (IllegalArgumentException ignored) {
            // Bỏ qua nếu keyCode không được hệ điều hành hiện tại hỗ trợ trong AWT Robot
        }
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

