package com.rdp.client.host;

import com.rdp.client.network.RelayNetworkClient;
import com.rdp.common.model.CursorPosPayload;
import com.rdp.common.model.ScreenRegionPayload;
import com.rdp.common.model.StreamConfigPayload;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Luồng chụp màn hình tốc độ cao trên máy HOST, tối ưu theo kiến trúc TeamViewer / UltraViewer:
 * <ul>
 *   <li><b>Dirty-Rectangle Delta Encoding ({@code SCREEN_REGION})</b>: So sánh trực tiếp mảng pixel {@code int[]}
 *       để tìm chính xác vùng chữ nhật thay đổi và chỉ nén/gửi phần diện tích đó (giảm 80%–98% băng thông).</li>
 *   <li><b>Tách riêng tọa độ con trỏ chuột ({@code CURSOR_POS} - 8 bytes)</b>: Di chuột trên nền màn hình tĩnh
 *       chỉ tốn 8 bytes thay vì phải nén lại toàn bộ khung hình JPEG hàng trăm KB.</li>
 *   <li><b>Sliding-Window Flow Control ({@code FRAME_ACK})</b>: Giới hạn tối đa 2 khung hình đang bay trên mạng,
 *       triệt tiêu hoàn toàn hiện tượng dồn ứ bộ đệm TCP (Bufferbloat) làm tăng Ping và đơ chuột trên mạng 4G.</li>
 *   <li><b>Adaptive Bitrate (ABR)</b>: Tự động co giãn chất lượng JPEG, độ phân giải và FPS theo độ trễ thực tế.</li>
 * </ul>
 */
public class ScreenCaptureTask implements Runnable {

    /**
     * Chất lượng nén ảnh JPEG mặc định theo chuẩn kỹ thuật (0.6f).
     */
    public static final float DEFAULT_JPEG_QUALITY = 0.6f;

    private static final long DEFAULT_FRAME_INTERVAL_MS = 50L;
    private static final int MAX_IN_FLIGHT_FRAMES = 2;
    private static final long ACK_TIMEOUT_MS = 1000L;
    private static final int DIRTY_PADDING_PX = 8;
    private static final int FULL_KEYFRAME_REFRESH_INTERVAL = 90;
    private static final long CURSOR_SYNC_MIN_INTERVAL_MS = 33L; // ~30 Hz cho gói đồng bộ vị trí con trỏ

    private final RelayNetworkClient networkClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean forceNextFrame = new AtomicBoolean(true);
    private final AtomicInteger inFlightFrames = new AtomicInteger(0);
    private final ConcurrentLinkedQueue<Long> inFlightSentNanos = new ConcurrentLinkedQueue<>();

    private volatile Thread workerThread;

    // Cấu hình luồng (hỗ trợ cả Manual Preset lẫn Auto Adaptive Bitrate)
    private volatile boolean adaptiveBitrate = true;
    private volatile float jpegQuality = DEFAULT_JPEG_QUALITY;
    private volatile float scaleFactor = 1.0f;
    private volatile long targetFrameIntervalMs = DEFAULT_FRAME_INTERVAL_MS;
    private volatile boolean showRemoteCursor = true;

    // Thống kê phục vụ Adaptive Bitrate (ABR) với cơ chế chống giật độ phân giải (Hysteresis)
    private volatile double ewmaAckMs = 0.0;
    private volatile long lastFrameSentWallMs = 0L;
    private volatile long lastScaleChangeWallMs = 0L;
    private int slowAckStreak = 0;
    private int fastAckStreak = 0;

    public ScreenCaptureTask(RelayNetworkClient networkClient) {
        this.networkClient = networkClient;
    }

    /**
     * Cập nhật cấu hình chất lượng luồng màn hình theo yêu cầu từ Controller và buộc gửi ngay Keyframe mới.
     */
    public void updateStreamConfig(StreamConfigPayload config) {
        if (config == null) {
            return;
        }
        this.adaptiveBitrate = config.isAdaptiveBitrate();
        this.jpegQuality = config.getJpegQuality();
        this.scaleFactor = config.getScaleFactor();
        this.targetFrameIntervalMs = Math.max(33L, 1000L / Math.max(5, config.getTargetFps()));
        this.showRemoteCursor = config.isShowRemoteCursor();
        this.forceNextFrame.set(true);
    }

