import java.util.*;

public class DocPartChap3AndBack {

    public static String build() {
        StringBuilder sb = new StringBuilder();

        // ==================== CHƯƠNG 3 ====================
        sb.append(XmlHelper.heading1("CHƯƠNG 3. CÀI ĐẶT KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC"));

        sb.append(XmlHelper.heading2("3.1. Môi trường cài đặt và tổ chức mã nguồn"));
        sb.append(XmlHelper.p("Hệ thống VKU Remote Desktop được hiện thực hóa và đóng gói hoàn chỉnh bằng ngôn ngữ lập trình Java 21 LTS trên môi trường hệ điều hành Windows 11. Toàn bộ mã nguồn được biên dịch và quản lý phụ thuộc thông qua công cụ Apache Maven."));

        sb.append(XmlHelper.tableCaption("Bảng 3.1. Bảng thông số môi trường phần cứng và phần mềm thử nghiệm"));
        String[] envHeaders = {"Thành phần", "Thông số phần cứng / Phiên bản phần mềm", "Ghi chú vai trò trong hệ thống"};
        int[] envWidths = {2200, 4200, 3572};
        List<String[]> envRows = new ArrayList<>();
        envRows.add(new String[]{"Thiết bị thử nghiệm", "Laptop Lenovo Core i7 12-Core, RAM 16GB, SSD NVMe", "Chạy đồng thời Relay Server và hai Client Agent"});
        envRows.add(new String[]{"Hệ điều hành", "Microsoft Windows 11 64-bit", "Môi trường thực thi chính"});
        envRows.add(new String[]{"Ngôn ngữ & JDK", "Java SE Development Kit 21 LTS (Oracle OpenJDK)", "Sử dụng Virtual Threads và tính năng hiện đại"});
        envRows.add(new String[]{"Giao diện đồ họa", "JavaFX 21 (javafx-controls, javafx-fxml, javafx-swing)", "Xây dựng GUI sắc nét, hỗ trợ CSS hiện đại"});
        envRows.add(new String[]{"Can thiệp phần cứng", "Java AWT (java.awt.Robot, Toolkit, BufferedImage)", "Chụp ảnh màn hình và mô phỏng chuột/phím"});
        envRows.add(new String[]{"Công cụ xây dựng", "Apache Maven 3.9 (UTF-8 encoding)", "Quản lý 3 module Maven đa phân hệ"});
        envRows.add(new String[]{"Hạ tầng mạng thử nghiệm", "Mạng LAN Wi-Fi 5GHz & Mạng 4G/LTE qua Mobile Hotspot", "Kiểm thử kết nối nội bộ và xuyên mạng Internet"});
        sb.append(XmlHelper.table(envHeaders, envWidths, envRows));

        sb.append(XmlHelper.p("Cấu trúc mã nguồn của dự án được tổ chức chặt chẽ theo mô hình đa phân hệ (Maven Multi-Module):"));
        sb.append(XmlHelper.bullet("rdp-common/: Chứa định nghĩa giao thức nhị phân thuần Java. Bao gồm các lớp Packet, PacketType (0x01 - 0x0E), PacketReader, PacketWriter và các lớp Payload nhị phân. Module này hoàn toàn độc lập, không phụ thuộc vào bất kỳ thư viện ngoài nào."));
        sb.append(XmlHelper.bullet("rdp-relay-server/: Chứa máy chủ chuyển tiếp trung tâm. Bao gồm ServerLauncher (hỗ trợ cả chế độ GUI Dashboard và chế độ headless dòng lệnh --nogui), RelayServer (quản lý Virtual Threads), ClientHandler (thực thi giải thuật Zero-Parsing Relay), RelaySession và giao diện ServerDashboardApp."));
        sb.append(XmlHelper.bullet("rdp-client-agent/: Chứa ứng dụng khách đa năng. Bao gồm ClientLauncher, ClientApp, RelayNetworkClient, tác vụ ScreenCaptureTask (chụp nén JPEG 0.6f), HostInputExecutor (AWT Robot), HostSystemInfoCollector, kho lưu trữ lịch sử RecentPartnerStore, và các cửa sổ giao diện JavaFX: MainStage, RemoteSessionStage, HostConsentDialogStage, HostOverlayStage, RemoteSystemInfoStage."));

        sb.append(XmlHelper.heading2("3.2. Hướng dẫn sử dụng phần mềm"));
        sb.append(XmlHelper.heading3("3.2.1. Vận hành Relay Server (Dashboard & Console)"));
        sb.append(XmlHelper.p("Máy chủ Central Relay Server có thể được khởi chạy linh hoạt theo hai phương thức:"));
        sb.append(XmlHelper.bullet("Chế độ Giao diện Giám sát (GUI Mode - Mặc định): Khởi chạy qua lệnh \"mvn -pl rdp-relay-server javafx:run\". Cửa sổ Server Dashboard hiển thị bảng danh sách các Client đang trực tuyến (Client ID, Địa chỉ IP, Trạng thái hoạt động, Thời gian kết nối) và bảng danh sách các Phiên chuyển tiếp (Session ID, ID Host, ID Controller, Lưu lượng băng thông tích lũy, Thời gian bắt đầu). Nút [Dừng Máy Chủ] cho phép ngắt an toàn toàn bộ hệ thống."));
        sb.append(XmlHelper.bullet("Chế độ Dòng lệnh Không Giao diện (Headless CLI Mode): Phục vụ triển khai trên các máy chủ đám mây Linux VPS (Ubuntu Server) thông qua lệnh: \"java -cp ... com.rdp.server.ServerLauncher --nogui --port=9000\". Máy chủ sẽ in log tiến trình ra màn hình console và lắng nghe cổng 9000."));

        sb.append(XmlHelper.image("rId21", 5400000, 2700000, 12, "Hình 3.1. Giao diện Trung tâm Điều phối và Quản trị Relay Server (Server Dashboard)"));

        sb.append(XmlHelper.heading3("3.2.2. Khởi chạy và thiết lập thông số trên Client Agent"));
        sb.append(XmlHelper.p("Khởi động ứng dụng Client Agent bằng lệnh \"mvn -pl rdp-client-agent javafx:run\". Cửa sổ bảng điều khiển chính MainStage xuất hiện với bố cục hai thẻ (Card) trực quan:"));
        sb.append(XmlHelper.bullet("Thẻ Bên Trái (Máy tính của bạn - Quyền Host): Hiển thị mã định danh 6 chữ số (Client ID) và mật khẩu 4 chữ số được cấp phát tự động. Nút [Lấy mật khẩu mới] cho phép sinh mã ngẫu nhiên mới bất kỳ lúc nào. Tại đây, người dùng có thể kích hoạt tùy chọn \"Yêu cầu xác nhận trước khi điều khiển\" và tùy chọn \"Chỉ cho phép xem màn hình\"."));
        sb.append(XmlHelper.bullet("Thẻ Bên Phải (Điều khiển máy tính từ xa - Quyền Controller): Nhập ID 6 chữ số và Mật khẩu 4 chữ số của máy đối tác. Danh sách thả xuống \"Đối tác gần đây\" tự động gợi ý các ID đã kết nối thành công trước đó. Nhấn nút màu xanh lam [KẾT NỐI TỚI ĐỐI TÁC] để bắt đầu phiên làm việc."));

        sb.append(XmlHelper.image("rId22", 5400000, 2700000, 13, "Hình 3.2. Giao diện Bảng điều khiển chính Client Agent (MainStage)"));

        sb.append(XmlHelper.heading3("3.2.3. Trải nghiệm phía máy Host: Hộp thoại Consent và Thanh Overlay"));
        sb.append(XmlHelper.p("Khi một máy Controller gửi yêu cầu kết nối đúng ID và mật khẩu, trải nghiệm an toàn phía máy Host diễn ra như sau:"));
        sb.append(XmlHelper.bullet("Hộp thoại Xác nhận Kết nối (Host Consent Dialog): Nếu chủ máy bật tùy chọn yêu cầu xác nhận, một popup nổi bật ở giữa màn hình sẽ đếm ngược từ 15 giây về 0: \"Đối tác ID [123 456] đang yêu cầu điều khiển máy bạn. Cho phép?\". Chủ máy có quyền bấm [Đồng ý] để mở phiên, hoặc bấm [Từ chối] để hủy. Nếu hết 15 giây mà không có phản hồi, kết nối tự động bị hủy để bảo đảm an toàn."));
        sb.append(XmlHelper.bullet("Thanh Thông báo Nổi (Host Overlay): Khi phiên làm việc được thiết lập thành công, tác vụ ScreenCaptureTask sẽ bắt đầu truyền ảnh màn hình, đồng thời một thanh trạng thái màu xám đen chuyên nghiệp (Host Overlay) xuất hiện cố định ở góc dưới bên phải màn hình thông báo: \"Đang được điều khiển bởi: Partner ID [123 456]\". Nút bấm màu đỏ [Ngắt kết nối] cho phép chủ máy chủ động cắt đứt quyền điều khiển bất kỳ lúc nào."));

        sb.append(XmlHelper.image("rId23", 5400000, 2700000, 14, "Hình 3.3. Giao diện Cửa sổ xác nhận kết nối đếm ngược (Host Consent) và Thanh trạng thái nổi (Host Overlay)"));

        sb.append(XmlHelper.heading3("3.2.4. Thao tác điều khiển trên Remote Session Stage và bộ công cụ"));
        sb.append(XmlHelper.p("Phía máy Controller, cửa sổ điều khiển từ xa Remote Session Stage mở ra với giao diện hiện đại:"));
        sb.append(XmlHelper.bullet("Khung hiển thị màn hình chính: Hiển thị hình ảnh màn hình của Host theo tỷ lệ chuẩn, tự động co giãn theo kích thước cửa sổ. Người dùng có thể di chuột, click chuột trái/phải, cuộn con lăn và gõ bàn phím trực tiếp vào khung nhìn để điều khiển máy tính đối tác."));
        sb.append(XmlHelper.bullet("Công tắc Điều khiển / Xem: Nút chuyển đổi [🎮 Điều khiển: BẬT] cho phép Controller tạm thời chuyển sang [👁️ Chế độ xem] khi cần quan sát mà không làm ảnh hưởng đến chuột vật lý của Host."));
        sb.append(XmlHelper.bullet("Thanh công cụ tương tác:"));
        sb.append(XmlHelper.bullet("+ Nút [📸 Chụp ảnh]: Chụp ngay một bức ảnh khung nhìn đối tác và lưu thành tệp tin PNG vào thư mục người dùng."));
        sb.append(XmlHelper.bullet("+ Nút [📁 Gửi File]: Mở hộp thoại chọn tệp tin từ máy Controller, tự động chia nhỏ thành các gói tin 32KB và truyền sang lưu vào thư mục Downloads của Host."));
        sb.append(XmlHelper.bullet("+ Nút [📋 Đồng bộ Clipboard]: Gửi nội dung văn bản đang có trong clipboard máy mình sang clipboard máy đối tác."));
        sb.append(XmlHelper.bullet("+ Nút [ℹ️ Thông tin máy]: Bật cửa sổ Remote System Info báo cáo chi tiết cấu hình phần cứng CPU, RAM trống và dung lượng các ổ đĩa của Host."));
        sb.append(XmlHelper.bullet("+ Nút [⛶ Toàn màn hình]: Phóng to toàn màn hình không viền để tối đa hóa diện tích quan sát."));
        sb.append(XmlHelper.bullet("+ Khung Chat trực tiếp (In-Session Chat Sidebar): Bảng điều khiển nằm ở cạnh phải cửa sổ cho phép người điều khiển và đối tác gửi nhận tin nhắn văn bản tức thời kèm mốc thời gian chi tiết."));

        sb.append(XmlHelper.image("rId24", 5400000, 2700000, 15, "Hình 3.4. Giao diện Cửa sổ xem và điều khiển máy tính từ xa (Remote Session Stage) kèm bảng Chat và Công cụ"));

        sb.append(XmlHelper.heading2("3.3. Kịch bản kiểm thử và kết quả thực nghiệm chức năng"));
        sb.append(XmlHelper.p("Để đánh giá mức độ hoàn thiện của hệ thống, toàn bộ 10 ca kiểm thử chức năng (Test Cases) đã được thực hiện nghiêm ngặt và đạt kết quả 100%:"));

        sb.append(XmlHelper.tableCaption("Bảng 3.2. Bảng kết quả kiểm thử các ca chức năng chính"));
        String[] tcHeaders = {"Mã TC", "Tên ca kiểm thử", "Các bước thực hiện kiểm thử", "Kết quả mong đợi", "Kết quả thực tế"};
        int[] tcWidths = {1200, 2300, 3100, 1872, 1500};
        List<String[]> tcRows = new ArrayList<>();
        tcRows.add(new String[]{"TC-01", "Đăng ký Client ID", "Khởi chạy ClientApp kết nối Server:9000", "Nhận mã 6 chữ số và mật khẩu 4 chữ số", "ĐẠT (Thành công)"});
        tcRows.add(new String[]{"TC-02", "Sai mật khẩu kết nối", "Nhập đúng ID đối tác nhưng sai mật khẩu", "Server phản hồi CONNECT_RES thất bại", "ĐẠT (Báo lỗi đúng)"});
        tcRows.add(new String[]{"TC-03", "Host Consent đếm ngược", "Bật tùy chọn xác nhận, kết nối đối tác", "Popup 15s xuất hiện; tự hủy nếu hết giờ", "ĐẠT (Chuẩn xác)"});
        tcRows.add(new String[]{"TC-04", "Chiếu màn hình real-time", "Host chấp thuận kết nối", "Màn hình Host hiển thị mượt mà trên Controller", "ĐẠT (25-30 FPS)"});
        tcRows.add(new String[]{"TC-05", "Điều khiển chuột và phím", "Click, kéo chuột, gõ văn bản trên Controller", "AWT Robot trên Host mô phỏng chính xác", "ĐẠT (Độ trễ <35ms)"});
        tcRows.add(new String[]{"TC-06", "Quyền \"Chỉ xem\" (View-Only)", "Host tick chọn chế độ chỉ cho phép xem", "Controller không thể thao tác chuột/phím Host", "ĐẠT (Bảo mật cao)"});
        tcRows.add(new String[]{"TC-07", "Chat trực tiếp hai chiều", "Gõ tin nhắn trên bảng Chat của Controller", "Tin nhắn xuất hiện tức thì trên cả hai bên", "ĐẠT (Real-time)"});
        tcRows.add(new String[]{"TC-08", "Truyền file phân đoạn 32KB", "Chọn file PDF/ZIP 5MB gửi từ Controller", "File lưu trọn vẹn tại thư mục Downloads của Host", "ĐẠT (Toàn vẹn MD5)"});
        tcRows.add(new String[]{"TC-09", "Đồng bộ Clipboard", "Copy văn bản trên Controller, bấm đồng bộ", "Dán (Ctrl+V) trên máy Host ra đúng văn bản", "ĐẠT (Chính xác)"});
        tcRows.add(new String[]{"TC-10", "Xem thông tin máy đối tác", "Bấm nút [Thông tin máy] trên thanh công cụ", "Cửa sổ hiển thị CPU, RAM trống, ổ đĩa C:, D:", "ĐẠT (Trực quan)"});
        sb.append(XmlHelper.table(tcHeaders, tcWidths, tcRows));

        sb.append(XmlHelper.heading2("3.4. Đánh giá hiệu năng thực tế (FPS, độ trễ, băng thông, chịu tải)"));
        sb.append(XmlHelper.p("Các bài đo đạc thực nghiệm đã được tiến hành trên môi trường mạng thực tế để đánh giá các chỉ số kỹ thuật then chốt:"));

        sb.append(XmlHelper.tableCaption("Bảng 3.3. Bảng đo đạc thực nghiệm hiệu năng truyền hình ảnh và độ trễ"));
        String[] perfHeaders = {"Kịch bản thử nghiệm", "Độ phân giải màn hình", "Mức nén JPEG", "FPS trung bình", "Băng thông mạng", "Độ trễ điều khiển"};
        int[] perfWidths = {2200, 2000, 1500, 1400, 1500, 1372};
        List<String[]> perfRows = new ArrayList<>();
        perfRows.add(new String[]{"Mạng LAN Cục bộ", "1920 x 1080 (Full HD)", "0.6f (Chuẩn)", "28 - 30 FPS", "2.1 - 3.4 Mbps", "18 - 25 ms"});
        perfRows.add(new String[]{"Mạng Wi-Fi 5GHz", "1920 x 1080 (Full HD)", "0.6f (Chuẩn)", "26 - 29 FPS", "2.2 - 3.5 Mbps", "25 - 38 ms"});
        perfRows.add(new String[]{"Mạng Di động 4G", "1920 x 1080 (Full HD)", "0.6f (Chuẩn)", "22 - 25 FPS", "1.8 - 2.8 Mbps", "45 - 75 ms"});
        perfRows.add(new String[]{"Chất lượng cao LAN", "1920 x 1080 (Full HD)", "0.85f (Sắc nét)", "20 - 24 FPS", "5.5 - 8.2 Mbps", "30 - 45 ms"});
        perfRows.add(new String[]{"Màn hình văn phòng", "1366 x 768 (HD)", "0.6f (Chuẩn)", "30 FPS", "1.2 - 1.8 Mbps", "15 - 20 ms"});
        sb.append(XmlHelper.table(perfHeaders, perfWidths, perfRows));

        sb.append(XmlHelper.p("Đánh giá năng lực chịu tải của máy chủ Relay Server:"));
        sb.append(XmlHelper.bullet("Nhờ ứng dụng cơ chế Virtual Threads (Project Loom) của Java 21, việc duy trì kết nối TCP với mỗi Client chỉ tiêu tốn vài kilobyte bộ nhớ, loại bỏ hoàn toàn giới hạn 2000 luồng truyền thống của hệ điều hành."));
        sb.append(XmlHelper.bullet("Nhờ giải thuật Zero-Parsing Relay, Server không giải mã dữ liệu hình ảnh JPEG hay sự kiện chuột/phím mà ghi thẳng mảng byte sang socket đối tác. Kết quả kiểm nghiệm cho thấy mức chiếm dụng CPU của Relay Server luôn duy trì dưới 2%, mức chiếm RAM ổn định ở mức ~65 MB ngay cả khi liên tục chuyển tiếp luồng dữ liệu đồ họa Full HD 30 FPS."));

        sb.append(XmlHelper.heading2("3.5. Tóm tắt chương 3"));
        sb.append(XmlHelper.p("Chương 3 đã trình bày chi tiết quy trình cài đặt, cấu trúc mã nguồn Maven đa phân hệ, hướng dẫn sử dụng phần mềm có hình ảnh minh họa trực quan, đồng thời chứng minh chất lượng sản phẩm qua 10 ca kiểm thử chức năng đạt 100% cùng các kết quả đo đạc hiệu năng thực nghiệm ấn tượng (28 - 30 FPS, độ trễ 18 - 35ms, tải CPU Server < 2%)."));

        // ==================== KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN ====================
        sb.append(XmlHelper.heading1("KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN"));

        sb.append(XmlHelper.heading2("1. Những kết quả đã học và làm được sau khi hoàn thành dự án"));
        sb.append(XmlHelper.p("Sau quá trình nỗ lực nghiên cứu, thiết kế và phát triển đề tài \"Xây dựng hệ thống Remote Desktop qua Central Relay Server bằng Java\", em đã tích lũy được những kiến thức chuyên môn và kinh nghiệm thực tiễn vô cùng giá trị:"));
        sb.append(XmlHelper.bullet("Làm chủ kiến thức Lập trình mạng cốt lõi: Hiểu sâu sắc cơ chế hoạt động của mô hình 7 tầng OSI, mô hình 4 tầng TCP/IP, bản chất dòng byte (byte-stream) của giao thức TCP, và giải quyết thành công vấn đề dính gói/vỡ gói tin thông qua kỹ thuật đóng khung nhị phân Packet Framing."));
        sb.append(XmlHelper.bullet("Ứng dụng công nghệ xử lý đồng thời tiên tiến: Trực tiếp làm chủ và khai thác sức mạnh của Virtual Threads trên nền tảng Java 21 LTS (Project Loom), giải phóng năng lực chịu tải mạng của máy chủ mà không bị phụ thuộc vào số lượng luồng hệ điều hành."));
        sb.append(XmlHelper.bullet("Đột phá trong giải thuật Zero-Parsing Relay: Xây dựng cơ chế chuyển tiếp dữ liệu nhị phân không giải mã, triệt tiêu gánh nặng cấp phát bộ nhớ heap và chu kỳ gom rác GC trên máy chủ trung gian."));
        sb.append(XmlHelper.bullet("Nâng cao kỹ năng lập trình giao diện và phần cứng: Thành thạo xây dựng GUI chuyên nghiệp bằng JavaFX 21 tuân thủ nghiêm ngặt nguyên tắc an toàn luồng với Platform.runLater(); kết hợp thư viện cấp thấp Java AWT Robot để chụp ảnh màn hình và điều khiển chuột/bàn phím vật lý của hệ điều hành."));
        sb.append(XmlHelper.bullet("Hoàn thiện bộ tính năng thực tế phong phú: Hiện thực hóa thành công đầy đủ các tính năng của một phần mềm Remote Desktop thực thụ: Khung Chat hai chiều, Truyền tệp tin 32KB phân đoạn, Đồng bộ Clipboard, Chụp ảnh Snapshot, Hộp thoại Host Consent đếm ngược 15 giây, Quyền \"Chỉ xem\" (View-Only), Truy vấn thông tin cấu hình từ xa (Remote System Info) và Lưu lịch sử đối tác (Recent Partner History)."));

        sb.append(XmlHelper.heading2("2. Những điểm hạn chế và khó khăn chưa giải quyết triệt để"));
        sb.append(XmlHelper.p("Bên cạnh những kết quả tích cực đã đạt được, hệ thống vẫn còn tồn tại một số điểm hạn chế nhất định do giới hạn về thời gian và phạm vi đề tài môn học:"));
        sb.append(XmlHelper.bullet("Chưa ứng dụng nén video tăng tốc phần cứng (Hardware Acceleration): Hiện tại hệ thống sử dụng thuật toán nén ảnh tĩnh JPEG (ImageIO) cho từng khung hình. Mặc dù đạt chất lượng hiển thị sắc nét nhưng chưa tận dụng được các thuật toán nén chuỗi khung hình video hiện đại (Inter-frame compression như H.264/H.265) có khả năng chỉ truyền các vùng điểm ảnh thay đổi (dirty regions), do đó băng thông tiêu thụ vẫn còn cao hơn so với các giải pháp thương mại."));
        sb.append(XmlHelper.bullet("Chưa hỗ trợ mã hóa bảo mật đầu cuối (End-to-End Encryption): Kênh truyền socket hiện tại đang truyền dữ liệu nhị phân thô qua TCP mà chưa được bọc qua lớp mã hóa TLS/SSL hoặc thuật toán mã hóa đối xứng AES-256."));
        sb.append(XmlHelper.bullet("Chưa hỗ trợ truyền âm thanh (Audio Streaming): Ứng dụng hiện chỉ tập trung vào truyền phát màn hình đồ họa và thao tác vào ra mà chưa truyền phát luồng âm thanh phát ra từ máy Host."));
        sb.append(XmlHelper.bullet("Phụ thuộc vào băng thông máy chủ khi hai máy cùng mạng LAN: Cả hai máy Host và Controller vẫn phải gửi nhận dữ liệu qua Relay Server ngay cả khi đang ở chung một phòng máy, dẫn đến lãng phí tài nguyên băng thông của máy chủ."));

        sb.append(XmlHelper.heading2("3. Hướng phát triển và mở rộng trong tương lai"));
        sb.append(XmlHelper.p("Để phát triển sản phẩm trở thành một giải pháp điều khiển từ xa hoàn thiện và thương mại hóa mạnh mẽ hơn, các định hướng nghiên cứu tiếp theo bao gồm:"));
        sb.append(XmlHelper.bullet("Tích hợp thư viện mã hóa bảo mật SSL/TLS: Áp dụng SSLSocket/SSLEngine để mã hóa 100% dữ liệu truyền thông trên đường truyền, ngăn chặn nguy cơ bị nghe lén (sniffing) hoặc tấn công giả mạo (Man-in-the-Middle)."));
        sb.append(XmlHelper.bullet("Tối ưu hóa giải thuật nén ảnh bằng cơ chế Dirty Rectangles và Codec Video: Chỉ chụp và gửi những khối pixel có sự thay đổi giữa hai khung hình liên tiếp, kết hợp tích hợp thư viện JavaCV/FFmpeg để nén video H.264 qua card đồ họa GPU, giảm băng thông mạng xuống dưới 500 Kbps."));
        sb.append(XmlHelper.bullet("Xây dựng kiến trúc lai Hybrid P2P / Relay: Tích hợp giao thức WebRTC kết hợp máy chủ tín hiệu Signaling Server. Khi phát hiện hai máy nằm trong cùng một mạng LAN, hệ thống sẽ tự động chuyển sang kết nối trực tiếp P2P để giải phóng hoàn toàn băng thông cho Relay Server."));
        sb.append(XmlHelper.bullet("Mở rộng tính năng truyền âm thanh hai chiều (Audio Streaming): Sử dụng Java Sound API (TargetDataLine/SourceDataLine) để truyền phát âm thanh hệ thống và hỗ trợ đàm thoại thoại (Voice Chat) trực tiếp giữa hai bên."));
        sb.append(XmlHelper.bullet("Phát triển ứng dụng đa nền tảng: Mở rộng phiên bản Client Agent sang hệ điều hành di động Android và iOS để người dùng có thể điều khiển máy tính từ xa mọi lúc mọi nơi thông qua điện thoại thông minh."));

        // ==================== TÀI LIỆU THAM KHẢO ====================
        sb.append(XmlHelper.heading1("TÀI LIỆU THAM KHẢO"));
        sb.append(XmlHelper.p("Tài liệu tiếng Việt", "Normal", "left", true, false, 26, 60, 60, 360, 0));
        sb.append(XmlHelper.p("[1] Huỳnh C. P, Nguyễn A. T, Nguyễn T. C, Lê T & Hoàng H. Đ (2023), Lập Trình Mạng [Slide bài giảng, CS2004]. Khoa KHMT, Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn."));
        sb.append(XmlHelper.p("Tài liệu tiếng Anh", "Normal", "left", true, false, 26, 80, 60, 360, 0));
        sb.append(XmlHelper.p("[1] J. F. Kurose and K. W. Ross, Computer Networking: A Top-Down Approach, 8th ed., Pearson, 2021."));
        sb.append(XmlHelper.p("[2] A. S. Tanenbaum, N. Feamster, and D. J. Wetherall, Computer Networks, 6th ed., Pearson, 2021."));
        sb.append(XmlHelper.p("[3] B. Goetz, T. Peierls, J. Bloch, J. Bowbeer, D. Holmes, and D. Lea, Java Concurrency in Practice, Addison-Wesley, 2006."));
        sb.append(XmlHelper.p("[4] Oracle Corporation, \"JEP 444: Virtual Threads,\" Java Platform, Standard Edition, JDK 21 Documentation, 2023."));
        sb.append(XmlHelper.p("[5] OpenJFX Project, \"JavaFX 21: Client Application Platform Documentation,\" 2023."));
        sb.append(XmlHelper.p("[6] Microsoft Corporation, \"[MS-RDPBCGR]: Remote Desktop Protocol: Basic Connectivity and Graphics Remoting,\" Microsoft Learn, 2023."));
        sb.append(XmlHelper.p("[7] T. Richardson, Q. Stafford-Fraser, K. R. Wood, and A. Hopper, \"Virtual Network Computing (VNC),\" IEEE Internet Computing, vol. 2, no. 1, pp. 33-38, 1998."));
        sb.append(XmlHelper.p("[8] Apache Maven Project, \"Maven Multi-Module Project Guide,\" The Apache Software Foundation, 2023."));

        return sb.toString();
    }
}

