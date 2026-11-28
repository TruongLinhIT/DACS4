import java.util.*;

public class DocPartIntroAndChap1 {

    public static String build() {
        StringBuilder sb = new StringBuilder();

        // ==================== MỞ ĐẦU ====================
        sb.append(XmlHelper.heading1("MỞ ĐẦU"));

        sb.append(XmlHelper.heading2("1. Bối cảnh ra đời và lý do chọn đề tài"));
        sb.append(XmlHelper.p("Trong bối cảnh kỷ nguyên số bùng nổ cùng với sự phát triển mạnh mẽ của xu hướng làm việc từ xa (Work From Home) và đào tạo trực tuyến (E-Learning), nhu cầu tương tác, truy cập và hỗ trợ kỹ thuật máy tính từ xa ngày càng trở nên cấp thiết hơn bao giờ hết. Khi gặp phải sự cố phần mềm, lỗi hệ điều hành hoặc cần chia sẻ dữ liệu gấp, người sử dụng thông thường rất khó có thể tự mô tả chính xác vấn đề hoặc tự khắc phục nếu không có sự can thiệp trực tiếp từ các chuyên viên kỹ thuật công nghệ thông tin (IT Helpdesk)."));
        sb.append(XmlHelper.p("Để giải quyết bài toán trên, các phần mềm điều khiển máy tính từ xa chuyên nghiệp như TeamViewer, UltraViewer hay AnyDesk đã ra đời và chứng minh được giá trị to lớn trong đời sống xã hội. Tuy nhiên, các giải pháp thương mại này thường đòi hỏi chi phí bản quyền đắt đỏ đối với doanh nghiệp, hoặc bị giới hạn thời gian kết nối nghiêm ngặt đối với phiên bản miễn phí. Quan trọng hơn, đối với sinh viên ngành Công nghệ thông tin, việc thấu hiểu tường tận nguyên lý hoạt động bên dưới, cơ chế đóng gói thông điệp nhị phân, xử lý truyền phát luồng dữ liệu (streaming) và kỹ thuật xuyên thủng rào cản tường lửa mạng riêng (NAT/Firewall Traversal) là một cơ hội tuyệt vời để củng cố và nâng cao toàn diện kiến thức chuyên môn về Lập trình mạng."));
        sb.append(XmlHelper.p("Xuất phát từ nhu cầu thực tiễn đó, đề tài \"Xây dựng hệ thống Remote Desktop qua Central Relay Server bằng Java\" được lựa chọn nhằm hiện thực hóa một ứng dụng điều khiển máy tính từ xa hoàn chỉnh, đóng vai trò như một \"UltraViewer thu nhỏ\", tích hợp đầy đủ các tính năng thực tế phục vụ học tập, hỗ trợ kỹ thuật và cộng tác làm việc."));
        
        sb.append(XmlHelper.bullet("Đối tượng sử dụng: Giảng viên, sinh viên học tập môn Lập trình mạng; kỹ thuật viên IT hỗ trợ người dùng; người dùng cá nhân cần quản trị máy tính từ xa."));
        sb.append(XmlHelper.bullet("Mục đích sử dụng: Quan sát màn hình theo thời gian thực; điều khiển thao tác chuột và bàn phím; nhắn tin trao đổi trực tiếp trong phiên; truyền tệp tin phân đoạn an toàn; đồng bộ bộ nhớ tạm (Clipboard); chụp nhanh màn hình đối tác; truy vấn cấu hình máy tính từ xa."));
        sb.append(XmlHelper.bullet("Hướng phát triển: Nâng cấp giải thuật nén thích ứng theo băng thông (Adaptive Bitrate), mã hóa bảo mật đầu cuối (End-to-End Encryption bằng TLS/AES), mở rộng sang giao thức WebRTC khi kết nối nội bộ LAN và phát triển ứng dụng điều khiển trên thiết bị di động (Android)."));

        sb.append(XmlHelper.heading2("2. Mục tiêu và nhiệm vụ nghiên cứu"));
        sb.append(XmlHelper.p("Mục tiêu bao quát của đề tài là xây dựng một hệ sinh thái phần mềm hoàn chỉnh, cho phép thiết lập phiên kết nối điều khiển máy tính từ xa hai chiều giữa hai máy tính nằm ở các mạng cục bộ khác nhau qua mạng Internet, đảm bảo tốc độ phản hồi mượt mà, độ trễ thấp và giao diện thân thiện."));
        sb.append(XmlHelper.p("Để hoàn thành mục tiêu nêu trên, các nhiệm vụ cụ thể được đặt ra bao gồm:"));
        sb.append(XmlHelper.bullet("Nhiệm vụ 1: Nghiên cứu chuyên sâu mô hình 7 tầng OSI, mô hình 4 tầng TCP/IP và nguyên lý lập trình Socket với giao thức TCP."));
        sb.append(XmlHelper.bullet("Nhiệm vụ 2: Thiết kế và hiện thực hóa giao thức nhị phân tối ưu (Packet Framing) với 14 loại thông điệp, giải quyết triệt để hiện tượng dính gói và vỡ gói dữ liệu trên đường truyền mạng TCP."));
        sb.append(XmlHelper.bullet("Nhiệm vụ 3: Thiết kế máy chủ chuyển tiếp trung tâm (Central Relay Server) ứng dụng cơ chế Virtual Threads trên Java 21 LTS và giải thuật chuyển tiếp dữ liệu không giải mã (Zero-Parsing Relay) giúp máy chủ chịu tải cực cao với lượng tài nguyên CPU/RAM tối thiểu."));
        sb.append(XmlHelper.bullet("Nhiệm vụ 4: Phát triển ứng dụng khách tích hợp đồng thời hai vai trò Host và Controller (Client Agent) bằng framework JavaFX 21 hiện đại, kết hợp Java AWT Robot để chụp ảnh màn hình và mô phỏng sự kiện chuột/phím."));
        sb.append(XmlHelper.bullet("Nhiệm vụ 5: Tích hợp đầy đủ nhóm tính năng thực tế: Khung Chat trực tiếp, Truyền file 32KB phân đoạn, Đồng bộ Clipboard, Chụp ảnh Snapshot, Hộp thoại xác nhận kết nối đếm ngược 15 giây (Host Consent), Quyền \"Chỉ xem\" (View-Only), Xem thông tin máy đối tác (Remote System Info) và Lưu lịch sử đối tác (Recent Partner History)."));
        sb.append(XmlHelper.bullet("Nhiệm vụ 6: Tiến hành kiểm thử toàn diện các ca chức năng và đo đạc thực nghiệm các chỉ số hiệu năng (FPS, độ trễ, băng thông mạng)."));

        sb.append(XmlHelper.heading2("3. Đối tượng, phạm vi và phương pháp tiếp cận"));
        sb.append(XmlHelper.p("Đối tượng nghiên cứu của đồ án là các kỹ thuật lập trình mạng socket trên nền tảng Java, mô hình điều phối kết nối tập trung Client-Server, cơ chế quản lý luồng đồng thời ảo (Virtual Threads), các giải thuật nén ảnh luồng đồ họa, và phương pháp phân tích thiết kế hệ thống hướng đối tượng (OOAD) lồng ghép qua 7 tầng truyền thông."));
        sb.append(XmlHelper.p("Phạm vi nghiên cứu: Đề tài tập trung triển khai và kiểm thử hệ thống trong môi trường mạng nội bộ (LAN) tại phòng máy trường đại học cũng như môi trường mạng diện rộng (WAN/Internet) thông qua máy chủ Relay Server. Hệ thống hỗ trợ hoàn hảo hệ điều hành phổ biến Windows 10/11."));
        sb.append(XmlHelper.p("Phương pháp tiếp cận: Kết hợp nghiên cứu lý thuyết nền tảng về mạng máy tính với phương pháp phát triển phần mềm lặp (iterative development). Đề tài sử dụng mô hình kiến trúc phân tán Maven Multi-Module, kết hợp các công cụ đo đạc thực nghiệm để đánh giá và tối ưu hóa hiệu năng truyền dữ liệu."));

        sb.append(XmlHelper.heading2("4. Đóng góp và ý nghĩa thực tiễn của đề tài"));
        sb.append(XmlHelper.p("Về mặt học thuật, đồ án cung cấp một tài liệu phân tích thiết kế hệ thống bài bản, thể hiện rõ nét mối liên hệ giữa các khái niệm lý thuyết trừu tượng của môn Lập trình mạng (mô hình OSI, phân mảnh gói tin, socket buffer) với việc triển khai các dòng mã nguồn thực tế bằng ngôn ngữ Java 21 hiện đại."));
        sb.append(XmlHelper.p("Về mặt ứng dụng thực tiễn, sản phẩm được đóng gói thành các tệp tin thực thi độc lập, có thể đưa vào sử dụng ngay tại các phòng thực hành tin học của nhà trường hoặc hỗ trợ từ xa giữa sinh viên và giảng viên mà không cần phụ thuộc vào bất kỳ dịch vụ đám mây bên thứ ba nào."));

        sb.append(XmlHelper.heading2("5. Bố cục của báo cáo đồ án"));
        sb.append(XmlHelper.p("Báo cáo đồ án được kết cấu thành 3 chương chính cùng phần Mở đầu, Kết luận và Phụ lục theo quy định học thuật của Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn:"));
        sb.append(XmlHelper.bullet("Mở đầu: Giới thiệu bối cảnh, lý do chọn đề tài, mục tiêu, nhiệm vụ, đối tượng, phạm vi và phương pháp nghiên cứu."));
        sb.append(XmlHelper.bullet("Chương 1: Cơ sở lý thuyết về một số công nghệ - Trình bày tổng quan về lập trình mạng, các mô hình mạng (OSI, TCP/IP, Client-Server, P2P), các giao thức nền tảng, vấn đề dính gói tin và các công nghệ sử dụng trong dự án."));
        sb.append(XmlHelper.bullet("Chương 2: Phân tích và thiết kế hệ thống - Trình bày mô hình bài toán, kiến trúc tổng quát, phân tích OOAD lồng ghép trao đổi thông điệp qua 7 tầng mạng, đặc tả ca sử dụng, giao thức nhị phân, biểu đồ tuần tự, biểu đồ lớp, máy trạng thái, xử lý đồng thời và bảo mật."));
        sb.append(XmlHelper.bullet("Chương 3: Cài đặt kiểm thử và kết quả đạt được - Mô tả môi trường cài đặt, hướng dẫn chi tiết các bước sử dụng phần mềm có minh họa giao diện, các kịch bản kiểm thử chức năng và đánh giá hiệu năng thực nghiệm."));
        sb.append(XmlHelper.bullet("Kết luận và Hướng phát triển: Tổng kết những bài học thu nhận được, những điểm hạn chế còn tồn đọng và định hướng mở rộng hệ thống trong tương lai."));

        // ==================== CHƯƠNG 1 ====================
        sb.append(XmlHelper.heading1("CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VỀ MỘT SỐ CÔNG NGHỆ"));

        sb.append(XmlHelper.heading2("1.1. Tổng quan về lập trình mạng"));
        sb.append(XmlHelper.heading3("1.1.1. Mạng máy tính và các loại mạng cơ bản"));
        sb.append(XmlHelper.p("Mạng máy tính là một tập hợp các thiết bị tính toán độc lập được kết nối với nhau thông qua các phương tiện truyền dẫn vật lý (như cáp đồng trục, cáp xoắn đôi, cáp quang hoặc sóng vô tuyến Wi-Fi) nhằm mục đích chia sẻ tài nguyên phần cứng, tệp tin dữ liệu và cung cấp các dịch vụ truyền thông hai chiều. Dựa trên phạm vi địa lý hoạt động, mạng máy tính được phân chia thành các loại hình chính: Mạng cục bộ (Local Area Network - LAN) hoạt động trong phạm vi hẹp như một tòa nhà hay khuôn viên trường học với tốc độ truyền cao và độ trễ cực thấp; và Mạng diện rộng (Wide Area Network - WAN) kết nối các mạng LAN trên phạm vi toàn cầu, mà mạng Internet là ví dụ tiêu biểu nhất."));

        sb.append(XmlHelper.heading3("1.1.2. Địa chỉ IP, Port và khái niệm Socket"));
        sb.append(XmlHelper.p("Để các máy tính có thể định danh và giao tiếp với nhau trong một mạng lưới khổng lồ, mỗi nút mạng (node) được gán một địa chỉ định tuyến duy nhất gọi là địa chỉ IP (Internet Protocol). Địa chỉ IPv4 bao gồm 32 bit (được biểu diễn dưới dạng 4 số thập phân phân cách bởi dấu chấm, ví dụ: 192.168.1.10). Tuy nhiên, trên một máy tính thường có hàng chục tiến trình ứng dụng mạng cùng hoạt động đồng thời (như trình duyệt web, phần mềm trò chuyện, ứng dụng điều khiển từ xa). Để chuyển giao dữ liệu đến đúng ứng dụng đích, hệ điều hành sử dụng khái niệm Cổng dịch vụ (Port) - một số nguyên không âm 16 bit từ 0 đến 65535."));
        sb.append(XmlHelper.p("Khái niệm Socket (được khởi xướng từ chuẩn Berkeley Sockets trên UNIX) được định nghĩa là một điểm cuối (endpoint) của kênh truyền thông hai chiều giữa hai tiến trình. Về mặt toán học và logic, một kết nối mạng được định danh duy nhất bởi bộ năm thông số (5-tuple): {Giao thức, IP Nguồn, Port Nguồn, IP Đích, Port Đích}. Trong môi trường lập trình, Socket cung cấp cho lập trình viên một giao diện lập trình trực quan (API) tương tự như thao tác vào/ra tệp tin: lập trình viên chỉ cần ghi một mảng byte vào luồng xuất (OutputStream) và đọc mảng byte từ luồng nhập (InputStream) mà không cần quan tâm đến các chi tiết phần cứng bên dưới."));

        sb.append(XmlHelper.heading3("1.1.3. Quá trình đóng gói và mở gói dữ liệu mạng"));
        sb.append(XmlHelper.p("Khi một ứng dụng gửi thông tin qua mạng, dữ liệu sẽ trải qua quá trình đóng gói (encapsulation) lần lượt từ tầng cao nhất xuống tầng thấp nhất. Tại mỗi tầng, hệ thống sẽ thêm vào một đoạn thông tin quản lý gọi là Header (tiêu đề). Ngược lại, tại nút mạng nhận, quá trình mở gói (decapsulation) diễn ra theo chiều từ dưới lên trên: mỗi tầng sẽ bóc tách và phân tích tiêu đề tương ứng trước khi bàn giao dữ liệu nguyên bản cho tầng kế tiếp."));

        sb.append(XmlHelper.heading2("1.2. Các mô hình lập trình mạng"));
        sb.append(XmlHelper.heading3("1.2.1. Mô hình tham chiếu 7 tầng OSI"));
        sb.append(XmlHelper.p("Mô hình tham chiếu kết nối hệ thống mở (Open Systems Interconnection - OSI) do Tổ chức Tiêu chuẩn hóa Quốc tế (ISO) ban hành nhằm cung cấp một khung lý thuyết chuẩn hóa cho kiến trúc truyền thông mạng, bao gồm 7 tầng phân biệt:"));
        sb.append(XmlHelper.bullet("Tầng 7 - Ứng dụng (Application): Giao tiếp trực tiếp với người dùng và các tiến trình ứng dụng (HTTP, FTP, và giao thức RDP nhị phân tự định nghĩa trong dự án)."));
        sb.append(XmlHelper.bullet("Tầng 6 - Trình diễn (Presentation): Định dạng, chuyển đổi cấu trúc dữ liệu, nén ảnh JPEG và tuần tự hóa các đối tượng nhị phân."));
        sb.append(XmlHelper.bullet("Tầng 5 - Phiên (Session): Thiết lập, duy trì, đồng bộ và giải phóng phiên kết nối giữa máy điều khiển và máy bị điều khiển (RelaySession)."));
        sb.append(XmlHelper.bullet("Tầng 4 - Giao vận (Transport): Đảm bảo việc truyền dữ liệu tin cậy, kiểm soát luồng và sửa lỗi từ đầu cuối đến đầu cuối (End-to-End) thông qua TCP."));
        sb.append(XmlHelper.bullet("Tầng 3 - Mạng (Network): Thực hiện định tuyến gói tin logic (IP Packet Routing) qua các bộ định tuyến Router giữa các mạng khác nhau."));
        sb.append(XmlHelper.bullet("Tầng 2 - Liên kết dữ liệu (Data Link): Đóng gói khung tin (Frames), kiểm soát truy nhập môi trường vật lý (MAC) và phát hiện lỗi đường truyền cục bộ."));
        sb.append(XmlHelper.bullet("Tầng 1 - Vật lý (Physical): Chuyển đổi dữ liệu thành các tín hiệu điện, quang học hoặc sóng vô tuyến để truyền dẫn trên dây cáp hoặc không gian."));

        sb.append(XmlHelper.tableCaption("Bảng 1.1. Bảng đối chiếu các tầng mạng và chức năng trong hệ thống Remote Desktop"));
        String[] tblOsiHeaders = {"Tầng mạng (OSI)", "Đơn vị dữ liệu (PDU)", "Thành phần tương ứng trong dự án VKU Remote Desktop"};
        int[] tblOsiWidths = {2500, 2500, 4972};
        List<String[]> tblOsiRows = new ArrayList<>();
        tblOsiRows.add(new String[]{"7. Application", "Messages / APDU", "Các lớp Payload: ScreenFramePayload, MouseEventPayload, FileTransferPayload..."});
        tblOsiRows.add(new String[]{"6. Presentation", "Data Data format", "Nén JPEG chất lượng 0.6f, tuần tự hóa nhị phân DataOutputStream/DataInputStream"});
        tblOsiRows.add(new String[]{"5. Session", "Dialog / State", "Lớp RelaySession, ClientHandler, xác thực 6-digit ID và Host Consent"});
        tblOsiRows.add(new String[]{"4. Transport", "Segment (TCP)", "Java TCP Sockets, PacketWriter, PacketReader, cờ TCP_NODELAY"});
        tblOsiRows.add(new String[]{"3. Network", "Packet (IP)", "Địa chỉ IP công khai của Relay Server và định tuyến qua Internet"});
        tblOsiRows.add(new String[]{"2. Data Link", "Frame", "Card mạng Ethernet / Wi-Fi, địa chỉ MAC điều khiển truy nhập đường truyền"});
        tblOsiRows.add(new String[]{"1. Physical", "Bits", "Cáp mạng RJ45, sóng vô tuyến băng tần 2.4GHz / 5GHz"});
        sb.append(XmlHelper.table(tblOsiHeaders, tblOsiWidths, tblOsiRows));

        sb.append(XmlHelper.heading3("1.2.2. Mô hình 4 tầng TCP/IP"));
        sb.append(XmlHelper.p("Trong khi mô hình OSI mang tính chất tham chiếu lý thuyết trừu tượng, mô hình kiến trúc TCP/IP là hiện thực chuẩn mực của mạng Internet toàn cầu ngày nay. TCP/IP thu gọn 7 tầng của OSI thành 4 tầng thực dụng: Tầng Truy nhập mạng (Network Access), Tầng Internet (IP), Tầng Giao vận (Transport) và Tầng Ứng dụng (Application). Ba tầng trên cùng của OSI (Session, Presentation, Application) được gom hoàn toàn vào Tầng Ứng dụng của TCP/IP, trao trọn quyền chủ động cho người lập trình trong việc thiết kế định dạng thông điệp, cơ chế nén và bảo mật."));

        sb.append(XmlHelper.heading3("1.2.3. Mô hình Client - Server truyền thống"));
        sb.append(XmlHelper.p("Mô hình Client-Server phân định rõ ràng vai trò của hai thực thể tham gia mạng: Máy chủ (Server) là một nút mạng có địa chỉ IP cố định, liên tục lắng nghe tại một cổng xác định để chờ đợi yêu cầu kết nối từ các máy khách (Client). Ưu điểm nổi bật của mô hình này là khả năng quản lý tài nguyên và trạng thái tập trung, tính an toàn cao và kiến trúc rõ ràng. Tuy nhiên, nếu toàn bộ lưu lượng dữ liệu nặng (như video/ảnh màn hình) đều phải đi qua Server thì Server có nguy cơ trở thành điểm nghẽn cổ chai (bottleneck) nếu không được thiết kế giải thuật chuyển tiếp dữ liệu tối ưu."));

        sb.append(XmlHelper.heading3("1.2.4. Mô hình mạng ngang hàng Peer-to-Peer (P2P) và rào cản NAT"));
        sb.append(XmlHelper.p("Mô hình P2P cho phép hai máy tính kết nối trực tiếp với nhau, trong đó mỗi nút mạng vừa đóng vai trò máy khách vừa đóng vai trò máy chủ. Mô hình này giúp giảm tải hoàn toàn cho máy chủ trung tâm và đạt được độ trễ thấp nhất có thể."));
        sb.append(XmlHelper.p("Tuy nhiên, trong thực tế mạng Internet hiện đại, mô hình P2P thuần túy gặp phải một rào cản vô cùng nghiêm trọng: Rào cản Dịch chuyển Địa chỉ Mạng (Network Address Translation - NAT) và Tường lửa (Firewall). Hầu hết các máy tính cá nhân trong gia đình, cơ quan hay trường học đều chỉ được cấp địa chỉ IP riêng (Private IP như 192.168.x.x, 10.x.x.x) nằm sau Modem/Router. Hai máy tính ở hai mạng riêng biệt không thể tự động bắt tay trực tiếp được với nhau nếu không áp dụng các kỹ thuật xuyên NAT phức tạp như STUN, TURN, ICE hoặc yêu cầu người dùng phải tự đăng nhập vào Modem để cấu hình mở cổng (Port Forwarding) - điều hoàn toàn bất khả thi đối với người dùng phổ thông."));
        sb.append(XmlHelper.p("Do đó, giải pháp Central Relay Server được đánh giá là mô hình tối ưu và đáng tin cậy nhất: cả máy Host và Controller đều chủ động gửi kết nối đi ra ngoài (Outbound TCP Connection) đến máy chủ Relay Server có IP công khai, từ đó vượt qua 100% các loại tường lửa và NAT đối xứng."));

        sb.append(XmlHelper.heading3("1.2.5. Hệ thống phân tán và cơ chế phân tầng mạng"));
        sb.append(XmlHelper.p("Hệ thống phân tán là một tập hợp các máy tính độc lập được liên kết với nhau qua mạng truyền thông và xuất hiện trước người dùng như một hệ thống thống nhất duy nhất. Cơ chế phân tầng mạng đóng vai trò thiết yếu trong việc bảo đảm tính trong suốt vị trí (location transparency), khả năng chịu lỗi (fault tolerance) và sự tách biệt giữa tầng logic nghiệp vụ với tầng truyền dẫn vật lý."));

        sb.append(XmlHelper.heading2("1.3. Các giao thức mạng sử dụng làm cơ sở"));
        sb.append(XmlHelper.heading3("1.3.1. Giao thức TCP và cơ chế bắt tay 3 bước"));
        sb.append(XmlHelper.p("Giao thức điều khiển truyền vận (Transmission Control Protocol - TCP) là giao thức cốt lõi hoạt động tại Tầng Giao vận. TCP có đặc tính hướng kết nối (connection-oriented), đảm bảo việc truyền dữ liệu tin cậy, không mất gói, không trùng lặp và bảo toàn chính xác thứ tự của các byte dữ liệu. Quá trình thiết lập phiên truyền thông TCP bắt buộc phải thông qua cơ chế bắt tay 3 bước (Three-way Handshake):"));
        sb.append(XmlHelper.bullet("Bước 1 (SYN): Bên khởi tạo gửi một gói tin có cờ SYN bật cùng một số thứ tự ngẫu nhiên ban đầu (Initial Sequence Number - ISN)."));
        sb.append(XmlHelper.bullet("Bước 2 (SYN-ACK): Bên nhận phản hồi gói tin có cả hai cờ SYN và ACK bật, xác nhận ISN của bên gửi đồng thời cung cấp ISN của chính mình."));
        sb.append(XmlHelper.bullet("Bước 3 (ACK): Bên khởi tạo gửi gói tin cuối cùng có cờ ACK bật để hoàn tất thiết lập kết nối và sẵn sàng truyền dữ liệu."));

        sb.append(XmlHelper.heading3("1.3.2. Giao thức UDP và phân tích lựa chọn cho bài toán Remote Desktop"));
        sb.append(XmlHelper.p("Ngược lại với TCP, Giao thức dữ liệu người dùng (User Datagram Protocol - UDP) là giao thức không hướng kết nối (connectionless), không thực hiện bắt tay và không kiểm soát luồng truyền hay gửi lại các gói bị mất. UDP có ưu thế vượt trội về độ trễ và tiêu tốn rất ít byte tiêu đề (chỉ 8 byte header so với tối thiểu 20 byte của TCP)."));
        sb.append(XmlHelper.p("Trong bài toán Remote Desktop, việc lựa chọn giữa TCP và UDP là một quyết định kiến trúc then chốt:"));
        sb.append(XmlHelper.bullet("Nếu sử dụng UDP: Mặc dù hình ảnh màn hình có thể đạt độ trễ thấp hơn một vài mili-giây, nhưng nguy cơ mất gói sẽ dẫn đến vỡ hình cục bộ. Quan trọng hơn, các luồng dữ liệu quan trọng sống còn như sự kiện nhấn phím (KeyEvent), click chuột (MouseEvent), truyền tệp tin (FileTransfer) và tin nhắn Chat tuyệt đối không được phép mất gói hoặc đảo lộn thứ tự. Nếu dùng UDP, người lập trình buộc phải tự viết lại toàn bộ cơ chế ACK và sắp xếp thứ tự ở tầng ứng dụng (tương tự như tự xây dựng lại TCP)."));
        sb.append(XmlHelper.bullet("Do đó, giải pháp tối ưu được đề tài lựa chọn là sử dụng 100% kết nối TCP tin cậy, đồng thời triệt tiêu triệt để độ trễ bằng cách tắt thuật toán Nagle thông qua cờ socket.setTcpNoDelay(true), kết hợp nén ảnh JPEG chất lượng 0.6f và xử lý đồng thời siêu nhẹ bằng Java 21 Virtual Threads."));

        sb.append(XmlHelper.tableCaption("Bảng 1.2. So sánh đặc tính giao thức TCP và UDP trong bài toán điều khiển từ xa"));
        String[] tblTcpUdpHeaders = {"Tiêu chí so sánh", "Giao thức TCP (Lựa chọn của dự án)", "Giao thức UDP"};
        int[] tblTcpUdpWidths = {2500, 3736, 3736};
        List<String[]> tblTcpUdpRows = new ArrayList<>();
        tblTcpUdpRows.add(new String[]{"Phương thức kết nối", "Hướng kết nối (Connection-oriented), bắt tay 3 bước", "Không hướng kết nối (Connectionless)"});
        tblTcpUdpRows.add(new String[]{"Độ tin cậy", "Bảo đảm 100%, tự động truyền lại gói mất", "Không bảo đảm, có thể mất gói hoặc trùng lặp"});
        tblTcpUdpRows.add(new String[]{"Bảo toàn thứ tự", "Bảo đảm tuyệt đối theo số thứ tự chuỗi byte", "Không bảo đảm, gói tin có thể đến lộn xộn"});
        tblTcpUdpRows.add(new String[]{"Độ trễ truyền tải", "Thấp (khi tắt Nagle với TCP_NODELAY = true)", "Rất thấp (không có cơ chế chờ xác nhận)"});
        tblTcpUdpRows.add(new String[]{"Phù hợp tính năng", "Chuột, phím, Chat, File, Clipboard, ScreenFrame", "Thích hợp nhất cho truyền âm thanh thoại VoIP"});
        sb.append(XmlHelper.table(tblTcpUdpHeaders, tblTcpUdpWidths, tblTcpUdpRows));

        sb.append(XmlHelper.heading3("1.3.3. Lập trình Socket trong Java và các tham số tối ưu"));
        sb.append(XmlHelper.p("Java cung cấp gói thư viện java.net với các lớp cốt lõi: ServerSocket phục vụ phía máy chủ và Socket phục vụ kết nối hai chiều. Để biến đường truyền TCP trở nên cực nhạy và đáp ứng yêu cầu điều khiển thời gian thực, hệ thống đã cấu hình các tham số tối ưu cấp hệ điều hành:"));
        sb.append(XmlHelper.bullet("socket.setTcpNoDelay(true): Vô hiệu hóa thuật toán Nagle. Thông thường, thuật toán Nagle sẽ trì hoãn việc gửi các gói tin nhỏ để chờ gom thành một gói tin lớn hơn nhằm tiết kiệm băng thông mạng. Tuy nhiên, đối với sự kiện di chuột và nhấn phím (chỉ vài byte), việc chờ đợi này gây ra hiện tượng giật lag rất khó chịu. Cờ TCP_NODELAY ép buộc socket phải gửi gói tin ngay lập tức khi ứng dụng phát lệnh ghi."));
        sb.append(XmlHelper.bullet("socket.setKeepAlive(true): Tự động gửi các gói tin thăm dò (heartbeat probes) định kỳ ở mức tầng giao vận để phát hiện kịp thời các sự cố đứt cáp mạng hoặc tắt máy đột ngột mà phía bên kia không kịp gửi bản tin giải phóng."));
        sb.append(XmlHelper.bullet("Bọc BufferedInputStream và BufferedOutputStream với kích thước bộ đệm lớn (64 KB) giúp giảm thiểu số lượng thao tác đọc ghi hệ thống (system calls), nâng cao tốc độ truyền tải các gói tin hình ảnh lớn."));

        sb.append(XmlHelper.heading3("1.3.4. Vấn đề dính gói tin và kỹ thuật đóng khung Packet Framing"));
        sb.append(XmlHelper.p("Bản chất cốt lõi của giao thức TCP là dòng byte liên tục (byte-stream), nghĩa là TCP chỉ quan tâm đến việc vận chuyển một dòng byte không gián đoạn từ đầu gửi đến đầu nhận chứ hoàn toàn không bảo lưu khái niệm ranh giới thông điệp (message boundary). Do đó, trong thực tế truyền nhận, hai hiện tượng sau đây luôn luôn xảy ra:"));
        sb.append(XmlHelper.bullet("Hiện tượng dính gói (Packet Sticking / Coalescing): Khi bên gửi phát liên tiếp nhiều gói tin nhỏ (như 3 sự kiện di chuột liên tiếp), TCP có thể gom cả 3 gói tin này lại thành một phân đoạn duy nhất để truyền đi. Nếu bên nhận đọc dữ liệu mà không biết trước độ dài, bên nhận sẽ đọc lẫn lộn dữ liệu của gói thứ hai và thứ ba vào gói thứ nhất dẫn đến giải mã sai lệch."));
        sb.append(XmlHelper.bullet("Hiện tượng vỡ gói (Packet Fragmentation): Khi bên gửi phát một gói tin có dung lượng lớn (như khung hình ảnh JPEG kích thước 150 KB), TCP sẽ tự động chia nhỏ gói tin này thành nhiều phân đoạn có kích thước tối đa phù hợp với MTU đường truyền (thường là 1460 byte). Bên nhận khi gọi hàm đọc read() thông thường sẽ chỉ nhận được một phần của khung ảnh, dẫn đến lỗi hỏng dữ liệu ảnh nếu cố tình nạp vào bộ giải mã."));
        sb.append(XmlHelper.p("Để giải quyết triệt để vấn đề dính gói và vỡ gói, đề tài áp dụng kỹ thuật Đóng khung gói tin (Packet Framing) với cấu trúc tiền tố chiều dài cố định:"));
        sb.append(XmlHelper.bullet("Tiêu đề cố định 5 byte: Bao gồm [1 byte PacketType (0x01 - 0x0E)] + [4 byte Payload Length (kiểu số nguyên int)]."));
        sb.append(XmlHelper.bullet("Dữ liệu thân gói (N bytes Payload): Chứa mảng byte dữ liệu thực tế có độ dài chính xác bằng Payload Length."));
        sb.append(XmlHelper.bullet("Tại phía nhận, lớp PacketReader sử dụng phương thức DataInputStream.readFully() để đảm bảo đọc đủ chính xác 5 byte tiêu đề, sau đó cấp phát mảng byte có kích thước đúng bằng Length và tiếp tục gọi readFully() cho đến khi nhận đủ 100% dữ liệu trước khi chuyển tiếp cho tầng xử lý nghiệp vụ."));

        sb.append(XmlHelper.heading2("1.4. Sơ lược về các công nghệ ứng dụng trong dự án"));
        sb.append(XmlHelper.heading3("1.4.1. Ngôn ngữ Java 21 và cơ chế Virtual Threads (Project Loom)"));
        sb.append(XmlHelper.p("Hệ thống được phát triển hoàn toàn trên nền tảng Java 21 LTS - phiên bản hỗ trợ dài hạn mới nhất của hệ sinh thái Java. Điểm đột phá lớn nhất của Java 21 là sự ra đời chính thức của Luồng ảo (Virtual Threads - Project Loom)."));
        sb.append(XmlHelper.p("Trước đây, các luồng trong Java (Platform Threads) có quan hệ ánh xạ 1:1 với luồng của hệ điều hành nhân (Kernel Thread). Mỗi luồng hệ điều hành chiếm dụng tới 1 MB bộ nhớ ngăn xếp (stack) và việc chuyển đổi ngữ cảnh (context switch) tốn kém rất nhiều chu kỳ CPU, khiến một máy chủ chỉ có thể duy trì tối đa vài ngàn luồng đồng thời trước khi cạn kiệt tài nguyên (OutOfMemoryError)."));
        sb.append(XmlHelper.p("Với Virtual Threads, các luồng ảo có kích thước siêu nhẹ (chỉ vài kilobyte) và được quản lý hoàn toàn bởi máy ảo Java (JVM) trên một nhóm nhỏ các luồng chuyên chở (carrier worker threads). Khi một luồng ảo gặp thao tác mạng chờ đợi dữ liệu (I/O blocking như đọc Socket), JVM sẽ tự động tháo dỡ luồng ảo đó ra khỏi luồng chuyên chở và gán luồng chuyên chở cho một tác vụ khác. Nhờ cơ chế này, hệ thống máy chủ Central Relay Server có thể sử dụng phương thức Executors.newVirtualThreadPerTaskExecutor() để khởi tạo một luồng ảo độc lập cho mỗi kết nối mà không sợ làm cạn kiệt bộ nhớ hay quá tải CPU."));

        sb.append(XmlHelper.heading3("1.4.2. JavaFX 21 Framework xây dựng giao diện người dùng"));
        sb.append(XmlHelper.p("JavaFX 21 là bộ công cụ giao diện đồ họa hiện đại của Java, hỗ trợ kiến trúc tăng tốc đồ họa phần cứng qua Direct3D và OpenGL. JavaFX vận hành theo mô hình luồng đơn (Single-threaded UI Model), trong đó toàn bộ việc dựng hình và lắng nghe sự kiện người dùng đều được thực hiện trên luồng duy nhất JavaFX Application Thread."));
        sb.append(XmlHelper.p("Để bảo đảm tính an toàn luồng (thread safety), các gói tin hình ảnh hoặc sự kiện mạng nhận được từ luồng chạy ngầm của socket bắt buộc phải được giải mã trước trên luồng nền, sau đó cập nhật lên các thành phần giao diện (ImageView, Label, TableView) thông qua lệnh Platform.runLater()."));

        sb.append(XmlHelper.heading3("1.4.3. Thư viện Java AWT Robot & Toolkit can thiệp phần cứng"));
        sb.append(XmlHelper.p("Để thực hiện chức năng chụp ảnh màn hình và điều khiển chuột/bàn phím, dự án sử dụng lớp java.awt.Robot - một thư viện cấp thấp mạnh mẽ của Java cho phép can thiệp trực tiếp vào thiết bị vào/ra của hệ điều hành. Robot.createScreenCapture() cho phép trích xuất nhanh chóng nội dung đồ họa của toàn bộ màn hình máy tính Host thành một đối tượng BufferedImage. Ngược lại, khi nhận được thông điệp điều khiển từ xa, Robot.mouseMove(), mousePress(), mouseRelease() và keyPress() sẽ mô phỏng các thao tác bấm vật lý tương ứng."));

        sb.append(XmlHelper.heading3("1.4.4. ImageIO và giải thuật nén luồng ảnh JPEG 0.6f"));
        sb.append(XmlHelper.p("Một bức ảnh chụp màn hình độ phân giải Full HD (1920x1080) ở định dạng thô không nén có dung lượng lên đến ~8.3 MB. Nếu truyền phát ở tốc độ 30 khung hình/giây (FPS), băng thông mạng yêu cầu sẽ vượt quá 2 Gbps - điều hoàn toàn bất khả thi. Để giải quyết thách thức này, hệ thống tích hợp bộ nén ảnh JPEG chất lượng cao thông qua javax.imageio.ImageIO. Bằng cách thiết lập tham số nén JPEGImageWriteParam ở chế độ MODE_EXPLICIT với mức chất lượng 0.6f, kích thước mỗi khung hình được giảm xuống chỉ còn khoảng 60 - 120 KB (giảm hơn 95% dung lượng gốc) trong khi mắt người vẫn dễ dàng đọc được rõ ràng từng ký tự văn bản và biểu tượng trên màn hình."));

        sb.append(XmlHelper.heading3("1.4.5. Quản lý cấu trúc dự án với Maven Multi-Module"));
        sb.append(XmlHelper.p("Dự án được cấu trúc thành hệ thống đa phân hệ gồm 3 module độc lập được quản lý bởi Apache Maven:"));
        sb.append(XmlHelper.bullet("rdp-common: Chứa toàn bộ các lớp giao thức nhị phân thuần Java, tuyệt đối không phụ thuộc vào bất kỳ thư viện ngoài hay framework giao diện nào, phục vụ dùng chung cho cả server và client."));
        sb.append(XmlHelper.bullet("rdp-relay-server: Chứa mã nguồn máy chủ trung gian điều phối và chuyển tiếp dữ liệu nhị phân."));
        sb.append(XmlHelper.bullet("rdp-client-agent: Chứa mã nguồn ứng dụng khách tích hợp cả tính năng máy chủ bị điều khiển (Host) và máy điều khiển (Controller)."));

        sb.append(XmlHelper.heading2("1.5. Tóm tắt chương 1"));
        sb.append(XmlHelper.p("Chương 1 đã tổng kết toàn diện nền tảng lý thuyết vững chắc về lập trình mạng, từ mô hình 7 tầng OSI, 4 tầng TCP/IP đến bản chất hoạt động của giao thức TCP, kỹ thuật đóng khung Packet Framing chống dính gói tin và việc ứng dụng các công nghệ hiện đại như Java 21 Virtual Threads, JavaFX 21, AWT Robot và nén ảnh JPEG. Đây chính là tiền đề then chốt để tiến hành phân tích và thiết kế chi tiết kiến trúc hệ thống trong Chương 2."));

        return sb.toString();
    }
}

