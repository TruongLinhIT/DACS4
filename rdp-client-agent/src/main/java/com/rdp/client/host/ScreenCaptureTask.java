package com.rdp.client.host;

import com.rdp.client.network.RelayNetworkClient;
import com.rdp.common.model.StreamConfigPayload;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.AWTException;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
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
 * Các tối ưu hóa mạng &amp; hiển thị tích hợp:
 * <ul>
 *   <li><b>Bỏ qua khung hình tĩnh (Idle Frame Skipping)</b>: Lấy mẫu lưới điểm ảnh tính mã băm nhanh 64-bit;
 *       nếu màn hình và con trỏ chuột không thay đổi, bỏ qua nén và gửi để giảm băng thông về {@code 0 KB/s}.</li>
 *   <li><b>Cấu hình chất lượng động ({@code STREAM_CONFIG})</b>: Hỗ trợ chuyển tức thời giữa Sắc nét (0.85f),
 *       Cân bằng (0.60f) và Mượt / Tiết kiệm (0.35f + Scale 75%).</li>
 *   <li><b>Vẽ con trỏ chuột từ xa</b>: Vẽ trực tiếp hình con trỏ chuột của máy Host lên khung hình trước khi nén JPEG.</li>
 * </ul>
 */
public class ScreenCaptureTask implements Runnable {

    /**
     * Chất lượng nén ảnh JPEG mặc định theo yêu cầu kỹ thuật (0.6f).
     */
    public static final float DEFAULT_JPEG_QUALITY = 0.6f;

    /**
     * Chu kỳ chụp mặc định (~15 FPS -> ~65ms/frame) giúp hình ảnh mượt mà mà không làm nghẽn mạng LAN/4G/VPS.
     */
    private static final long DEFAULT_FRAME_INTERVAL_MS = 65L;

    /**
     * Khoảng nghỉ tối thiểu giữa 2 khung hình liên tiếp để nhả khóa ghi Socket cho Chuột/Phím/Ping/Chat.
     */
    private static final long MIN_FRAME_BREATHER_MS = 10L;

    /**
     * Bước nhảy lấy mẫu điểm ảnh (pixel stride) để phát hiện thay đổi khung hình siêu nhanh (&lt; 0.5ms).
     */
    private static final int HASH_SAMPLE_STRIDE = 10;

    /**
     * Chu kỳ tự gửi lại khung hình làm tươi (Keyframe Heartbeat) khi màn hình đứng yên
     * hoặc sau khi mạng tạm gián đoạn để Controller không bao giờ bị kẹt ở khung hình cũ.
     */
    private static final long PERIODIC_KEYFRAME_REFRESH_MS = 2000L;

    /**
     * Số lần chờ liên tiếp tối đa trước khi cưỡng chế đánh thức luồng gửi khung hình (~1.5 giây).
     */
    private static final int MAX_CONSECUTIVE_IN_FLIGHT_SKIPS = 60;

    private final RelayNetworkClient networkClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean forceNextFrame = new AtomicBoolean(true);
    private volatile Thread workerThread;

    // Cấu hình luồng có thể thay đổi động theo gói STREAM_CONFIG từ Controller
    private volatile float jpegQuality = DEFAULT_JPEG_QUALITY;
    private volatile float scaleFactor = 1.0f;
    private volatile long targetFrameIntervalMs = DEFAULT_FRAME_INTERVAL_MS;
    private volatile boolean showRemoteCursor = true;

    public ScreenCaptureTask(RelayNetworkClient networkClient) {
        this.networkClient = networkClient;
    }

    /**
     * Cập nhật cấu hình chất lượng luồng màn hình theo yêu cầu từ Controller và buộc gửi ngay khung hình mới.
     */
    public void updateStreamConfig(StreamConfigPayload config) {
        if (config == null) {
            return;
        }
        this.jpegQuality = config.getJpegQuality();
        this.scaleFactor = config.getScaleFactor();
        this.targetFrameIntervalMs = Math.max(33L, 1000L / Math.max(5, config.getTargetFps()));
        this.showRemoteCursor = config.isShowRemoteCursor();
        this.forceNextFrame.set(true);
    }