    /**
     * Được gọi khi nhận gói {@code FRAME_ACK} từ Controller để mở cửa sổ trượt và cập nhật thuật toán ABR.
     */
    public void onFrameAckReceived(int ackCount) {
        int count = Math.max(1, ackCount);
        long nowNanos = System.nanoTime();
        long latestSampleMs = -1L;

        for (int i = 0; i < count; i++) {
            Long sentAt = inFlightSentNanos.poll();
            if (sentAt != null) {
                latestSampleMs = Math.max(1L, (nowNanos - sentAt) / 1_000_000L);
            }
        }

        inFlightFrames.updateAndGet(cur -> Math.max(0, cur - count));

        if (latestSampleMs > 0) {
            double prev = this.ewmaAckMs;
            double updated = (prev <= 0.5) ? latestSampleMs : (0.70 * prev + 0.30 * latestSampleMs);
            this.ewmaAckMs = updated;
            if (this.adaptiveBitrate) {
                adjustAdaptiveParameters(updated);
            }
        }
    }

    private synchronized void adjustAdaptiveParameters(double smoothedAckMs) {
        if (!this.adaptiveBitrate) {
            return;
        }
        float desiredQuality;
        float desiredScale;
        long desiredInterval;

        if (smoothedAckMs < 45.0) {
            // Mạng LAN / Hotspot nội bộ tốc độ cao
            desiredQuality = 0.72f;
            desiredScale = 1.0f;
            desiredInterval = 42L; // ~24 FPS
        } else if (smoothedAckMs < 110.0) {
            // Internet ổn định / 4G tốt
            desiredQuality = 0.56f;
            desiredScale = 0.90f;
            desiredInterval = 55L; // ~18 FPS
        } else if (smoothedAckMs < 210.0) {
            // Mạng 4G trung bình / hơi nghẽn
            desiredQuality = 0.40f;
            desiredScale = 0.75f;
            desiredInterval = 66L; // ~15 FPS
        } else {
            // Mạng 4G yếu / Ping cao -> ưu tiên tuyệt đối độ mượt thao tác chuột
            desiredQuality = 0.28f;
            desiredScale = 0.62f;
            desiredInterval = 83L; // ~12 FPS
        }

        this.jpegQuality = desiredQuality;
        this.targetFrameIntervalMs = desiredInterval;

        long now = System.currentTimeMillis();
        if (desiredScale < this.scaleFactor - 0.03f) {
            slowAckStreak++;
            fastAckStreak = 0;
            if (slowAckStreak >= 2 && (now - lastScaleChangeWallMs) >= 1200L) {
                this.scaleFactor = desiredScale;
                this.lastScaleChangeWallMs = now;
                this.slowAckStreak = 0;
            }
        } else if (desiredScale > this.scaleFactor + 0.03f) {
            fastAckStreak++;
            slowAckStreak = 0;
            if (fastAckStreak >= 6 && (now - lastScaleChangeWallMs) >= 3000L) {
                this.scaleFactor = desiredScale;
                this.lastScaleChangeWallMs = now;
                this.fastAckStreak = 0;
            }
        } else {
            slowAckStreak = 0;
            fastAckStreak = 0;
        }
    }

