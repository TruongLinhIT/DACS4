package com.rdp.client.network;

import com.rdp.common.model.ChatMessagePayload;
import com.rdp.common.model.SessionPermissionPayload;
import com.rdp.common.model.SystemInfoResponsePayload;
import javafx.scene.image.Image;

import java.nio.file.Path;

/**
 * Giao diện lắng nghe các sự kiện mạng từ {@link RelayNetworkClient} để cập nhật lên tầng Giao diện JavaFX.
 */
public interface RelayClientListener {

    /**
     * Được gọi khi bắt đầu quá trình kết nối tới Relay Server mới (chưa hoàn tất bắt tay TCP).
     */
    default void onConnecting(String host, int port) {
    }

    /**
     * Được gọi khi trạng thái kết nối tới Relay Server thay đổi.
     *
     * @param connected  {@code true} nếu đã kết nối, {@code false} nếu mất kết nối
     * @param statusText mô tả trạng thái hiển thị lên giao diện
     */
    void onConnectionStatusChanged(boolean connected, String statusText);

    /**
     * Được gọi khi nhận gói {@code REGISTER_RES} cấp ID 6 chữ số và Mật khẩu phiên 4 chữ số từ Server.
     */
    void onRegistered(String myId, String myPassword);

    /**
     * Được gọi khi yêu cầu ghép nối tới đối tác thất bại ({@code CONNECT_RES} với {@code success = false}).
     */
    void onConnectFailed(String targetId, String errorMessage);

    /**
     * Được gọi trên máy HOST khi có một đối tác nhập đúng mật khẩu và máy Host đang bật chế độ
     * "Yêu cầu tôi xác nhận trước khi cho phép điều khiển" (hộp thoại đếm ngược 15 giây).
     *
     * @param controllerPartnerId ID 6 chữ số của đối tác đang xin phép điều khiển
     */
    default void onHostConsentRequested(String controllerPartnerId) {
    }

    /**
     * Được gọi khi máy hiện tại chính thức bắt đầu phiên với vai trò HOST (Máy bị điều khiển).
     *
     * @param controllerPartnerId ID 6 chữ số của máy đối tác đang điều khiển mình
     */
    void onHostSessionStarted(String controllerPartnerId);

    /**
     * Được gọi khi máy hiện tại bắt đầu phiên với vai trò CONTROLLER (Máy điều khiển).
     *
     * @param hostPartnerId ID 6 chữ số của máy đối tác mà mình đang điều khiển
     */
    void onControllerSessionStarted(String hostPartnerId);

    /**
     * Được gọi trên máy CONTROLLER khi nhận thông báo cập nhật quyền từ máy HOST
     * (đang chờ xác nhận 15s, hoặc bật/tắt chế độ "Chỉ xem màn hình").
     */
    default void onSessionPermissionUpdated(SessionPermissionPayload permission) {
    }

    /**
     * Được gọi trên máy CONTROLLER khi nhận được bảng Thông tin Hệ thống từ máy HOST ({@code SYSTEM_INFO_RES}).
     */
    default void onRemoteSystemInfoReceived(SystemInfoResponsePayload systemInfo) {
    }

    /**
     * Được gọi khi nhận và giải mã xong một khung hình đầy đủ {@code SCREEN_FRAME} từ máy Host đối tác.
     *
     * @param image        đối tượng ảnh JavaFX đã giải mã trên luồng mạng
     * @param rawJpegBytes mảng byte ảnh JPEG gốc (dùng để tính dung lượng và lưu ảnh Snapshot)
     */
    void onScreenFrameReceived(Image image, byte[] rawJpegBytes);

    /**
     * Được gọi khi nhận và giải mã xong một vùng ảnh thay đổi {@code SCREEN_REGION} (Dirty-Rectangle) từ Host.
     */
    default void onScreenRegionReceived(
            Image patchImage,
            int fullWidth,
            int fullHeight,
            int x,
            int y,
            int width,
            int height,
            int packetBytes) {
    }

    /**
     * Được gọi khi nhận tọa độ con trỏ chuột chuẩn hóa [0.0, 1.0] siêu nhẹ ({@code CURSOR_POS}) từ Host.
     */
    default void onRemoteCursorMoved(float ratioX, float ratioY) {
    }

    /**
     * Được gọi khi nhận tin nhắn Chat trực tiếp trong phiên ({@code CHAT_MESSAGE}).
     */
    default void onChatMessageReceived(ChatMessagePayload chatMessage) {
    }

    /**
     * Được gọi khi nhận nội dung đồng bộ Clipboard từ đối tác ({@code CLIPBOARD_SYNC}).
     */
    default void onClipboardSynced(String senderId, String textContent) {
    }

    /**
     * Được gọi khi tiến trình gửi hoặc nhận File được cập nhật ({@code FILE_TRANSFER}).
     */
    default void onFileTransferProgress(String fileName, long transferredBytes, long totalBytes, boolean incoming) {
    }

    /**
     * Được gọi khi quá trình gửi hoặc nhận một File hoàn tất.
     */
    default void onFileTransferCompleted(String fileName, Path savedPath, long totalBytes, boolean incoming) {
    }

    /**
     * Được gọi khi có lỗi xảy ra trong quá trình truyền file.
     */
    default void onFileTransferError(String fileName, String errorMessage) {
    }

    /**
     * Được gọi trên máy CONTROLLER khi đo được độ trễ mạng khứ hồi (RTT Ping - ms) tới máy Host qua Relay Server.
     */
    default void onPingLatencyMeasured(long rttMs) {
    }

    /**
     * Được gọi khi phiên điều khiển hiện tại (Host hoặc Controller) bị ngắt từ phía đối tác hoặc Server.
     *
     * @param partnerId ID đối tác
     * @param reason    lý do kết thúc phiên
     */
    void onSessionDisconnected(String partnerId, String reason);
}