    /**
     * Bắt đầu luồng chụp màn hình chạy ngầm với cấu hình mặc định.
     * Tạo mới luồng an toàn ngay cả khi luồng của phiên trước đó vừa được gọi {@link #stop()} và chưa thoát kịp.
     */
    public synchronized void start() {
        if (running.get() && workerThread != null && workerThread.isAlive()) {
            // Dừng quyền sở hữu của luồng cũ để nó không ghi đè cờ running của phiên mới
            workerThread.interrupt();
        }
        this.jpegQuality = DEFAULT_JPEG_QUALITY;
        this.scaleFactor = 1.0f;
        this.targetFrameIntervalMs = DEFAULT_FRAME_INTERVAL_MS;
        this.showRemoteCursor = true;
        this.forceNextFrame.set(true);
        running.set(true);

        Thread newThread = Thread.ofPlatform()
                .daemon(true)
                .name("host-screen-capture-thread")
                .unstarted(this);
        this.workerThread = newThread;
        newThread.start();
    }

    /**
     * Dừng luồng chụp màn hình ngay lập tức.
     */
    public synchronized void stop() {
        running.set(false);
        Thread t = workerThread;
        workerThread = null;
        if (t != null) {
            t.interrupt();
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void run() {
        final Thread thisThread = Thread.currentThread();
        Robot robot;
        try {
            robot = new Robot();
        } catch (Throwable e) {
            System.err.println("[ScreenCaptureTask] Lỗi khởi tạo Robot: " + e.getMessage());
            clearIfCurrentThread(thisThread);
            return;
        }

        ImageWriter jpegWriter = createJpegWriter(this.jpegQuality);
        if (jpegWriter == null) {
            System.err.println("[ScreenCaptureTask] Không tìm thấy ImageWriter cho định dạng JPEG");
            clearIfCurrentThread(thisThread);
            return;
        }
        ImageWriteParam jpegParams = buildJpegWriteParam(jpegWriter, this.jpegQuality);

        ByteArrayOutputStream baos = new ByteArrayOutputStream(256 * 1024);
        long lastFrameHash = 0L;
        long lastSentFrameTimeMs = 0L;
        long lastErrorLogMs = 0L;
        int consecutiveInFlightSkips = 0;
        boolean hasSentAnyFrame = false;

        try {
            while (running.get() && this.workerThread == thisThread
                    && !Thread.currentThread().isInterrupted()
                    && networkClient.isConnected() && networkClient.isInActiveSession()) {
                long frameStart = System.currentTimeMillis();
                long extraBackoffMs = 0L;

                // Nếu khung hình trước vẫn đang được đẩy xuống Socket, tạm nhường 25ms.
                // Nếu chờ liên tiếp quá ~1.5s thì cưỡng chế đánh thức luồng gửi và chụp khung mới nhất đè lên.
                if (networkClient.isScreenFrameSendInFlight()) {
                    consecutiveInFlightSkips++;
                    if (consecutiveInFlightSkips < MAX_CONSECUTIVE_IN_FLIGHT_SKIPS) {
                        Thread.sleep(25L);
                        continue;
                    }
                    networkClient.wakeOutgoingScreenFrameWorker();
                    consecutiveInFlightSkips = 0;
                } else {
                    consecutiveInFlightSkips = 0;
                }

                try {
                    float requestedQuality = this.jpegQuality;
                    float requestedScale = this.scaleFactor;
                    boolean drawCursor = this.showRemoteCursor;

                    // Tự điều chỉnh chất lượng nhẹ (Adaptive Quality Backoff) khi mạng chậm/VPS có độ trễ lớn
                    // để tránh bão hòa băng thông khiến FPS rớt về 0; tự khôi phục về chất lượng gốc ngay khi mạng thoáng.
                    long lastSendMs = networkClient.getLastScreenSendDurationMs();
                    float currentQuality = requestedQuality;
                    float currentScale = requestedScale;
                    if (lastSendMs > 320L) {
                        currentQuality = Math.min(requestedQuality, 0.35f);
                        currentScale = Math.min(requestedScale, 0.75f);
                        extraBackoffMs = Math.min(200L, lastSendMs / 3L);
                    } else if (lastSendMs > 180L) {
                        currentQuality = Math.min(requestedQuality, 0.45f);
                        currentScale = Math.min(requestedScale, 0.85f);
                        extraBackoffMs = 40L;
                    }

                    // 1. Chụp toàn bộ màn hình chính bằng java.awt.Robot
                    Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
                    Rectangle captureRect = new Rectangle(0, 0, screenSize.width, screenSize.height);
                    BufferedImage screenshot = robot.createScreenCapture(captureRect);

                    // Lấy tọa độ con trỏ chuột phần cứng hiện tại của máy Host
                    Point cursorLoc = getCursorLocationSafely();
                    int cursorX = (cursorLoc != null) ? cursorLoc.x : -1;
                    int cursorY = (cursorLoc != null) ? cursorLoc.y : -1;

                    // 2. Bỏ qua khung hình tĩnh (Idle Frame Skipping), kết hợp làm tươi Keyframe định kỳ mỗi 2 giây
                    long currentHash = computeFastFrameHash(screenshot, drawCursor ? cursorX : -1, drawCursor ? cursorY : -1);
                    boolean periodicRefreshDue = hasSentAnyFrame
                            && (frameStart - lastSentFrameTimeMs >= PERIODIC_KEYFRAME_REFRESH_MS);
                    boolean mustSend = !hasSentAnyFrame || forceNextFrame.getAndSet(false) || periodicRefreshDue;
                    if (!mustSend && currentHash == lastFrameHash) {
                        sleepRemaining(frameStart, this.targetFrameIntervalMs, 0L);
                        continue;
                    }

                    // 3. Chuyển sang TYPE_INT_RGB (loại bỏ kênh Alpha) + Thu nhỏ độ phân giải nếu ở chế độ Tiết kiệm
                    int targetW = Math.max(320, Math.round(screenshot.getWidth() * currentScale));
                    int targetH = Math.max(180, Math.round(screenshot.getHeight() * currentScale));
                    BufferedImage rgbImage;
                    if (currentScale < 0.99f || screenshot.getType() != BufferedImage.TYPE_INT_RGB || drawCursor) {
                        rgbImage = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
                        Graphics2D g = rgbImage.createGraphics();
                        if (currentScale < 0.99f) {
                            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                            g.drawImage(screenshot, 0, 0, targetW, targetH, null);
                        } else {
                            g.drawImage(screenshot, 0, 0, null);
                        }
                        if (drawCursor && cursorX >= 0 && cursorY >= 0) {
                            int scaledX = Math.round(cursorX * currentScale);
                            int scaledY = Math.round(cursorY * currentScale);
                            drawRemoteCursor(g, scaledX, scaledY);
                        }
                        g.dispose();
                    } else {
                        rgbImage = screenshot;
                    }

                    // 4. Nén ảnh sang mảng byte JPEG theo chất lượng động hiện tại
                    if (jpegParams.canWriteCompressed()) {
                        jpegParams.setCompressionQuality(currentQuality);
                    }
                    baos.reset();
                    try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
                        jpegWriter.setOutput(ios);
                        jpegWriter.write(null, new IIOImage(rgbImage, null, null), jpegParams);
                        ios.flush();
                    } finally {
                        try {
                            jpegWriter.setOutput(null);
                        } catch (Exception ignored) {
                        }
                    }

                    byte[] jpegBytes = baos.toByteArray();

                    // 5. Đưa gói SCREEN_FRAME vào luồng gửi bất đồng bộ (chỉ cập nhật hash nếu gửi vào khe thành công)
                    if (running.get() && this.workerThread == thisThread && jpegBytes.length > 0) {
                        boolean firstFrame = !hasSentAnyFrame;
                        if (networkClient.submitScreenFrame(jpegBytes)) {
                            lastFrameHash = currentHash;
                            lastSentFrameTimeMs = System.currentTimeMillis();
                            hasSentAnyFrame = true;
                            if (firstFrame) {
                                System.out.printf("[ScreenCaptureTask] Đã gửi khung hình đầu tiên: %dx%d (%.1f KB, quality=%.2f)%n",
                                        targetW, targetH, jpegBytes.length / 1024.0, currentQuality);
                            }
                        }
                    }
                } catch (InterruptedException ie) {
                    throw ie;
                } catch (Throwable t) {
                    long errNow = System.currentTimeMillis();
                    if (errNow - lastErrorLogMs >= 3000L) {
                        lastErrorLogMs = errNow;
                        System.err.println("[ScreenCaptureTask] Cảnh báo lỗi chụp/nén khung hình (tự khởi tạo lại bộ nén JPEG): "
                                + t.getClass().getSimpleName() + ": " + t.getMessage());
                    }
                    // Tự khởi tạo lại ImageWriter để một lỗi tạm thời (UAC/Win+D/đổi độ phân giải) không làm đơ hình vĩnh viễn
                    disposeQuietly(jpegWriter);
                    ImageWriter newWriter = createJpegWriter(this.jpegQuality);
                    if (newWriter != null) {
                        jpegWriter = newWriter;
                        jpegParams = buildJpegWriteParam(jpegWriter, this.jpegQuality);
                    }
                    extraBackoffMs = 120L;
                }

                // 6. Điều tiết nhịp độ khung hình theo FPS mục tiêu và luôn có khoảng nghỉ tối thiểu nhả writeLock
                sleepRemaining(frameStart, this.targetFrameIntervalMs, extraBackoffMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            disposeQuietly(jpegWriter);
            clearIfCurrentThread(thisThread);
        }
    }

    private static ImageWriter createJpegWriter(float quality) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            writers = ImageIO.getImageWritersByFormatName("jpeg");
        }
        return writers.hasNext() ? writers.next() : null;
    }

    private static ImageWriteParam buildJpegWriteParam(ImageWriter writer, float quality) {
        ImageWriteParam params = writer.getDefaultWriteParam();
        if (params.canWriteCompressed()) {
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(quality);
        }
        return params;
    }

    private static void disposeQuietly(ImageWriter writer) {
        if (writer != null) {
            try {
                writer.setOutput(null);
            } catch (Exception ignored) {
            }
            try {
                writer.dispose();
            } catch (Exception ignored) {
            }
        }
    }

    private synchronized void clearIfCurrentThread(Thread thread) {
        if (this.workerThread == thread) {
            this.workerThread = null;
            this.running.set(false);
        }
    }

    private static void sleepRemaining(long frameStartMs, long targetIntervalMs, long extraBackoffMs)
            throws InterruptedException {
        long elapsed = System.currentTimeMillis() - frameStartMs;
        long sleepMs = Math.max(MIN_FRAME_BREATHER_MS, targetIntervalMs - elapsed) + extraBackoffMs;
        Thread.sleep(sleepMs);
    }

    /**
     * Tính mã băm 64-bit FNV-1a trên lưới điểm ảnh lấy mẫu kết hợp tọa độ con trỏ chuột
     * để phát hiện chính xác màn hình có thay đổi hay đang đứng yên.
     */
    private static long computeFastFrameHash(BufferedImage img, int cursorX, int cursorY) {
        long hash = 0xcbf29ce484222325L;
        int w = img.getWidth();
        int h = img.getHeight();
        hash = (hash ^ w) * 0x100000001b3L;
        hash = (hash ^ h) * 0x100000001b3L;
        hash = (hash ^ cursorX) * 0x100000001b3L;
        hash = (hash ^ cursorY) * 0x100000001b3L;

        for (int y = 0; y < h; y += HASH_SAMPLE_STRIDE) {
            for (int x = 0; x < w; x += HASH_SAMPLE_STRIDE) {
                int rgb = img.getRGB(x, y);
                hash = (hash ^ rgb) * 0x100000001b3L;
            }
        }
        return hash;
    }

    private static Point getCursorLocationSafely() {
        try {
            PointerInfo info = MouseInfo.getPointerInfo();
            return (info != null) ? info.getLocation() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Vẽ con trỏ chuột mũi tên sắc nét (nền trắng viền đen) tại vị trí chuột của máy Host.
     */
    private static void drawRemoteCursor(Graphics2D g, int x, int y) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int[] xs = {x, x, x + 5, x + 9, x + 12, x + 8, x + 14};
        int[] ys = {y, y + 18, y + 14, y + 21, y + 19, y + 13, y + 13};
        Polygon arrow = new Polygon(xs, ys, xs.length);

        g.setColor(Color.WHITE);
        g.fillPolygon(arrow);
        g.setColor(new Color(15, 23, 42));
        g.setStroke(new BasicStroke(1.5f));
        g.drawPolygon(arrow);
    }
}
