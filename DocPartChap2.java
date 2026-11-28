import java.util.*;

public class DocPartChap2 {

    public static String build() {
        StringBuilder sb = new StringBuilder();

        sb.append(XmlHelper.heading1("CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG"));

        // ==================== 2.1 (GIỮ NGUYÊN) ====================
        sb.append(XmlHelper.heading2("2.1. Giới thiệu sơ lược bài toán cần thực hiện"));
        sb.append(XmlHelper.p("Bài toán cốt lõi của đề tài là xây dựng một hệ thống điều khiển và hỗ trợ máy tính từ xa hoạt động ổn định trên môi trường mạng Internet toàn cầu mà không yêu cầu người dùng cuối phải am hiểu kỹ thuật mạng, không cần cấu hình địa chỉ IP tĩnh và không cần can thiệp mở cổng tường lửa trên Modem/Router (Port Forwarding). Để đạt được trải nghiệm tương đương với các phần mềm thương mại nổi tiếng như UltraViewer hay TeamViewer, hệ thống được thiết kế với hai nhóm yêu cầu cụ thể:"));

        sb.append(XmlHelper.heading3("2.1.1. Yêu cầu chức năng của hệ thống"));
        sb.append(XmlHelper.bullet("Chức năng 1 (Định danh tự động): Mỗi máy khách khi khởi động và kết nối đến Relay Server sẽ được cấp phát tự động một mã định danh duy nhất gồm 6 chữ số ngẫu nhiên (Client ID) và một mật khẩu kết nối ngẫu nhiên gồm 4 chữ số."));
        sb.append(XmlHelper.bullet("Chức năng 2 (Ghép cặp điều khiển): Người điều khiển (Controller) chỉ cần nhập ID và Mật khẩu của máy bị điều khiển (Host) để gửi yêu cầu thiết lập phiên làm việc thông qua Server."));
        sb.append(XmlHelper.bullet("Chức năng 3 (Hộp thoại xác nhận Host Consent): Chủ máy Host có quyền bật tùy chọn an toàn \"Yêu cầu xác nhận trước khi điều khiển\". Khi có yêu cầu, một hộp thoại nổi sẽ đếm ngược 15 giây với hai nút [Đồng ý] và [Từ chối]. Nếu hết 15 giây mà không có thao tác, kết nối sẽ tự động bị hủy để bảo đảm tính riêng tư."));
        sb.append(XmlHelper.bullet("Chức năng 4 (Quyền \"Chỉ xem\" - View-Only Authorization): Chủ máy Host có thể cấp quyền \"Chỉ xem màn hình\", khi đó mọi sự kiện chuột và bàn phím từ phía Controller sẽ bị vô hiệu hóa, ngăn chặn việc thao tác trái phép vào dữ liệu nhạy cảm."));
        sb.append(XmlHelper.bullet("Chức năng 5 (Truyền phát màn hình thời gian thực): Máy Host liên tục chụp ảnh màn hình, nén ảnh JPEG chất lượng 0.6f và gửi qua Server tới Controller với tốc độ ổn định 25 - 30 FPS."));
        sb.append(XmlHelper.bullet("Chức năng 6 (Điều khiển chuột và bàn phím tương tác): Cửa sổ Remote Session Stage của Controller tự động chuyển đổi tọa độ chuột từ khung nhìn hiển thị sang tọa độ thực tế của màn hình Host, gửi các sự kiện di chuột, click chuột trái/phải, cuộn bánh xe và nhấn phím để Host mô phỏng thực tế."));
        sb.append(XmlHelper.bullet("Chức năng 7 (Khung Chat trực tiếp trong phiên): Cung cấp bảng điều khiển trò chuyện hai chiều (In-Session Live Chat) để kỹ thuật viên và người dùng trao đổi tin nhắn văn bản tức thì mà không cần cài thêm phần mềm thứ ba."));
        sb.append(XmlHelper.bullet("Chức năng 8 (Truyền tệp tin theo phân đoạn 32KB): Cho phép gửi các tệp tin tài liệu, phần mềm cài đặt từ Controller sang Host thông qua cơ chế phân mảnh (Chunked File Transfer) an toàn và hiển thị thanh tiến trình."));
        sb.append(XmlHelper.bullet("Chức năng 9 (Đồng bộ bộ nhớ tạm Clipboard): Khi người dùng sao chép văn bản trên máy một bên, nội dung sẽ tự động được đồng bộ sang bộ nhớ tạm của máy đối tác."));
        sb.append(XmlHelper.bullet("Chức năng 10 (Chụp ảnh màn hình Snapshot): Nút chụp ảnh nhanh trên thanh công cụ của Controller cho phép lưu ảnh chụp màn hình đối tác tức thì vào tệp tin ảnh PNG trên máy của mình."));
        sb.append(XmlHelper.bullet("Chức năng 11 (Xem thông tin cấu hình từ xa - Remote System Info): Controller có thể truy vấn nhanh báo cáo phần cứng của Host: tên máy tính, tên người dùng, phiên bản hệ điều hành, cấu trúc CPU, dung lượng RAM trống/tổng và danh sách các ổ đĩa logic (C:, D:) kèm dung lượng còn trống."));
        sb.append(XmlHelper.bullet("Chức năng 12 (Lưu lịch sử kết nối gần đây - Recent Partner History): Tự động lưu trữ danh sách các mã ID đối tác vừa kết nối vào tệp tin cấu hình cục bộ để gợi ý cho các lần làm việc tiếp theo."));

        sb.append(XmlHelper.heading3("2.1.2. Yêu cầu phi chức năng"));
        sb.append(XmlHelper.bullet("Độ trễ truyền tải cực thấp: Tối ưu hóa luồng truyền dữ liệu để độ trễ di chuột và phản hồi thao tác dưới 50ms trong mạng LAN và dưới 100ms trên mạng diện rộng."));
        sb.append(XmlHelper.bullet("Tính ổn định và chịu tải: Server có khả năng phục vụ đồng thời hàng ngàn kết nối Client mà không gây tràn bộ nhớ, nhờ cơ chế Virtual Threads và giải thuật Zero-Parsing Relay."));
        sb.append(XmlHelper.bullet("Tính an toàn và bảo mật: Dữ liệu phiên được phân lập tuyệt đối; không lưu trữ hình ảnh hay nội dung truyền tải trên ổ đĩa máy chủ."));
        sb.append(XmlHelper.bullet("Giao diện thân thiện, hiện đại: Sử dụng JavaFX 21 với bảng màu xanh lam chuyên nghiệp, bố cục trực quan, hỗ trợ chế độ toàn màn hình (Full Screen) và thanh trạng thái nổi góc màn hình (Host Overlay)."));

        // ==================== 2.2 (CẬP NHẬT MÔ HÌNH TỔNG QUÁT) ====================
        sb.append(XmlHelper.heading2("2.2. Mô hình tổng quát của hệ thống qua Central Relay Server"));
        sb.append(XmlHelper.p("Trong môi trường thực tế, phần lớn người dùng đều kết nối Internet thông qua các thiết bị phát Wi-Fi hoặc Router băng thông rộng được trang bị tính năng dịch chuyển địa chỉ mạng NAT và tường lửa đối xứng. Khi máy Host và máy Controller nằm ở hai mạng LAN khác nhau, kết nối ngang hàng P2P trực tiếp sẽ bị các lớp NAT/Firewall chặn lại nếu người dùng không tự cấu hình mở cổng trên Modem (Port Forwarding)."));
        sb.append(XmlHelper.p("Để khắc phục hoàn toàn rào cản đó, hệ thống sử dụng kiến trúc Central Relay Server (Hình 2.1) bao gồm 3 thành phần chính được xây dựng trên nền tảng Java 21 LTS và giao thức TCP/IPv4:"));
        sb.append(XmlHelper.bullet("Central Relay Server (Module rdp-relay-server): Triển khai trên máy chủ có địa chỉ IP công khai (Public IP/VPS), sử dụng java.net.ServerSocket lắng nghe tại cổng TCP 9000. Máy chủ tận dụng cơ chế đa luồng Java 21 Virtual Threads để tiếp nhận hàng ngàn kết nối đồng thời, quản lý bảng định danh phiên RelaySession và vận hành cơ chế Zero-Parsing Relay chuyển tiếp nguyên vẹn luồng byte thô giữa hai đầu."));
        sb.append(XmlHelper.bullet("Controller Agent (Module rdp-client-agent): Đóng vai trò máy điều khiển nằm sau mạng cục bộ LAN 1 (NAT/Firewall 1). Sử dụng JavaFX 21 xây dựng giao diện hiển thị ảnh màn hình, giải mã luồng ảnh JPEG trên luồng nền, bắt sự kiện chuột/bàn phím theo tọa độ chuẩn hóa (ratioX, ratioY) cùng các công cụ hỗ trợ (Chat, Truyền file 32KB, Clipboard, Snapshot, System Info)."));
        sb.append(XmlHelper.bullet("Host Agent (Module rdp-client-agent): Đóng vai trò máy bị điều khiển nằm sau mạng cục bộ LAN 2 (NAT/Firewall 2). Sử dụng thư viện java.awt.Robot để chụp ảnh màn hình định kỳ (~25-30 FPS), nén bằng ImageIO JPEG chất lượng 0.6f và thực thi lại các thao tác chuột/phím nhận được. Bảo mật được kiểm soát chặt chẽ qua hộp thoại Host Consent đếm ngược 15 giây, chế độ Chỉ xem (View-Only) và thanh trạng thái nổi HostOverlay."));
        sb.append(XmlHelper.bullet("Giao thức & Cơ chế liên lạc (Module rdp-common): Cả Host và Controller đều chủ động khởi tạo kết nối đi ra ngoài (Outbound TCP Socket Connection) qua Router/NAT tới cổng 9000 của Relay Server với cấu hình TCP_NODELAY = true (tắt thuật toán Nagle) và Keep-Alive = true. Toàn bộ thông điệp trao đổi hai chiều sử dụng khung gói tin nhị phân Packet Framing ([1 byte PacketType] + [4 byte Payload Length] + [N byte Payload]) thông qua DataInputStream.readFully() để bảo đảm tính tin cậy, chống dính gói và vỡ gói trên dòng byte TCP."));

        sb.append(XmlHelper.image("rId12", 5400000, 2469000, 3, "Hình 2.1. Sơ đồ kiến trúc tổng quát hệ thống Remote Desktop qua Central Relay Server"));
        sb.append(XmlHelper.image("rId13", 5400000, 3180000, 4, "Hình 2.2. Bảng đối chiếu mô hình 7 tầng OSI và mô hình 4 tầng TCP/IP ánh xạ vào hệ thống Remote Desktop"));

        // ==================== 2.3 PHÂN TÍCH THIẾT KẾ HƯỚNG ĐỐI TƯỢNG ====================
        sb.append(XmlHelper.heading2("2.3. Phân tích thiết kế hướng đối tượng lồng ghép mô hình 7 tầng"));

        sb.append(XmlHelper.heading3("2.3.1. Phân tích tương tác liên lạc 7 tầng giữa các máy ở xa nhau"));
        sb.append(XmlHelper.p("Để làm nổi bật tính ứng dụng của môn học Lập trình mạng kết hợp với phương pháp Phân tích Thiết kế Hướng đối tượng (OOAD), quá trình hai máy tính Host và Controller ở xa nhau liên lạc và trao đổi thông điệp qua Central Relay Server được phân tích bài bản xuyên suốt 7 tầng của mô hình tham chiếu OSI (như đã ánh xạ trực quan tại Hình 2.2):"));

        sb.append(XmlHelper.p("1. Tầng Ứng dụng (Application Layer):"));
        sb.append(XmlHelper.bullet("Tại máy Host: Tác vụ ScreenCaptureTask chụp màn hình và đóng gói vào đối tượng ScreenFramePayload; khi có tin nhắn trò chuyện hoặc thông tin máy, các lớp ChatMessagePayload, SystemInfoResponsePayload được khởi tạo."));
        sb.append(XmlHelper.bullet("Tại máy Controller: Lớp RemoteSessionStage bắt các sự kiện người dùng và đóng gói vào đối tượng MouseEventPayload, KeyEventPayload hoặc FileTransferPayload."));

        sb.append(XmlHelper.p("2. Tầng Trình diễn (Presentation Layer):"));
        sb.append(XmlHelper.bullet("Thực hiện nén dữ liệu: Hình ảnh đồ họa BufferedImage được nén sang định dạng mảng byte JPEG với chất lượng 0.6f thông qua ImageIO nhằm tối ưu băng thông đường truyền."));
        sb.append(XmlHelper.bullet("Thực hiện tuần tự hóa nhị phân: Các thuộc tính hướng đối tượng (tọa độ chuẩn hóa ratioX, ratioY, mã phím keyCode, chuỗi văn bản UTF-8) được ghi tuần tự thành mảng byte thông qua ByteArrayOutputStream và DataOutputStream."));

        sb.append(XmlHelper.p("3. Tầng Phiên (Session Layer):"));
        sb.append(XmlHelper.bullet("Quản lý vòng đời phiên làm việc: Lớp RelaySession trên Server ghép cặp định danh hai đối tượng ClientHandler đại diện cho Host và Controller."));
        sb.append(XmlHelper.bullet("Duy trì trạng thái phiên: Quản lý tính hợp lệ của ID 6 chữ số và mật khẩu 4 chữ số, giám sát trạng thái chấp thuận của hộp thoại Host Consent và quyền View-Only."));

        sb.append(XmlHelper.p("4. Tầng Giao vận (Transport Layer):"));
        sb.append(XmlHelper.bullet("Kỹ thuật đóng khung gói tin: Lớp PacketWriter đóng khung tiêu đề 5 byte ([1 byte Type] + [4 byte Length]) trước khi đẩy vào luồng TCP Socket."));
        sb.append(XmlHelper.bullet("Bảo đảm truyền tải tin cậy: Giao thức TCP đảm bảo các mảng byte đến nơi đầy đủ, đúng thứ tự; cờ TCP_NODELAY loại bỏ độ trễ đệm do thuật toán Nagle."));

        sb.append(XmlHelper.p("5. Tầng Mạng (Network Layer):"));
        sb.append(XmlHelper.bullet("Định tuyến các gói tin IPv4 chứa dữ liệu TCP từ mạng LAN của Host qua Router/NAT tới địa chỉ IP công khai của Relay Server, và từ Relay Server tới mạng LAN của Controller."));

        sb.append(XmlHelper.p("6. Tầng Liên kết dữ liệu & 7. Tầng Vật lý (Data Link & Physical Layers):"));
        sb.append(XmlHelper.bullet("Các card mạng (NIC) đóng gói khung tin Ethernet / Wi-Fi kèm địa chỉ MAC, kiểm tra lỗi CRC và chuyển đổi dòng bit nhị phân thành xung điện hoặc sóng vô tuyến 2.4GHz / 5GHz truyền trên hạ tầng mạng."));

        // ==================== 2.3.2 USE CASE DIAGRAM ====================
        sb.append(XmlHelper.heading3("2.3.2. Thiết kế Ca sử dụng (Use Case Diagram)"));
        sb.append(XmlHelper.p("Hệ thống bao gồm 3 tác nhân chính (Actors) tương tác với biên hệ thống như minh họa trong Biểu đồ Ca sử dụng chuẩn UML (Hình 2.3):"));
        sb.append(XmlHelper.bullet("Tác nhân Quản trị viên (Admin Server): Khởi động/dừng Relay Server, giám sát danh sách Client đang trực tuyến, theo dõi lưu lượng băng thông phiên và chủ động ngắt phiên bắt buộc khi cần thiết."));
        sb.append(XmlHelper.bullet("Tác nhân Host (Máy bị điều khiển): Đăng ký nhận ID 6 số và mật khẩu, thực hiện xác nhận quyền truy cập qua hộp thoại Host Consent 15s, chia sẻ màn hình, thiết lập chế độ Chỉ xem (View-Only), chat/nhận file và ngắt phiên chia sẻ."));
        sb.append(XmlHelper.bullet("Tác nhân Controller (Máy điều khiển): Đăng ký nhận ID, gửi yêu cầu ghép cặp tới đối tác, điều khiển chuột và bàn phím, gửi tệp tin 32KB, nhắn tin Chat, đồng bộ Clipboard, truy vấn thông tin hệ thống và chụp ảnh Snapshot."));

        sb.append(XmlHelper.p("Các mối quan hệ mở rộng và bao hàm chuẩn UML được đặc tả chi tiết trong sơ đồ bao gồm:"));
        sb.append(XmlHelper.bullet("Quan hệ «include» (Bắt buộc bao hàm): Ca sử dụng \"Yêu cầu ghép cặp điều khiển\" luôn bao hàm \"Xác thực ID & Mật khẩu\" để bảo đảm tính hợp lệ trước khi tạo phiên; ca sử dụng \"Điều khiển máy tính từ xa\" luôn bao hàm \"Chia sẻ & Chiếu màn hình\" làm nền tảng hiển thị."));
        sb.append(XmlHelper.bullet("Quan hệ «extend» (Mở rộng theo điều kiện/nhu cầu): Ca sử dụng \"Xác nhận quyền truy cập (Host Consent 15s)\" mở rộng cho \"Yêu cầu ghép cặp\" khi chủ máy kích hoạt bảo mật xác nhận; \"Bật chế độ Chỉ xem (View-Only)\" mở rộng cho \"Chia sẻ & Chiếu màn hình\"; các tính năng \"Điều khiển Chuột & Bàn phím\", \"Chat trực tiếp, Truyền File 32KB & Sync Clipboard\" và \"Truy vấn System Info & Chụp Snapshot\" mở rộng cho phiên \"Điều khiển máy tính từ xa\"."));

        sb.append(XmlHelper.image("rId15", 5400000, 3410000, 5, "Hình 2.3. Biểu đồ Ca sử dụng tổng quát của hệ thống (Use Case Diagram)"));

        sb.append(XmlHelper.tableCaption("Bảng 2.1. Danh sách các ca sử dụng chính trong hệ thống"));
        String[] ucHeaders = {"Mã Ca sử dụng", "Tên Ca sử dụng", "Tác nhân chính", "Mô tả tóm tắt nội dung nghiệp vụ"};
        int[] ucWidths = {1800, 2600, 2000, 3572};
        List<String[]> ucRows = new ArrayList<>();
        ucRows.add(new String[]{"UC-01", "Đăng ký kết nối", "Host & Controller", "Kết nối Socket TCP tới Server:9000, nhận mã 6 số và mật khẩu 4 số"});
        ucRows.add(new String[]{"UC-02", "Yêu cầu ghép cặp ĐK", "Controller", "Nhập ID, mật khẩu đối tác; bắt buộc đi qua bước Xác thực («include»)"});
        ucRows.add(new String[]{"UC-03", "Xác nhận Host Consent", "Host", "Mở rộng («extend»): Bật popup đếm ngược 15s chọn Đồng ý hoặc Từ chối"});
        ucRows.add(new String[]{"UC-04", "Chia sẻ & Chiếu màn hình", "Host", "Chụp màn hình bằng AWT Robot, nén JPEG 0.6f gửi liên tục qua Server"});
        ucRows.add(new String[]{"UC-05", "Bật chế độ Chỉ xem", "Host", "Mở rộng («extend»): Khóa thao tác chuột/phím từ Controller, chỉ cho phép xem"});
        ucRows.add(new String[]{"UC-06", "Điều khiển Chuột & Phím", "Controller", "Bắt tọa độ chuột (ratioX, ratioY) và mã phím gửi sang Host mô phỏng"});
        ucRows.add(new String[]{"UC-07", "Chat, File 32KB & Clipboard", "Host & Controller", "Nhắn tin hai chiều, gửi tệp tin phân mảnh 32KB và đồng bộ Clipboard"});
        ucRows.add(new String[]{"UC-08", "System Info & Snapshot", "Controller", "Truy vấn thông số phần cứng OS/CPU/RAM/Disk của Host và lưu ảnh PNG"});
        ucRows.add(new String[]{"UC-09", "Ngắt phiên kết nối", "Host & Controller", "Chủ động dừng phiên làm việc, dọn dẹp luồng và quay về trạng thái IDLE"});
        ucRows.add(new String[]{"UC-10", "Quản trị Relay Server", "Admin Server", "Khởi động/dừng Server, giám sát danh sách Client, băng thông và ngắt phiên"});
        sb.append(XmlHelper.table(ucHeaders, ucWidths, ucRows));

        // ==================== 2.3.3 SEQUENCE DIAGRAMS (SAU KHI XÓA 2.3.3 CŨ) ====================
        sb.append(XmlHelper.heading3("2.3.3. Thiết kế biểu đồ tuần tự (Sequence Diagrams)"));
        sb.append(XmlHelper.p("Để làm rõ trình tự trao đổi thông điệp theo thời gian giữa ba thực thể ControllerAgent, RelayServer và HostAgent, luồng hoạt động của hệ thống được mô hình hóa thông qua 3 biểu đồ tuần tự chuẩn UML (Hình 2.4, Hình 2.5 và Hình 2.6):"));

        sb.append(XmlHelper.p("1. Biểu đồ tuần tự quá trình Đăng ký, Ghép cặp và Xác nhận Host Consent 15s (Hình 2.4): Thể hiện quy trình hai máy đăng ký ID/Mật khẩu, Controller gửi yêu cầu kết nối, RelayServer kiểm tra hợp lệ qua khối rẽ nhánh (alt) và phía Host xử lý hộp thoại xác nhận đếm ngược 15 giây trước khi phát màn hình."));
        sb.append(XmlHelper.image("rId16", 5400000, 3430000, 6, "Hình 2.4. Biểu đồ Tuần tự quá trình đăng ký, ghép cặp và xác nhận quyền điều khiển Host Consent"));

        sb.append(XmlHelper.p("2. Biểu đồ tuần tự luồng Truyền màn hình & Điều khiển Chuột/Phím (Hình 2.5): Minh họa vòng lặp (loop) truyền phát khung ảnh SCREEN_FRAME nén JPEG 0.6f từ Host qua cơ chế Zero-Parsing Relay trên Server tới Controller, song song với luồng phản hồi sự kiện chuột/phím kèm bước kiểm tra chế độ Chỉ xem (View-Only)."));
        sb.append(XmlHelper.image("rId17", 5400000, 3101000, 7, "Hình 2.5. Biểu đồ Tuần tự luồng truyền màn hình và điều khiển chuột/phím qua Zero-Parsing Relay"));

        sb.append(XmlHelper.p("3. Biểu đồ tuần tự các chức năng mở rộng (Hình 2.6): Mô tả chi tiết luồng tương tác của tính năng Chat trực tiếp hai chiều, Đồng bộ Clipboard, cơ chế cắt nhỏ tệp tin thành từng đoạn 32 KB (START -> loop CHUNK -> COMPLETE) và truy vấn cấu hình phần cứng đối tác từ xa."));
        sb.append(XmlHelper.image("rId18", 5400000, 3138000, 8, "Hình 2.6. Biểu đồ Tuần tự các chức năng mở rộng: Truyền File, Chat, Clipboard và Truy vấn Hệ thống"));

        // ==================== 2.3.4 ACTIVITY DIAGRAM (THAY CHO CLASS DIAGRAM) ====================
        sb.append(XmlHelper.heading3("2.3.4. Thiết kế biểu đồ hoạt động (Activity Diagram)"));
        sb.append(XmlHelper.p("Nhằm mô tả toàn bộ dòng chảy nghiệp vụ và sự phối hợp xử lý đồng thời giữa các thành phần phần mềm, Biểu đồ Hoạt động tổng thể (Activity Diagram - Hình 2.7) được thiết kế theo kiến trúc 3 làn phân chia trách nhiệm (Swimlanes) gồm: Controller Agent, Central Relay Server và Host Agent:"));

        sb.append(XmlHelper.bullet("Giai đoạn Khởi tạo & Đăng ký: Khi mở ứng dụng, Controller Agent thiết lập kết nối TCP Socket tới cổng 9000 của Central Relay Server và gửi yêu cầu REGISTER_REQ. Server tiếp nhận trên một Java 21 Virtual Thread độc lập, cấp phát mã ID 6 chữ số cùng mật khẩu 4 chữ số và phản hồi lại Client."));
        sb.append(XmlHelper.bullet("Giai đoạn Xác thực & Ghép cặp: Controller nhập ID và mật khẩu đối tác để gửi yêu cầu kết nối (CONNECT_REQ). Tại nút rẽ nhánh kiểm tra hợp lệ trên Relay Server, nếu sai mật khẩu hoặc đối tác đang bận, Server trả lỗi để Controller thử lại; ngược lại Server tạo đối tượng RelaySession ghép cặp hai máy và thông báo CONNECT_RES."));
        sb.append(XmlHelper.bullet("Giai đoạn Kiểm tra bảo mật Host Consent: Phía Host Agent kiểm tra tùy chọn yêu cầu xác nhận. Nếu được bật, Host mở hộp thoại đếm ngược 15 giây chờ chủ máy quyết định. Nếu chủ máy từ chối hoặc hết 15 giây, phiên bị hủy bỏ và Server đẩy thông báo DISCONNECT về Controller để kết thúc luồng."));
        sb.append(XmlHelper.bullet("Giai đoạn Thực thi song song (Fork Synchronization Bar): Khi phiên được chấp thuận, hệ thống phân nhánh thực hiện đồng thời hai luồng xử lý xuyên suốt: (1) Luồng hình ảnh - Host chụp màn hình bằng AWT Robot, nén JPEG 0.6f gửi liên tục 30 FPS qua Zero-Parsing Relay để Controller giải mã trên luồng nền và cập nhật giao diện JavaFX; (2) Luồng tương tác - Controller gửi sự kiện chuột/phím, chat, truyền file 32KB hoặc truy vấn hệ thống qua Zero-Parsing Relay sang Host, nơi Host kiểm tra chế độ View-Only trước khi thực thi mô phỏng bằng AWT Robot."));
        sb.append(XmlHelper.bullet("Giai đoạn Kết thúc phiên (Join Synchronization Bar): Bất kỳ khi nào một bên bấm nút Ngắt kết nối, Dừng chia sẻ hoặc xảy ra sự cố đứt mạng, luồng hoạt động hợp nhất tại thanh Join để Server gửi gói DISCONNECT tới cả hai phía, hủy phiên RelaySession và đưa Host lẫn Controller trở về trạng thái rảnh (IDLE) an toàn."));

        sb.append(XmlHelper.image("rId19", 5400000, 3946000, 9, "Hình 2.7. Biểu đồ Hoạt động tổng thể của hệ thống (Activity Diagram)"));

        // ==================== 2.3.5 STATE MACHINE DIAGRAM ====================
        sb.append(XmlHelper.heading3("2.3.5. Thiết kế máy trạng thái phiên làm việc (State Machine)"));
        sb.append(XmlHelper.p("Vòng đời hoạt động của mỗi Client Agent và trạng thái phiên làm việc trên Relay Server được quản lý chặt chẽ theo mô hình Máy trạng thái hữu hạn (State Machine Diagram - Hình 2.8), bảo đảm chuyển tiếp nhất quán giữa 5 trạng thái chính kèm các hành động khởi tạo (entry) và thực thi liên tục (do):"));

        sb.append(XmlHelper.image("rId20", 5400000, 2869000, 10, "Hình 2.8. Biểu đồ Máy trạng thái phiên kết nối và tiến trình điều khiển từ xa"));

        sb.append(XmlHelper.tableCaption("Bảng 2.2. Bảng chuyển trạng thái của Client và Session"));
        String[] smHeaders = {"Trạng thái nguồn", "Sự kiện kích hoạt (Event)", "Hành động xử lý (Action)", "Trạng thái đích"};
        int[] smWidths = {2200, 2600, 2800, 2372};
        List<String[]> smRows = new ArrayList<>();
        smRows.add(new String[]{"DISCONNECTED", "Khởi động & Kết nối Server", "Mở Socket TCP tới Server:9000, gửi REGISTER_REQ", "IDLE (ONLINE)"});
        smRows.add(new String[]{"IDLE (ONLINE)", "Nhận CONNECT_REQ [Consent = true]", "Bật hộp thoại HostConsentDialog đếm ngược 15s", "WAITING_CONSENT"});
        smRows.add(new String[]{"IDLE (ONLINE)", "Nhận CONNECT_REQ [Consent = false]", "Bật HostOverlay & ScreenCaptureTask trực tiếp", "BEING_CONTROLLED"});
        smRows.add(new String[]{"WAITING_CONSENT", "Chủ máy nhấn [Đồng ý]", "Gửi SESSION_PERMISSION(granted), bật chụp màn hình", "BEING_CONTROLLED"});
        smRows.add(new String[]{"WAITING_CONSENT", "Hết 15s hoặc nhấn [Từ chối]", "Gửi gói tin DISCONNECT hủy yêu cầu ghép cặp", "IDLE (ONLINE)"});
        smRows.add(new String[]{"IDLE (ONLINE)", "Gửi CONNECT_REQ được chấp thuận", "Mở RemoteSessionStage, giải mã khung hình nhận được", "CONTROLLING"});
        smRows.add(new String[]{"BEING_CONTROLLED", "Nhận DISCONNECT hoặc [Dừng chia sẻ]", "Dừng ScreenCaptureTask, ẩn HostOverlay", "IDLE (ONLINE)"});
        smRows.add(new String[]{"CONTROLLING", "Nhấn [Ngắt kết nối] hoặc DISCONNECT", "Đóng cửa sổ RemoteSessionStage, giải phóng luồng", "IDLE (ONLINE)"});
        smRows.add(new String[]{"IDLE (ONLINE)", "Mất mạng hoặc Dừng Server", "Đóng Socket TCP và thiết lập lại giao diện MainStage", "DISCONNECTED"});
        sb.append(XmlHelper.table(smHeaders, smWidths, smRows));

        // ==================== 2.4 ZERO-PARSING RELAY ====================
        sb.append(XmlHelper.heading2("2.4. Thiết kế xử lý đồng thời và cơ chế Zero-Parsing Relay"));
        sb.append(XmlHelper.p("Một trong những đóng góp kỹ thuật nổi bật nhất của đề tài là việc loại bỏ hoàn toàn hiện tượng quá tải máy chủ thông qua cơ chế Zero-Parsing Relay:"));
        sb.append(XmlHelper.p("Trong các hệ thống relay thông thường, máy chủ nhận gói tin từ máy gửi, thực hiện giải mã (deserialize) mảng byte thành đối tượng Java, trích xuất dữ liệu, sau đó lại tuần tự hóa (serialize) trở lại thành mảng byte để gửi cho máy nhận. Việc giải mã và cấp phát hàng triệu đối tượng trong bộ nhớ heap của máy chủ liên tục ở tốc độ 30 FPS sẽ gây ra hiện tượng tràn bộ nhớ và kích hoạt bộ gom rác Garbage Collector (GC Stop-The-World), làm máy chủ bị đơ giật nghiêm trọng."));
        sb.append(XmlHelper.p("Giải pháp Zero-Parsing Relay giải quyết triệt để vấn đề này:"));
        sb.append(XmlHelper.bullet("Đối với các gói tin dữ liệu thời gian thực như SCREEN_FRAME, MOUSE_EVENT, KEY_EVENT, CHAT_MESSAGE, FILE_TRANSFER hay SYSTEM_INFO, luồng xử lý ClientHandler trên Virtual Thread chỉ đọc đúng 5 byte tiêu đề để xác định loại gói tin và chiều dài Payload Length."));
        sb.append(XmlHelper.bullet("Sau đó, Server cấp phát một mảng byte trung gian byte[] payload = new byte[length] và gọi readFully(payload) từ luồng nhập của Client gửi, rồi lập tức gọi thẳng writePacket() sang luồng xuất của Client đối tác mà không hề chuyển đổi hay giải mã nội dung bên trong."));
        sb.append(XmlHelper.bullet("Đồng thời, Server chỉ tăng biến đếm tích lũy byte truyền tải (relayedBytes) trong đối tượng RelaySession để phục vụ việc hiển thị băng thông giám sát trên Server Dashboard."));
        sb.append(XmlHelper.bullet("Nhờ đó, tải CPU của Relay Server luôn duy trì ở mức xấp xỉ 1 - 2%, tốc độ chuyển tiếp đạt đến giới hạn vật lý của card mạng, và máy chủ có thể phục vụ song song hàng ngàn phiên làm việc cùng lúc mà không gặp bất kỳ hiện tượng nghẽn cổ chai nào."));

        // ==================== 2.5 BẢO MẬT & LỖI MẠNG ====================
        sb.append(XmlHelper.heading2("2.5. Thiết kế cơ chế bảo mật, phân quyền và xử lý lỗi mạng"));
        sb.append(XmlHelper.p("Để bảo vệ an toàn tối đa cho máy tính của người dùng trong quá trình bị điều khiển từ xa, hệ thống tích hợp các cơ chế bảo mật đa tầng:"));
        sb.append(XmlHelper.bullet("Bảo mật mật khẩu ngẫu nhiên: Mật khẩu kết nối gồm 4 chữ số được sinh ngẫu nhiên tại mỗi phiên làm việc. Người dùng có thể nhấn nút [Đổi mật khẩu mới] bất kỳ lúc nào để vô hiệu hóa ngay lập tức các phiên kết nối trước đó."));
        sb.append(XmlHelper.bullet("Cơ chế xác nhận chủ động (Host Consent): Cho phép chủ máy Host kiểm soát tuyệt đối việc ai được phép truy cập vào máy tính của mình. Ngay cả khi đối tác nhập đúng mật khẩu, nếu không được sự đồng ý trực tiếp của người ngồi trước máy Host trong vòng 15 giây, phiên điều khiển sẽ không bao giờ được thiết lập."));
        sb.append(XmlHelper.bullet("Phân quyền \"Chỉ xem\" (View-Only Authorization): Ngăn chặn triệt để nguy cơ kẻ xấu lợi dụng quyền điều khiển để xóa dữ liệu hoặc cài đặt mã độc. Khi bật tùy chọn này, HostInputExecutor sẽ bỏ qua toàn bộ sự kiện chuột và bàn phím gửi đến."));
        sb.append(XmlHelper.bullet("Thanh trạng thái nổi (Host Overlay) góc màn hình: Trong suốt quá trình máy Host bị điều khiển, một thanh thông báo nhỏ luôn hiển thị cố định ở góc dưới bên phải màn hình thông báo rõ ID của đối tác đang điều khiển, kèm theo nút bấm khẩn cấp [Dừng chia sẻ] màu đỏ giúp chủ máy giành lại quyền kiểm soát máy tính tức thì."));
        sb.append(XmlHelper.bullet("Cơ chế dọn dẹp tài nguyên khi mất mạng (Graceful Resource Teardown): Khi một trong hai bên bị đứt cáp mạng hoặc tắt máy đột ngột, ngoại lệ SocketException hoặc EOFException sẽ lập tức kích hoạt khối finally trên ClientHandler để hủy ghép cặp phiên, giải phóng bộ đệm và gửi thông báo DISCONNECT tới phía còn lại."));

        // ==================== 2.6 TÓM TẮT CHƯƠNG 2 ====================
        sb.append(XmlHelper.heading2("2.6. Tóm tắt chương 2"));
        sb.append(XmlHelper.p("Chương 2 đã hoàn thành toàn diện việc phân tích và thiết kế hệ thống Remote Desktop qua Central Relay Server: từ đặc tả bài toán thực tế, mô hình kiến trúc tổng quát vượt NAT qua giao thức TCP, phân tích hướng đối tượng liên lạc 7 tầng, thiết kế ca sử dụng kèm quan hệ include/extend, 3 biểu đồ tuần tự chi tiết, biểu đồ hoạt động 3 làn xử lý, máy trạng thái phiên kết nối, đến giải thuật Zero-Parsing Relay và cơ chế bảo mật Host Consent 15s. Toàn bộ thiết kế này là cơ sở vững chắc cho phần cài đặt và kiểm thử ở Chương 3."));

        return sb.toString();
    }
}
