package com.rdp.client.host;

import com.rdp.client.network.RelayNetworkClient;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.plugins.jpeg.JPEGImageWriteParam;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.AWTException;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Luồng chụp màn hình liên tục trên Background Thread khi máy đóng vai trò HOST (Máy bị điều khiển).
 * <p>
 * Sử dụng {@link Robot} để chụp toàn bộ màn hình chính, nén sang định dạng JPEG bằng
 * {@link ImageWriter} và {@link JPEGImageWriteParam} với hệ số chất lượng {@code 0.6f},
 * sau đó đóng gói vào gói tin {@code SCREEN_FRAME} gửi qua Relay Server.
 */
public class ScreenCaptureTask implements Runnable {

    /**
     * Chất lượng nén ảnh JPEG theo yêu cầu kỹ thuật (0.6f).
     */
    public static final float JPEG_QUALITY = 0.6f;

    /**
     * Tốc độ khung hình mục tiêu (~18 FPS -> ~55ms/frame) giúp hình ảnh mượt và tiết kiệm băng thông.
     */
    private static final long TARGET_FRAME_INTERVAL_MS = 55L;

    private final RelayNetworkClient networkClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Thread workerThread;

    public ScreenCaptureTask(RelayNetworkClient networkClient) {
        this.networkClient = networkClient;
    }

    /**
     * Bắt đầu luồng chụp màn hình chạy ngầm.
     */
    public synchronized void start() {
        if (running.compareAndSet(false, true)) {
            workerThread = Thread.ofPlatform()
                    .daemon(true)
                    .name("host-screen-capture-thread")
                    .start(this);
        }
    }

    /**
     * Dừng luồng chụp màn hình ngay lập tức.
     */
    public synchronized void stop() {
        if (running.compareAndSet(true, false)) {
            if (workerThread != null) {
                workerThread.interrupt();
                workerThread = null;
            }
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void run() {
        Robot robot;
        try {
            robot = new Robot();
        } catch (AWTException e) {
            System.err.println("[ScreenCaptureTask] Lỗi khởi tạo Robot: " + e.getMessage());
            running.set(false);
            return;
        }

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            writers = ImageIO.getImageWritersByFormatName("jpeg");
        }
        if (!writers.hasNext()) {
            System.err.println("[ScreenCaptureTask] Không tìm thấy ImageWriter cho định dạng JPEG");
            running.set(false);
            return;
        }
        ImageWriter jpegWriter = writers.next();
        ImageWriteParam jpegParams = jpegWriter.getDefaultWriteParam();
        if (jpegParams.canWriteCompressed()) {
            jpegParams.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            jpegParams.setCompressionQuality(JPEG_QUALITY);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream(256 * 1024);

        try {
            while (running.get() && !Thread.currentThread().isInterrupted() && networkClient.isInActiveSession()) {
                long frameStart = System.currentTimeMillis();

                try {
                    // Lấy kích thước màn hình hiện tại
                    Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
                    Rectangle captureRect = new Rectangle(0, 0, screenSize.width, screenSize.height);

                    // 1. Chụp màn hình bằng java.awt.Robot
                    BufferedImage screenshot = robot.createScreenCapture(captureRect);

                    // 2. Đảm bảo ảnh là chuẩn TYPE_INT_RGB (loại bỏ kênh Alpha để JPEG nén ổn định 100%)
                    BufferedImage rgbImage = screenshot;
                    if (screenshot.getType() != BufferedImage.TYPE_INT_RGB) {
                        rgbImage = new BufferedImage(screenshot.getWidth(), screenshot.getHeight(), BufferedImage.TYPE_INT_RGB);
                        java.awt.Graphics2D g = rgbImage.createGraphics();
                        g.drawImage(screenshot, 0, 0, null);
                        g.dispose();
                    }

                    // 3. Nén ảnh sang mảng byte JPEG
                    baos.reset();
                    try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
                        jpegWriter.setOutput(ios);
                        jpegWriter.write(null, new IIOImage(rgbImage, null, null), jpegParams);
                        ios.flush();
                    }

                    byte[] jpegBytes = baos.toByteArray();

                    // 4. Gửi gói SCREEN_FRAME qua Relay Server
                    if (running.get() && jpegBytes.length > 0) {
                        networkClient.sendScreenFrameSynchronously(jpegBytes);
                    }
                } catch (Throwable t) {
                    System.err.println("[ScreenCaptureTask] Cảnh báo lỗi nén/gửi khung hình: " + t.getMessage());
                }

                // 5. Điều tiết nhịp độ khung hình (~18-20 FPS)
                long elapsed = System.currentTimeMillis() - frameStart;
                long sleepMs = TARGET_FRAME_INTERVAL_MS - elapsed;
                if (sleepMs > 2) {
                    Thread.sleep(sleepMs);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            try {
                jpegWriter.dispose();
            } catch (Exception ignored) {
            }
            running.set(false);
        }
    }
}