    /**
     * Bắt đầu luồng chụp màn hình chạy ngầm với chế độ Auto Adaptive mặc định.
     */
    public synchronized void start() {
        if (running.get() && workerThread != null && workerThread.isAlive()) {
            workerThread.interrupt();
        }
        this.adaptiveBitrate = true;
        this.jpegQuality = DEFAULT_JPEG_QUALITY;
        this.scaleFactor = 1.0f;
        this.targetFrameIntervalMs = DEFAULT_FRAME_INTERVAL_MS;
        this.showRemoteCursor = true;
        this.ewmaAckMs = 0.0;
        this.slowAckStreak = 0;
        this.fastAckStreak = 0;
        this.lastFrameSentWallMs = 0L;
        this.lastScaleChangeWallMs = System.currentTimeMillis();
        this.inFlightFrames.set(0);
        this.inFlightSentNanos.clear();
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
        inFlightFrames.set(0);
        inFlightSentNanos.clear();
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

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            writers = ImageIO.getImageWritersByFormatName("jpeg");
        }
        if (!writers.hasNext()) {
            System.err.println("[ScreenCaptureTask] Không tìm thấy ImageWriter cho định dạng JPEG");
            clearIfCurrentThread(thisThread);
            return;
        }
        ImageWriter jpegWriter = writers.next();
        ImageWriteParam jpegParams = jpegWriter.getDefaultWriteParam();
        if (jpegParams.canWriteCompressed()) {
            jpegParams.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            jpegParams.setCompressionQuality(DEFAULT_JPEG_QUALITY);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream(256 * 1024);

        // Tái sử dụng bộ đệm khung hình để tránh cấp phát hàng trăm MB RAM mỗi giây gây GC Pause
        BufferedImage currRgbBuffer = null;
        int[] currPixels = null;
        int[] prevPixels = null;
        int bufferW = 0;
        int bufferH = 0;

        boolean hasSentAnyFrame = false;
        int dirtyPatchStreak = 0;
        int lastSentCursorX = -1;
        int lastSentCursorY = -1;
        long lastCursorSentTimeMs = 0L;

        try {
            while (running.get() && this.workerThread == thisThread
                    && !Thread.currentThread().isInterrupted() && networkClient.isInActiveSession()) {
                long frameStart = System.currentTimeMillis();

                try {
                    Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
                    int screenW = Math.max(1, screenSize.width);
                    int screenH = Math.max(1, screenSize.height);

                    // 1. Đồng bộ vị trí con trỏ chuột siêu nhẹ (8 bytes) ngay cả khi đang chờ ACK khung hình
                    if (this.showRemoteCursor && (frameStart - lastCursorSentTimeMs) >= CURSOR_SYNC_MIN_INTERVAL_MS) {
                        Point cursorLoc = getCursorLocationSafely();
                        if (cursorLoc != null) {
                            int cx = Math.max(0, Math.min(screenW - 1, cursorLoc.x));
                            int cy = Math.max(0, Math.min(screenH - 1, cursorLoc.y));
                            if (Math.abs(cx - lastSentCursorX) >= 2 || Math.abs(cy - lastSentCursorY) >= 2) {
                                float rx = (screenW > 1) ? ((float) cx / (screenW - 1)) : 0.0f;
                                float ry = (screenH > 1) ? ((float) cy / (screenH - 1)) : 0.0f;
                                networkClient.sendCursorPosAsync(new CursorPosPayload(rx, ry));
                                lastSentCursorX = cx;
                                lastSentCursorY = cy;
                                lastCursorSentTimeMs = frameStart;
                            }
                        }
                    }

                    // 2. Sliding-Window Flow Control: không bơm thêm ảnh vào Socket khi Controller chưa kịp nhận
                    boolean forced = forceNextFrame.get();
                    if (!forced && inFlightFrames.get() >= MAX_IN_FLIGHT_FRAMES) {
                        long sinceLastSend = frameStart - this.lastFrameSentWallMs;
                        if (this.lastFrameSentWallMs > 0 && sinceLastSend > ACK_TIMEOUT_MS) {
                            // Van an toàn chống treo nếu gói ACK bị trễ quá 1 giây trên mạng 4G chập chờn
                            inFlightSentNanos.clear();
                            inFlightFrames.set(0);
                            if (this.adaptiveBitrate) {
                                adjustAdaptiveParameters(260.0);
                            }
                        } else {
                            Thread.sleep(10L);
                            continue;
                        }
                    }

                    float currentQuality = this.jpegQuality;
                    float currentScale = this.scaleFactor;

                    // 3. Chụp màn hình chính bằng java.awt.Robot
                    Rectangle captureRect = new Rectangle(0, 0, screenW, screenH);
                    BufferedImage screenshot = robot.createScreenCapture(captureRect);

                    int targetW = Math.max(320, Math.round(screenW * currentScale));
                    int targetH = Math.max(180, Math.round(screenH * currentScale));

                    // Khởi tạo hoặc cấp phát lại bộ đệm TYPE_INT_RGB khi độ phân giải scale thay đổi
                    boolean resolutionChanged = (currRgbBuffer == null || targetW != bufferW || targetH != bufferH);
                    if (resolutionChanged) {
                        currRgbBuffer = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
                        currPixels = ((DataBufferInt) currRgbBuffer.getRaster().getDataBuffer()).getData();
                        prevPixels = new int[targetW * targetH];
                        bufferW = targetW;
                        bufferH = targetH;
                    }

                    // Vẽ vào bộ đệm TYPE_INT_RGB (loại bỏ hoàn toàn kênh Alpha theo chuẩn JPEG)
                    Graphics2D g = currRgbBuffer.createGraphics();
                    if (currentScale < 0.99f) {
                        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g.drawImage(screenshot, 0, 0, targetW, targetH, null);
                    } else {
                        g.drawImage(screenshot, 0, 0, null);
                    }
                    g.dispose();

                    boolean mustSendFull = !hasSentAnyFrame || resolutionChanged || forceNextFrame.getAndSet(false);

                    if (mustSendFull) {
                        // Gửi khung hình đầy đủ (Keyframe SCREEN_FRAME)
                        byte[] jpegBytes = compressToJpeg(jpegWriter, jpegParams, baos, currRgbBuffer, currentQuality);
                        if (running.get() && this.workerThread == thisThread && jpegBytes.length > 0) {
                            boolean firstFrame = !hasSentAnyFrame;
                            recordInFlightFrame();
                            networkClient.sendScreenFrameSynchronously(jpegBytes);
                            System.arraycopy(currPixels, 0, prevPixels, 0, currPixels.length);
                            hasSentAnyFrame = true;
                            dirtyPatchStreak = 0;
                            if (firstFrame) {
                                System.out.printf("[ScreenCaptureTask] Đã gửi khung hình đầu tiên: %dx%d (%.1f KB, quality=%.2f)%n",
                                        targetW, targetH, jpegBytes.length / 1024.0, currentQuality);
                            }
                        }
                    } else {
                        // 4. Quét tìm chính xác vùng chữ nhật có điểm ảnh thay đổi (Dirty Bounding Box)
                        int minX = targetW;
                        int minY = targetH;
                        int maxX = -1;
                        int maxY = -1;

                        int rowOffset = 0;
                        for (int y = 0; y < targetH; y++) {
                            for (int x = 0; x < targetW; x++) {
                                int idx = rowOffset + x;
                                if (currPixels[idx] != prevPixels[idx]) {
                                    if (x < minX) minX = x;
                                    if (x > maxX) maxX = x;
                                    if (y < minY) minY = y;
                                    if (y > maxY) maxY = y;
                                }
                            }
                            rowOffset += targetW;
                        }

                        if (maxX < minX) {
                            // Màn hình hoàn toàn đứng yên -> Băng thông ảnh = 0 KB/s
                            sleepRemaining(frameStart, this.targetFrameIntervalMs);
                            continue;
                        }

                        // Mở rộng biên 8px để căn lề khối DCT 8x8 của JPEG sắc nét không bị viền nhiễu
                        int rx1 = Math.max(0, minX - DIRTY_PADDING_PX);
                        int ry1 = Math.max(0, minY - DIRTY_PADDING_PX);
                        int rx2 = Math.min(targetW, maxX + 1 + DIRTY_PADDING_PX);
                        int ry2 = Math.min(targetH, maxY + 1 + DIRTY_PADDING_PX);
                        int rw = rx2 - rx1;
                        int rh = ry2 - ry1;

                        long dirtyArea = (long) rw * rh;
                        long fullArea = (long) targetW * targetH;

                        if (dirtyArea * 100L >= fullArea * 60L || dirtyPatchStreak >= FULL_KEYFRAME_REFRESH_INTERVAL) {
                            // Nếu thay đổi > 60% diện tích màn hình hoặc đến chu kỳ làm tươi -> gửi Full Frame
                            byte[] jpegBytes = compressToJpeg(jpegWriter, jpegParams, baos, currRgbBuffer, currentQuality);
                            if (running.get() && this.workerThread == thisThread && jpegBytes.length > 0) {
                                recordInFlightFrame();
                                networkClient.sendScreenFrameSynchronously(jpegBytes);
                                System.arraycopy(currPixels, 0, prevPixels, 0, currPixels.length);
                                dirtyPatchStreak = 0;
                            }
                        } else {
                            // Chỉ chép và nén vùng chữ nhật nhỏ bị thay đổi (SCREEN_REGION)
                            BufferedImage patchImg = extractContiguousRgbPatch(currPixels, targetW, rx1, ry1, rw, rh);
                            byte[] patchJpeg = compressToJpeg(jpegWriter, jpegParams, baos, patchImg, currentQuality);
                            if (running.get() && this.workerThread == thisThread && patchJpeg.length > 0) {
                                ScreenRegionPayload regionPayload = new ScreenRegionPayload(
                                        targetW, targetH, rx1, ry1, rw, rh, patchJpeg);
                                recordInFlightFrame();
                                networkClient.sendScreenRegionSynchronously(regionPayload);

                                // Chỉ cập nhật lại các dòng đã thay đổi vào bộ đệm prevPixels
                                int copyStartIdx = ry1 * targetW;
                                int copyLen = rh * targetW;
                                System.arraycopy(currPixels, copyStartIdx, prevPixels, copyStartIdx, copyLen);
                                dirtyPatchStreak++;
                            }
                        }
                    }
                } catch (Throwable t) {
                    System.err.println("[ScreenCaptureTask] Cảnh báo lỗi nén/gửi khung hình: "
                            + t.getClass().getSimpleName() + ": " + t.getMessage());
                }

                sleepRemaining(frameStart, this.targetFrameIntervalMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            try {
                jpegWriter.dispose();
            } catch (Exception ignored) {
            }
            clearIfCurrentThread(thisThread);
        }
    }

    private void recordInFlightFrame() {
        inFlightSentNanos.offer(System.nanoTime());
        inFlightFrames.incrementAndGet();
        lastFrameSentWallMs = System.currentTimeMillis();
    }

    private static BufferedImage extractContiguousRgbPatch(
            int[] srcPixels, int srcStride, int rx, int ry, int rw, int rh) {
        BufferedImage patch = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_RGB);
        int[] dstPixels = ((DataBufferInt) patch.getRaster().getDataBuffer()).getData();
        for (int row = 0; row < rh; row++) {
            System.arraycopy(srcPixels, (ry + row) * srcStride + rx, dstPixels, row * rw, rw);
        }
        return patch;
    }

    private static byte[] compressToJpeg(
            ImageWriter jpegWriter,
            ImageWriteParam jpegParams,
            ByteArrayOutputStream baos,
            BufferedImage rgbImage,
            float quality) throws Exception {
        if (jpegParams.canWriteCompressed()) {
            jpegParams.setCompressionQuality(quality);
        }
        baos.reset();
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
            jpegWriter.setOutput(ios);
            jpegWriter.write(null, new IIOImage(rgbImage, null, null), jpegParams);
            ios.flush();
        }
        return baos.toByteArray();
    }

    private synchronized void clearIfCurrentThread(Thread thread) {
        if (this.workerThread == thread) {
            this.workerThread = null;
            this.running.set(false);
        }
    }

    private static void sleepRemaining(long frameStartMs, long targetIntervalMs) throws InterruptedException {
        long elapsed = System.currentTimeMillis() - frameStartMs;
        long sleepMs = targetIntervalMs - elapsed;
        if (sleepMs > 2) {
            Thread.sleep(sleepMs);
        }
    }

    private static Point getCursorLocationSafely() {
        try {
            PointerInfo info = MouseInfo.getPointerInfo();
            return (info != null) ? info.getLocation() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
