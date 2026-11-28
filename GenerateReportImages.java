import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class GenerateReportImages {

    private static final String OUT_DIR = "d:/DoAnLTM/report_images";

    public static void main(String[] args) {
        new File(OUT_DIR).mkdirs();
        try {
            createVkuLogo();
            createHinh12OsiTcpIp();
            ReportChap2Diagrams.createAll();
            createHinh31ServerDashboard();
            createHinh32ClientMainStage();
            createHinh33HostOverlay();
            createHinh34RemoteSession();
            System.out.println("SUCCESS: Created all report images in " + OUT_DIR);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Graphics2D initGraphics(BufferedImage img, Color bg) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(bg);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void save(BufferedImage img, String name) throws IOException {
        ImageIO.write(img, "PNG", new File(OUT_DIR + "/" + name));
    }

    private static void drawRoundRect(Graphics2D g, int x, int y, int w, int h, int arc, Color fill, Color border, float strokeW) {
        RoundRectangle2D rect = new RoundRectangle2D.Float(x, y, w, h, arc, arc);
        if (fill != null) {
            g.setColor(fill);
            g.fill(rect);
        }
        if (border != null) {
            g.setColor(border);
            g.setStroke(new BasicStroke(strokeW));
            g.draw(rect);
        }
    }

    // 1. VKU LOGO
    private static void createVkuLogo() throws IOException {
        BufferedImage img = new BufferedImage(650, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        Font fontBig = new Font("Arial", Font.BOLD, 72);
        Font fontSub = new Font("Arial", Font.BOLD, 15);
        Font fontMini = new Font("Arial", Font.PLAIN, 12);

        // Letters V - K - L
        g.setFont(fontBig);
        g.setColor(new Color(192, 32, 38));   // Red
        g.drawString("V", 150, 100);
        g.setColor(new Color(243, 112, 33));  // Orange
        g.drawString("K", 280, 100);
        g.setColor(new Color(0, 53, 128));    // Blue
        g.drawString("U", 410, 100);

        // Golden Arc
        g.setColor(new Color(251, 191, 36));
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(130, 95, 390, 60, 20, 140);

        // Subtitles
        g.setFont(fontSub);
        g.setColor(new Color(15, 23, 42));
        FontMetrics fm = g.getFontMetrics();
        String s1 = "TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN & TRUYỀN THÔNG VIỆT - HÀN";
        g.drawString(s1, (650 - fm.stringWidth(s1)) / 2, 160);

        g.setFont(fontMini);
        g.setColor(new Color(100, 116, 139));
        fm = g.getFontMetrics();
        String s2 = "KHOA KHOA HỌC MÁY TÍNH - BÁO CÁO ĐỒ ÁN MÔN LẬP TRÌNH MẠNG";
        g.drawString(s2, (650 - fm.stringWidth(s2)) / 2, 185);

        g.dispose();
        save(img, "vku_logo.png");
    }

    // 2. HÌNH 1.1: TỔNG QUAN KIẾN TRÚC RELAY
    private static void createHinh11RelayOverview() throws IOException {
        BufferedImage img = new BufferedImage(1000, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, new Color(248, 250, 252));

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("MÔ HÌNH KIẾN TRÚC KẾT NỐI QUA CENTRAL RELAY SERVER", 30, 35);

        Color cBorder = new Color(203, 213, 225);
        Color cDark = new Color(15, 23, 42);
        Color cGray = new Color(100, 116, 139);
        Color cBlueText = new Color(2, 132, 199);
        Color cRed = new Color(239, 68, 68);

        // Controller Box (Left)
        drawRoundRect(g, 40, 75, 260, 365, 12, new Color(220, 252, 231), cBorder, 2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(cDark);
        g.drawString("CONTROLLER AGENT", 85, 105);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(cGray);
        g.drawString("(Máy Điều Khiển Từ Xa)", 100, 125);

        drawRoundRect(g, 55, 145, 230, 275, 8, Color.WHITE, cBorder, 1.5f);
        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.setColor(cDark);
        g.drawString("• RemoteSessionStage (Viewer)", 65, 175);
        g.drawString("• Bắt sự kiện Mouse & Key", 65, 205);
        g.drawString("• Chuẩn hóa ratioX, ratioY", 65, 235);
        g.drawString("• Giải mã JPEG -> ImageFX", 65, 265);
        g.drawString("• Sidebar Live Chat & File", 65, 295);
        g.drawString("• Snapshot & System Info", 65, 325);
        g.drawString("• Lưu lịch sử đối tác (6 số)", 65, 355);
        g.setColor(cRed);
        g.drawString("• Vị trí: Mạng LAN 1 / Sau NAT", 65, 395);

        // Server Box (Center)
        drawRoundRect(g, 360, 60, 280, 395, 12, new Color(224, 242, 254), cBorder, 2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(cDark);
        g.drawString("CENTRAL RELAY SERVER", 410, 90);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(cGray);
        g.drawString("(Máy Chủ Trung Gian Điều Phối)", 415, 110);

        drawRoundRect(g, 375, 130, 250, 305, 8, Color.WHITE, cBorder, 1.5f);
        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.setColor(cDark);
        g.drawString("• Java 21 Virtual Threads", 385, 160);
        g.drawString("• ServerSocket (Port 9000)", 385, 190);
        g.drawString("• Cấp ID 6 số, Password 4 số", 385, 220);
        g.drawString("• Ghép cặp Client an toàn", 385, 250);
        g.drawString("• ZERO-PARSING RELAY:", 385, 280);
        g.setColor(cBlueText);
        g.drawString("  Đọc 5B Header, chuyển tiếp", 400, 305);
        g.drawString("  thẳng raw bytes sang đối tác", 400, 325);
        g.setColor(cDark);
        g.drawString("• Cộng dồn Traffic (MB/GB)", 385, 355);
        g.drawString("• Server Dashboard GUI", 385, 385);
        g.setColor(cRed);
        g.drawString("• Triển khai Public IP / VPS", 385, 415);

        // Host Box (Right)
        drawRoundRect(g, 700, 75, 260, 365, 12, new Color(243, 232, 255), cBorder, 2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(cDark);
        g.drawString("HOST AGENT", 780, 105);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(cGray);
        g.drawString("(Máy Bị Điều Khiển)", 770, 125);

        drawRoundRect(g, 715, 145, 230, 275, 8, Color.WHITE, cBorder, 1.5f);
        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.setColor(cDark);
        g.drawString("• ScreenCaptureTask (Daemon)", 725, 175);
        g.drawString("• AWT Robot chụp màn hình", 725, 205);
        g.drawString("• ImageIO nén JPEG 0.6f", 725, 235);
        g.drawString("• HostInputExecutor (Robot)", 725, 265);
        g.drawString("• HostConsentDialog (15s)", 725, 295);
        g.drawString("• HostOverlay (Góc màn hình)", 725, 325);
        g.drawString("• Chế độ 'Chỉ xem' View-Only", 725, 355);
        g.setColor(cRed);
        g.drawString("• Vị trí: Mạng LAN 2 / Sau NAT", 725, 395);

        // Connectors (Arrows)
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(2.5f));
        g.drawLine(300, 210, 360, 210);
        g.drawLine(360, 240, 300, 240);
        g.setFont(new Font("Consolas", Font.BOLD, 10));
        g.drawString("TCP Outbound", 270, 195);
        g.drawString("Relayed Frame", 265, 260);

        g.setColor(new Color(16, 185, 129));
        g.drawLine(640, 210, 700, 210);
        g.drawLine(700, 240, 640, 240);
        g.drawString("Relayed Frame", 635, 195);
        g.drawString("Mouse/Key Event", 630, 260);

        g.dispose();
        save(img, "hinh1_1_tong_quan_relay.png");
    }

    // 3. HÌNH 1.2: ĐỐI CHIẾU OSI 7 TẦNG VÀ TCP/IP 4 TẦNG (ĐỘ PHÂN GIẢI CAO - CHỮ RÕ NÉT)
    private static void createHinh12OsiTcpIp() throws IOException {
        int width = 1800;
        int height = 1060;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        // Header Banner
        drawRoundRect(g, 25, 18, 1750, 80, 12, new Color(241, 245, 249), new Color(203, 213, 225), 1.5f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 23));
        g.setColor(new Color(15, 23, 42)); // Dark Navy
        g.drawString("BẢNG ĐỐI CHIẾU MÔ HÌNH 7 TẦNG OSI VÀ MÔ HÌNH 4 TẦNG TCP/IP TRONG ĐỒ ÁN", 45, 52);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        g.setColor(new Color(71, 85, 105)); // Slate Gray
        g.drawString("Ánh xạ chi tiết các tầng truyền thông vào kiến trúc hệ thống VKU Remote Desktop (Central Relay Architecture)", 45, 82);

        // Column Coordinates
        int col1X = 35;
        int col1W = 430;

        int col2X = 500;
        int col2W = 340;

        int col3X = 875;
        int col3W = 890;

        // Column Headers
        int headerY = 115;
        int headerH = 46;

        // Header 1: OSI
        drawRoundRect(g, col1X, headerY, col1W, headerH, 8, new Color(2, 132, 199), null, 0);
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.setColor(Color.WHITE);
        g.drawString("MÔ HÌNH 7 TẦNG THAM CHIẾU OSI", col1X + 80, headerY + 29);

        // Header 2: TCP/IP
        drawRoundRect(g, col2X, headerY, col2W, headerH, 8, new Color(16, 185, 129), null, 0);
        g.drawString("BỘ GIAO THỨC TCP/IP (4 TẦNG)", col2X + 45, headerY + 29);

        // Header 3: Project Mapping
        drawRoundRect(g, col3X, headerY, col3W, headerH, 8, new Color(99, 102, 241), null, 0);
        g.drawString("THÀNH PHẦN ÁNH XẠ TRONG HỆ THỐNG VKU REMOTE DESKTOP", col3X + 220, headerY + 29);

        // 7 Rows configuration
        int startY = 175;
        int rowH = 112;
        int gapY = 12;

        String[] osiTitles = {
            "7. TẦNG ỨNG DỤNG (Application)",
            "6. TẦNG TRÌNH DIỄN (Presentation)",
            "5. TẦNG PHIÊN (Session)",
            "4. TẦNG GIAO VẬN (Transport)",
            "3. TẦNG MẠNG (Network)",
            "2. TẦNG LIÊN KẾT DỮ LIỆU (Data Link)",
            "1. TẦNG VẬT LÝ (Physical)"
        };

        String[] osiPdus = {
            "PDU: APDU / Messages • Tương tác trực tiếp người dùng",
            "PDU: Formatted Data • Nén, mã hóa & tuần tự hóa",
            "PDU: Dialog / State • Thiết lập, duy trì & giải phóng phiên",
            "PDU: Segments (TCP) • Truyền tin cậy End-to-End, sửa lỗi",
            "PDU: Packets (IP) • Định tuyến logic và gán địa chỉ IP",
            "PDU: Frames • Khung tin, điều khiển luồng & địa chỉ MAC",
            "PDU: Bits • Dòng bit nhị phân, tín hiệu điện & sóng vô tuyến"
        };

        String[] appTitles = {
            "Custom Binary Protocol (14 Thông Điệp Nhị Phân)",
            "Tuần Tự Hóa DataStreams & Nén Ảnh JPEG Chất Lượng 0.6f",
            "Quản Lý Phiên RelaySession, Ghép Cặp & Xác Thực Host Consent",
            "Java TCP Sockets (Port 9000) & Java 21 Virtual Threads",
            "Giao Thức Định Tuyến IP & Vượt Tường Lửa NAT/Firewall",
            "Khung Tin Mạng Cục Bộ Ethernet / Wi-Fi & Địa Chỉ MAC",
            "Hạ Tầng Truyền Dẫn Vật Lý (Cáp UTP Cat5e/Cat6 & Sóng Wi-Fi)"
        };

        String[] appDesc1 = {
            "• Đóng gói theo chuẩn Packet Framing ([1B Type] + [4B Length] + [Payload]) chống dính/vỡ gói tin.",
            "• Đọc/ghi nhị phân tuần tự qua DataInputStream và DataOutputStream; chuỗi định dạng UTF-8 an toàn.",
            "• Quản lý đối tượng ghép cặp ClientHandler giữa Host và Controller qua mã Client ID 6 số và Password 4 số.",
            "• Sử dụng ServerSocket và Socket hướng kết nối TCP tin cậy; cấu hình socket.setTcpNoDelay(true) tắt Nagle.",
            "• Định tuyến gói tin IP giữa các mạng LAN qua địa chỉ IP công khai (Public IP/VPS) của Central Relay Server.",
            "• Đóng khung dữ liệu mức mạng cục bộ (Ethernet IEEE 802.3 hoặc Wi-Fi IEEE 802.11) và kiểm tra lỗi CRC.",
            "• Môi trường truyền dẫn vật lý: Cáp mạng xoắn đôi UTP chuẩn RJ-45 hoặc sóng vô tuyến Wi-Fi 2.4 GHz / 5 GHz."
        };

        String[] appDesc2 = {
            "• SCREEN_FRAME (0x05), MOUSE_EVENT (0x06), KEY_EVENT (0x07), CHAT (0x09), FILE (0x0B), SYS_INFO (0x0E).",
            "• Nén ảnh BufferedImage thành JPEG byte[] (giảm 95% băng thông từ 8.3MB xuống ~80KB); chuẩn hóa tọa độ chuột ratioX, ratioY.",
            "• Hộp thoại Host Consent đếm ngược 15s xác nhận điều khiển; Hỗ trợ phân quyền 'Chỉ xem' (View-Only Mode) bảo vệ máy Host.",
            "• Khai thác Java 21 Virtual Threads (Project Loom) qua Executors.newVirtualThreadPerTaskExecutor() chịu tải hàng ngàn phiên.",
            "• Cả Host và Controller đều gửi kết nối Outbound TCP tới Relay Server -> Vượt 100% rào cản NAT đối xứng mà không cần Port Forwarding.",
            "• Chuyển giao khung tin qua Network Interface Card (NIC) của máy tính; điều khiển luồng truy nhập đường truyền.",
            "• Băng thông truyền dẫn đạt 100 Mbps - 1 Gbps; chuyển đổi chuỗi bit thành xung điện/tín hiệu sóng radio."
        };

        Color osiFillApp = new Color(238, 242, 255);    // Soft Indigo
        Color osiBorderApp = new Color(99, 102, 241);
        Color osiFillTrans = new Color(245, 243, 255);  // Soft Purple
        Color osiBorderTrans = new Color(168, 85, 247);
        Color osiFillNet = new Color(240, 249, 255);    // Soft Blue
        Color osiBorderNet = new Color(14, 165, 233);
        Color osiFillLink = new Color(254, 243, 199);   // Soft Amber
        Color osiBorderLink = new Color(245, 158, 11);

        for (int i = 0; i < 7; i++) {
            int y = startY + i * (rowH + gapY);

            // 1. CỘT 1: TẦNG OSI
            Color fColor = (i < 3) ? osiFillApp : (i == 3 ? osiFillTrans : (i == 4 ? osiFillNet : osiFillLink));
            Color bColor = (i < 3) ? osiBorderApp : (i == 3 ? osiBorderTrans : (i == 4 ? osiBorderNet : osiBorderLink));

            drawRoundRect(g, col1X, y, col1W, rowH, 8, fColor, bColor, 2f);

            // Title OSI
            g.setFont(new Font("Segoe UI", Font.BOLD, 15));
            g.setColor(new Color(15, 23, 42)); // High-contrast black/slate
            g.drawString(osiTitles[i], col1X + 18, y + 36);

            // Subtitle OSI PDU
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g.setColor(new Color(71, 85, 105)); // Slate 600
            g.drawString(osiPdus[i], col1X + 18, y + 66);

            // Mini badge inside OSI
            drawRoundRect(g, col1X + 18, y + 78, 130, 22, 4, Color.WHITE, bColor, 1f);
            g.setFont(new Font("Segoe UI", Font.BOLD, 11));
            g.setColor(bColor.darker());
            g.drawString("OSI LAYER " + (7 - i), col1X + 38, y + 94);

            // 2. CỘT 3: ÁNH XẠ VÀO HỆ THỐNG REMOTE DESKTOP
            drawRoundRect(g, col3X, y, col3W, rowH, 8, Color.WHITE, bColor, 2f);

            // Title App
            g.setFont(new Font("Segoe UI", Font.BOLD, 14));
            g.setColor(new Color(15, 23, 42)); // High contrast dark text
            g.drawString(appTitles[i], col3X + 20, y + 32);

            // Bullet line 1
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g.setColor(new Color(30, 41, 59)); // Slate 800 - VERY CRISP AND CLEAR
            g.drawString(appDesc1[i], col3X + 20, y + 62);

            // Bullet line 2
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g.setColor(new Color(51, 65, 85)); // Slate 700 - VERY CRISP AND CLEAR
            g.drawString(appDesc2[i], col3X + 20, y + 90);

            // Connecting line between Col 2 and Col 3
            g.setColor(new Color(203, 213, 225));
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{4f, 4f}, 0.0f));
            g.drawLine(col2X + col2W, y + rowH / 2, col3X, y + rowH / 2);
        }

        // 3. CỘT 2: BỘ GIAO THỨC TCP/IP (4 TẦNG GOM CHUẨN)

        // TCP/IP 1: Tầng Ứng dụng (Application) - Gom 3 tầng trên (7, 6, 5)
        int tcpAppY = startY;
        int tcpAppH = 3 * rowH + 2 * gapY;
        drawRoundRect(g, col2X, tcpAppY, col2W, tcpAppH, 10, new Color(236, 253, 245), new Color(16, 185, 129), 2.5f);

        g.setFont(new Font("Segoe UI", Font.BOLD, 19));
        g.setColor(new Color(6, 78, 59)); // Dark Emerald
        g.drawString("TẦNG ỨNG DỤNG", col2X + 75, tcpAppY + 70);

        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.setColor(new Color(5, 150, 105)); // Emerald
        g.drawString("(APPLICATION LAYER)", col2X + 85, tcpAppY + 100);

        drawRoundRect(g, col2X + 25, tcpAppY + 125, col2W - 50, 185, 8, Color.WHITE, new Color(167, 243, 208), 1.5f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(15, 23, 42));
        g.drawString("Hợp nhất 3 tầng của OSI:", col2X + 45, tcpAppY + 160);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(new Color(51, 65, 85));
        g.drawString("• Tầng Ứng dụng (Application)", col2X + 50, tcpAppY + 195);
        g.drawString("• Tầng Trình diễn (Presentation)", col2X + 50, tcpAppY + 225);
        g.drawString("• Tầng Phiên (Session)", col2X + 50, tcpAppY + 255);

        g.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        g.setColor(new Color(4, 120, 87));
        g.drawString("=> Do lập trình viên tự thiết kế toàn bộ", col2X + 45, tcpAppY + 290);

        // TCP/IP 2: Tầng Giao vận (Transport - TCP)
        int tcpTransY = startY + 3 * (rowH + gapY);
        drawRoundRect(g, col2X, tcpTransY, col2W, rowH, 10, new Color(245, 243, 255), new Color(168, 85, 247), 2.5f);

        g.setFont(new Font("Segoe UI", Font.BOLD, 17));
        g.setColor(new Color(88, 28, 135)); // Dark Purple
        g.drawString("TẦNG GIAO VẬN (TCP)", col2X + 70, tcpTransY + 45);

        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(147, 51, 234));
        g.drawString("(TRANSPORT LAYER - TCP)", col2X + 80, tcpTransY + 70);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(75, 85, 99));
        g.drawString("Kênh truyền hướng kết nối tin cậy", col2X + 75, tcpTransY + 95);

        // TCP/IP 3: Tầng Internet (IP)
        int tcpNetY = startY + 4 * (rowH + gapY);
        drawRoundRect(g, col2X, tcpNetY, col2W, rowH, 10, new Color(240, 249, 255), new Color(14, 165, 233), 2.5f);

        g.setFont(new Font("Segoe UI", Font.BOLD, 17));
        g.setColor(new Color(12, 74, 110)); // Dark Blue
        g.drawString("TẦNG INTERNET (IP)", col2X + 85, tcpNetY + 45);

        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(2, 132, 199));
        g.drawString("(INTERNET LAYER - IPV4)", col2X + 85, tcpNetY + 70);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(75, 85, 99));
        g.drawString("Định tuyến liên mạng toàn cầu", col2X + 85, tcpNetY + 95);

        // TCP/IP 4: Tầng Giao tiếp mạng (Network Interface) - Gom 2 tầng dưới (2, 1)
        int tcpLinkY = startY + 5 * (rowH + gapY);
        int tcpLinkH = 2 * rowH + gapY;
        drawRoundRect(g, col2X, tcpLinkY, col2W, tcpLinkH, 10, new Color(254, 243, 199), new Color(245, 158, 11), 2.5f);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(120, 53, 15)); // Dark Amber
        g.drawString("TẦNG GIAO TIẾP MẠNG", col2X + 65, tcpLinkY + 55);

        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(new Color(180, 83, 9));
        g.drawString("(NETWORK INTERFACE)", col2X + 85, tcpLinkY + 85);

        drawRoundRect(g, col2X + 25, tcpLinkY + 105, col2W - 50, 110, 8, Color.WHITE, new Color(253, 230, 138), 1.5f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(15, 23, 42));
        g.drawString("Bao gồm 2 tầng vật lý:", col2X + 45, tcpLinkY + 135);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(new Color(51, 65, 85));
        g.drawString("• Data Link (Khung tin Ethernet/Wi-Fi)", col2X + 50, tcpLinkY + 165);
        g.drawString("• Physical (Dây cáp & tín hiệu điện)", col2X + 50, tcpLinkY + 195);

        // Bracket connecting lines from Col 1 to Col 2
        g.setColor(new Color(100, 116, 139));
        g.setStroke(new BasicStroke(2f));
        // Connect OSI 7, 6, 5 to TCP App
        g.drawLine(col1X + col1W, startY + rowH / 2, col1X + col1W + 20, startY + rowH / 2);
        g.drawLine(col1X + col1W, startY + 2 * (rowH + gapY) + rowH / 2, col1X + col1W + 20, startY + 2 * (rowH + gapY) + rowH / 2);
        g.drawLine(col1X + col1W + 20, startY + rowH / 2, col1X + col1W + 20, startY + 2 * (rowH + gapY) + rowH / 2);
        g.drawLine(col1X + col1W + 20, tcpAppY + tcpAppH / 2, col2X, tcpAppY + tcpAppH / 2);

        // Connect OSI 4 to TCP Transport
        g.drawLine(col1X + col1W, tcpTransY + rowH / 2, col2X, tcpTransY + rowH / 2);

        // Connect OSI 3 to TCP Internet
        g.drawLine(col1X + col1W, tcpNetY + rowH / 2, col2X, tcpNetY + rowH / 2);

        // Connect OSI 2, 1 to TCP Network Interface
        g.drawLine(col1X + col1W, startY + 5 * (rowH + gapY) + rowH / 2, col1X + col1W + 20, startY + 5 * (rowH + gapY) + rowH / 2);
        g.drawLine(col1X + col1W, startY + 6 * (rowH + gapY) + rowH / 2, col1X + col1W + 20, startY + 6 * (rowH + gapY) + rowH / 2);
        g.drawLine(col1X + col1W + 20, startY + 5 * (rowH + gapY) + rowH / 2, col1X + col1W + 20, startY + 6 * (rowH + gapY) + rowH / 2);
        g.drawLine(col1X + col1W + 20, tcpLinkY + tcpLinkH / 2, col2X, tcpLinkY + tcpLinkH / 2);

        g.dispose();
        save(img, "hinh1_2_osi_tcpip.png");
    }

    // 4. HÌNH 2.1: CẤU TRÚC ĐÓNG KHUNG GÓI TIN NHỊ PHÂN
    private static void createHinh21PacketFraming() throws IOException {
        BufferedImage img = new BufferedImage(1000, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("CẤU TRÚC ĐÓNG KHUNG GÓI TIN NHỊ PHÂN (LENGTH-PREFIXED FRAMING)", 30, 35);

        Color cBorder = new Color(148, 163, 184);

        // Field 1: PacketType (1 Byte)
        drawRoundRect(g, 50, 80, 210, 130, 8, new Color(239, 68, 68), cBorder, 2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.drawString("PACKET TYPE", 100, 115);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.drawString("1 Byte (0x01 -> 0x0E)", 95, 145);
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("readByte() / writeByte()", 75, 180);

        // Field 2: Payload Length (4 Bytes)
        drawRoundRect(g, 280, 80, 260, 130, 8, new Color(245, 158, 11), cBorder, 2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.drawString("PAYLOAD LENGTH", 345, 115);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.drawString("4 Bytes (int Big-Endian)", 345, 145);
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("readInt() / writeInt(length)", 320, 180);

        // Field 3: Payload Data (N Bytes)
        drawRoundRect(g, 560, 80, 390, 130, 8, new Color(2, 132, 199), cBorder, 2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.drawString("PAYLOAD DATA (RAW BYTES)", 650, 115);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.drawString("N Bytes (Kích thước động: 0 -> 16 MB)", 645, 145);
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("readFully(byte[]) / write(payload)", 640, 180);

        // Explanations below
        g.setColor(new Color(15, 23, 42));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(50, 240, 540, 240);
        g.drawLine(295, 240, 295, 265);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("CỐ ĐỊNH: HEADER 5 BYTES", 210, 285);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.setColor(new Color(100, 116, 139));
        g.drawString("(Zero-Parsing Relay đọc đúng 5 bytes này để định tuyến chuyển tiếp)", 85, 305);

        g.setColor(new Color(15, 23, 42));
        g.drawLine(560, 240, 950, 240);
        g.drawLine(755, 240, 755, 265);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("N BYTES DỮ LIỆU ĐỘNG", 685, 285);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.setColor(new Color(100, 116, 139));
        g.drawString("(Ảnh JPEG, Mouse/Key Event, Chunked File 32KB, Chat, System Info)", 585, 305);

        g.dispose();
        save(img, "hinh2_1_packet_framing.png");
    }

    // 5. HÌNH 2.2: USE CASE DIAGRAM
    private static void createHinh22UseCase() throws IOException {
        BufferedImage img = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, new Color(248, 250, 252));

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("BIỂU ĐỒ CA SỬ DỤNG TỔNG QUÁT HỆ THỐNG (USE CASE DIAGRAM)", 30, 35);

        drawActor(g, 80, 80, "Admin Server");
        drawActor(g, 80, 340, "Host (Bị ĐK)");
        drawActor(g, 910, 220, "Controller (ĐK)");

        // System Boundary
        drawRoundRect(g, 200, 60, 600, 475, 12, Color.WHITE, new Color(203, 213, 225), 2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(new Color(15, 23, 42));
        g.drawString("HỆ THỐNG REMOTE DESKTOP RELAY", 380, 85);

        String[] ucs = {
            "Khởi động / Dừng Relay Server",
            "Giám sát Client Online & Lưu lượng Băng thông",
            "Chủ động ngắt phiên điều khiển (Admin Kick)",
            "Đăng ký nhận ID 6 chữ số & Mật khẩu phiên",
            "Xác nhận quyền kết nối (Host Consent 15s)",
            "Chia sẻ màn hình & Cấp quyền 'Chỉ xem' View-Only",
            "Điều khiển Chuột & Bàn phím từ xa",
            "Truyền File 32KB, Chat trực tiếp, Sync Clipboard",
            "Truy vấn thông tin phần cứng đối tác (System Info)"
        };

        int[] yPos = { 115, 160, 205, 250, 295, 340, 385, 430, 475 };

        for (int i = 0; i < ucs.length; i++) {
            drawUseCaseEllipse(g, 280, yPos[i], 440, 34, ucs[i]);
        }

        // Links
        g.setColor(new Color(100, 116, 139));
        g.setStroke(new BasicStroke(1.5f));
        // Admin
        g.drawLine(120, 110, 280, 125);
        g.drawLine(120, 130, 280, 170);
        g.drawLine(120, 150, 280, 215);

        // Host
        g.drawLine(120, 360, 280, 265);
        g.drawLine(120, 380, 280, 310);
        g.drawLine(120, 400, 280, 355);
        g.drawLine(120, 420, 280, 445);

        // Controller
        g.drawLine(860, 240, 720, 265);
        g.drawLine(860, 260, 720, 400);
        g.drawLine(860, 280, 720, 445);
        g.drawLine(860, 300, 720, 490);

        g.dispose();
        save(img, "hinh2_2_usecase.png");
    }

    private static void drawActor(Graphics2D g, int x, int y, String name) {
        g.setColor(new Color(15, 23, 42));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(x - 15, y, 30, 30);
        g.drawLine(x, y + 30, x, y + 75);
        g.drawLine(x - 22, y + 45, x + 22, y + 45);
        g.drawLine(x, y + 75, x - 18, y + 115);
        g.drawLine(x, y + 75, x + 18, y + 115);
        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(name, x - fm.stringWidth(name) / 2, y + 135);
    }

    private static void drawUseCaseEllipse(Graphics2D g, int x, int y, int w, int h, String text) {
        g.setColor(new Color(240, 249, 255));
        g.fillOval(x, y, w, h);
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(x, y, w, h);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + 21);
    }

    // 6. HÌNH 2.3: BIỂU ĐỒ TUẦN TỰ GHÉP CẶP VÀ HOST CONSENT
    private static void createHinh23SeqConnect() throws IOException {
        BufferedImage img = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("BIỂU ĐỒ TUẦN TỰ: GHÉP CẶP PHIÊN VÀ XÁC NHẬN HOST CONSENT 15S", 30, 35);

        drawRoundRect(g, 80, 60, 180, 40, 6, new Color(220, 252, 231), new Color(148, 163, 184), 1.5f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(15, 23, 42));
        g.drawString("Controller Agent", 115, 85);

        drawRoundRect(g, 410, 60, 180, 40, 6, new Color(224, 242, 254), new Color(148, 163, 184), 1.5f);
        g.drawString("Central Relay Server", 435, 85);

        drawRoundRect(g, 740, 60, 180, 40, 6, new Color(243, 232, 255), new Color(148, 163, 184), 1.5f);
        g.drawString("Host Agent", 790, 85);

        // Lifelines
        g.setColor(new Color(148, 163, 184));
        float[] dash = { 6f, 6f };
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g.drawLine(170, 100, 170, 530);
        g.drawLine(500, 100, 500, 530);
        g.drawLine(830, 100, 830, 530);

        drawSeqArrow(g, 170, 500, 130, "1. REGISTER_REQ (hostname, os)", false);
        drawSeqArrow(g, 500, 170, 165, "2. REGISTER_RES (ID: 123456, Pass: 7890)", true);

        drawSeqArrow(g, 830, 500, 205, "3. REGISTER_REQ (hostname, os)", false);
        drawSeqArrow(g, 500, 830, 240, "4. REGISTER_RES (ID: 654321, Pass: 4321)", true);

        drawSeqArrow(g, 170, 500, 280, "5. CONNECT_REQ (targetId: 654321, pass: 4321)", false);
        drawSeqArrow(g, 500, 830, 315, "6. CONNECT_RES (forHostNotification: 123456)", false);

        // Host Consent Callout
        drawRoundRect(g, 700, 340, 260, 50, 6, new Color(245, 158, 11), null, 0);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.drawString("Bật HostConsentDialog đếm ngược 15s", 715, 360);
        g.drawString("Chủ máy bấm [✓ Đồng ý] / [Chỉ xem]", 715, 378);

        drawSeqArrow(g, 830, 500, 415, "7. SESSION_PERMISSION (granted, viewOnly=false)", false);
        drawSeqArrow(g, 500, 170, 450, "8. Forward SESSION_PERMISSION -> Controller", true);

        drawSeqArrow(g, 830, 500, 485, "9. ScreenCaptureTask gửi SCREEN_FRAME", false);
        drawSeqArrow(g, 500, 170, 515, "10. Zero-Parsing Forward SCREEN_FRAME", true);

        g.dispose();
        save(img, "hinh2_3_sequence_connect.png");
    }

    private static void drawSeqArrow(Graphics2D g, int x1, int x2, int y, String msg, boolean isReturn) {
        g.setColor(isReturn ? new Color(16, 185, 129) : new Color(2, 132, 199));
        float[] solid = { 1f };
        float[] dash = { 4f, 4f };
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, isReturn ? dash : solid, 0f));
        g.drawLine(x1, y, x2, y);

        // Arrow head
        int dir = x2 > x1 ? 1 : -1;
        Polygon arrow = new Polygon();
        arrow.addPoint(x2, y);
        arrow.addPoint(x2 - dir * 8, y - 5);
        arrow.addPoint(x2 - dir * 8, y + 5);
        g.fill(arrow);

        g.setFont(new Font("Consolas", Font.BOLD, 10));
        g.setColor(new Color(15, 23, 42));
        FontMetrics fm = g.getFontMetrics();
        int midX = (x1 + x2) / 2;
        g.drawString(msg, midX - fm.stringWidth(msg) / 2, y - 6);
    }

    // 7. HÌNH 2.4: BIỂU ĐỒ TUẦN TỰ ZERO-PARSING RELAY
    private static void createHinh24SeqStream() throws IOException {
        BufferedImage img = new BufferedImage(1000, 500, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("BIỂU ĐỒ TUẦN TỰ: ZERO-PARSING RELAY SCREEN FRAME VÀ ĐIỀU KHIỂN", 30, 35);

        drawRoundRect(g, 80, 60, 180, 40, 6, new Color(243, 232, 255), new Color(148, 163, 184), 1.5f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(15, 23, 42));
        g.drawString("Host Agent", 130, 85);

        drawRoundRect(g, 410, 60, 180, 40, 6, new Color(224, 242, 254), new Color(148, 163, 184), 1.5f);
        g.drawString("Central Relay Server", 435, 85);

        drawRoundRect(g, 740, 60, 180, 40, 6, new Color(220, 252, 231), new Color(148, 163, 184), 1.5f);
        g.drawString("Controller Agent", 775, 85);

        g.setColor(new Color(148, 163, 184));
        float[] dash = { 6f, 6f };
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g.drawLine(170, 100, 170, 470);
        g.drawLine(500, 100, 500, 470);
        g.drawLine(830, 100, 830, 470);

        drawSeqArrow(g, 170, 500, 130, "1. Robot chụp màn hình -> ImageIO nén JPEG 0.6f (75 KB)", false);
        drawSeqArrow(g, 170, 500, 165, "2. Gói SCREEN_FRAME (Header 5B + 75KB raw payload)", false);

        drawRoundRect(g, 360, 185, 280, 50, 6, new Color(224, 242, 254), new Color(2, 132, 199), 1.5f);
        g.setColor(new Color(2, 132, 199));
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.drawString("CƠ CHẾ ZERO-PARSING RELAY:", 380, 203);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g.drawString("Đọc 5B Header -> forward thẳng raw byte[] sang Controller", 370, 222);

        drawSeqArrow(g, 500, 830, 260, "3. Chuyển tiếp raw JPEG (không giải mã payload tại Server)", false);
        drawSeqArrow(g, 830, 830, 290, "4. Background thread giải mã Image -> Platform.runLater(ImageView)", false);

        drawSeqArrow(g, 830, 500, 330, "5. Bắt chuột di chuyển/click -> MOUSE_EVENT (ratioX, ratioY)", false);
        drawSeqArrow(g, 500, 170, 365, "6. Zero-Parsing forward MOUSE_EVENT raw payload", true);
        drawSeqArrow(g, 170, 170, 395, "7. HostInputExecutor: AWT Robot.mouseMove(x, y)", true);

        drawSeqArrow(g, 830, 500, 430, "8. Bắt phím gõ -> KEY_EVENT (actionType, keyCode)", false);
        drawSeqArrow(g, 500, 170, 455, "9. Zero-Parsing forward KEY_EVENT -> Robot.keyPress", true);

        g.dispose();
        save(img, "hinh2_4_sequence_stream.png");
    }

    // 8. HÌNH 2.5: SEQUENCE DIAGRAM NÂNG CAO (FILE, CHAT, SYS_INFO)
    private static void createHinh25SeqFeatures() throws IOException {
        BufferedImage img = new BufferedImage(1000, 500, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("BIỂU ĐỒ TUẦN TỰ: TÍNH NĂNG NÂNG CAO (FILE 32KB, CHAT, SYSTEM INFO)", 30, 35);

        drawRoundRect(g, 80, 60, 180, 40, 6, new Color(220, 252, 231), new Color(148, 163, 184), 1.5f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.setColor(new Color(15, 23, 42));
        g.drawString("Controller Agent", 115, 85);

        drawRoundRect(g, 410, 60, 180, 40, 6, new Color(224, 242, 254), new Color(148, 163, 184), 1.5f);
        g.drawString("Relay Server", 455, 85);

        drawRoundRect(g, 740, 60, 180, 40, 6, new Color(243, 232, 255), new Color(148, 163, 184), 1.5f);
        g.drawString("Host Agent", 790, 85);

        g.setColor(new Color(148, 163, 184));
        float[] dash = { 6f, 6f };
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g.drawLine(170, 100, 170, 470);
        g.drawLine(500, 100, 500, 470);
        g.drawLine(830, 100, 830, 470);

        drawSeqArrow(g, 170, 500, 130, "1. Gửi tin nhắn -> CHAT_MESSAGE (senderId, text, time)", false);
        drawSeqArrow(g, 500, 830, 155, "2. Forward CHAT_MESSAGE -> Hiển thị trên Host Overlay", false);

        drawSeqArrow(g, 170, 500, 200, "3. FILE_TRANSFER (START: fileName, totalSize)", false);
        drawSeqArrow(g, 500, 830, 220, "4. Forward START -> Chuẩn bị file ghi trên Host", false);
        drawSeqArrow(g, 170, 500, 245, "5. FILE_TRANSFER (DATA: chunk 32 KB, offset)", false);
        drawSeqArrow(g, 500, 830, 265, "6. Forward DATA chunk -> Ghi đĩa & update ProgressBar", false);
        drawSeqArrow(g, 170, 500, 290, "7. FILE_TRANSFER (EOF: hoàn tất truyền file)", false);
        drawSeqArrow(g, 500, 830, 310, "8. Forward EOF -> Đóng stream, lưu Downloads/RDP_Files", false);

        drawSeqArrow(g, 170, 500, 355, "9. Bấm [ℹ️ Máy đối tác] -> SYSTEM_INFO_REQ", false);
        drawSeqArrow(g, 500, 830, 380, "10. Forward SYSTEM_INFO_REQ -> Host", false);
        drawSeqArrow(g, 830, 830, 405, "11. HostSystemInfoCollector thu thập CPU, RAM, Ổ đĩa", false);
        drawSeqArrow(g, 830, 500, 430, "12. SYSTEM_INFO_RES (Hostname, OS, Cores, RAM, Drives)", true);
        drawSeqArrow(g, 500, 170, 455, "13. Forward SYSTEM_INFO_RES -> RemoteSystemInfoStage", true);

        g.dispose();
        save(img, "hinh2_5_sequence_features.png");
    }

    // 9. HÌNH 2.6: CLASS DIAGRAM
    private static void createHinh26ClassDiagram() throws IOException {
        BufferedImage img = new BufferedImage(1050, 620, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, new Color(248, 250, 252));

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("BIỂU ĐỒ LỚP CHI TIẾT HỆ THỐNG PHÂN THEO 3 MODULES (CLASS DIAGRAM)", 30, 35);

        // Module 1: rdp-common
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("Module 1: rdp-common (Core Protocol, Framing & Binary Models)", 40, 65);

        drawClassBox(g, 40, 80, 220, 175, "Packet",
            new String[]{ "- type: PacketType", "- payload: byte[]", "+ HEADER_SIZE = 5", "+ MAX_PAYLOAD = 16MB" },
            new String[]{ "+ of(type, byte[]): Packet", "+ empty(type): Packet", "+ getPayloadLength(): int", "+ createPayloadInputStream()" },
            new Color(254, 243, 199));

        drawClassBox(g, 280, 80, 230, 175, "PacketWriter",
            new String[]{ "- dos: DataOutputStream", "- writeLock: Object" },
            new String[]{ "+ writePacket(packet): void", "+ writePacket(type, byte[])", "+ writeEmptyPacket(type)", "+ close(): void" },
            new Color(254, 243, 199));

        drawClassBox(g, 530, 80, 230, 175, "PacketReader",
            new String[]{ "- dis: DataInputStream" },
            new String[]{ "+ readPacket(): Packet", "+ getInputStream(): DIS", "+ close(): void" },
            new Color(254, 243, 199));

        drawClassBox(g, 780, 80, 230, 175, "PacketType (Enum)",
            new String[]{ "REGISTER_REQ, RES", "CONNECT_REQ, RES", "SCREEN_FRAME, MOUSE, KEY", "DISCONNECT, CHAT, FILE", "SESSION_PERM, SYS_INFO" },
            new String[]{ "+ getCode(): byte", "+ fromByte(byte): PacketType" },
            new Color(254, 243, 199));

        // Module 2: rdp-relay-server
        g.drawString("Module 2: rdp-relay-server (Virtual Threads Concurrency & Server Dashboard)", 40, 280);

        drawClassBox(g, 40, 305, 320, 290, "RelayServer",
            new String[]{ "- onlineClients: ConcurrentHashMap", "- activeSessions: ConcurrentHashMap", "- serverSocket: ServerSocket", "- virtualThreadExecutor: ExecutorService" },
            new String[]{ "+ start(port): void", "+ stop(): void", "+ registerClient(client): void", "+ handleConnectRequest(req): void", "+ terminateSessionByAdmin(id): bool", "+ addListener(listener): void" },
            new Color(224, 242, 254));

        drawClassBox(g, 380, 305, 310, 290, "ClientHandler (Runnable)",
            new String[]{ "- socket: Socket", "- clientId: String", "- password: String", "- state: ClientState", "- currentSession: RelaySession" },
            new String[]{ "+ run(): void (Virtual Thread)", "+ handleZeroParsingRelay(): void", "+ sendPacket(packet): void", "+ sendRawPacket(type, byte[]): void", "+ closeAndCleanup(reason): void" },
            new Color(224, 242, 254));

        // Module 3: rdp-client-agent
        g.drawString("Module 3: rdp-client-agent (Host & Controller Agent)", 710, 280);

        drawClassBox(g, 710, 305, 300, 290, "RelayNetworkClient",
            new String[]{ "- socket: Socket", "- screenCaptureTask: Task", "- hostInputExecutor: Robot", "- hostConsentApproved: bool", "- hostViewOnlyMode: bool" },
            new String[]{ "+ connectAsync(ip, port): void", "+ sendConnectRequest(id, pass)", "+ sendMouseEventAsync(event)", "+ sendChatMessageAsync(msg)", "+ sendFileAsync(file): void", "+ requestRemoteSystemInfoAsync()" },
            new Color(220, 252, 231));

        g.dispose();
        save(img, "hinh2_6_class_diagram.png");
    }

    private static void drawClassBox(Graphics2D g, int x, int y, int w, int h, String name, String[] fields, String[] methods, Color hColor) {
        drawRoundRect(g, x, y, w, h, 6, Color.WHITE, new Color(148, 163, 184), 1.5f);
        g.setColor(hColor);
        g.fillRect(x, y, w, 28);
        g.setColor(new Color(148, 163, 184));
        g.drawLine(x, y + 28, x + w, y + 28);

        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString(name, x + 8, y + 19);

        g.setFont(new Font("Consolas", Font.PLAIN, 10));
        int curY = y + 46;
        for (String f : fields) {
            g.drawString(f, x + 8, curY);
            curY += 16;
        }

        g.setColor(new Color(203, 213, 225));
        g.drawLine(x, curY + 2, x + w, curY + 2);
        curY += 16;

        g.setColor(new Color(15, 23, 42));
        for (String m : methods) {
            g.drawString(m, x + 8, curY);
            curY += 16;
        }
    }

    // 10. HÌNH 2.7: MÁY TRẠNG THÁI CLIENT VÀ PHIÊN
    private static void createHinh27StateDiagram() throws IOException {
        BufferedImage img = new BufferedImage(1000, 420, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("BIỂU ĐỒ MÁY TRẠNG THÁI (STATE MACHINE) CỦA CLIENT VÀ PHIÊN RELAY", 30, 35);

        Color cBorder = new Color(148, 163, 184);

        // State Boxes
        drawRoundRect(g, 40, 140, 170, 70, 12, new Color(239, 68, 68), cBorder, 2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.drawString("DISCONNECTED", 65, 170);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.drawString("(Chưa kết nối)", 85, 190);

        drawRoundRect(g, 260, 140, 190, 70, 12, new Color(224, 242, 254), cBorder, 2f);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.drawString("IDLE (ONLINE)", 300, 165);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.drawString("(Đã cấp ID 6 số & Pass)", 285, 190);

        drawRoundRect(g, 510, 50, 210, 70, 12, new Color(245, 158, 11), cBorder, 2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("WAITING_CONSENT", 545, 75);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.drawString("(Đếm ngược 15s Host)", 545, 95);

        drawRoundRect(g, 780, 140, 180, 70, 12, new Color(243, 232, 255), cBorder, 2f);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("BEING_CONTROLLED", 805, 165);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.drawString("(Host Overlay & Robot)", 805, 190);

        drawRoundRect(g, 510, 260, 210, 70, 12, new Color(220, 252, 231), cBorder, 2f);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("CONTROLLING", 565, 285);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.drawString("(Viewer & Input Capture)", 545, 310);

        // Transitions
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(210, 175, 260, 175);
        g.setFont(new Font("Consolas", Font.BOLD, 10));
        g.drawString("connect + REGISTER_REQ", 195, 130);

        g.drawLine(450, 160, 510, 95);
        g.drawString("Nhận CONNECT_REQ", 435, 115);

        g.drawLine(720, 95, 780, 150);
        g.drawString("Chủ máy bấm [Đồng ý]", 745, 115);

        g.drawLine(450, 190, 510, 285);
        g.drawString("CONNECT_RES Ok (Controller)", 430, 240);

        // Return Transitions (Disconnect)
        g.setColor(new Color(239, 68, 68));
        float[] dash = { 5f, 5f };
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g.drawLine(780, 195, 450, 195);
        g.drawString("Bấm [Dừng chia sẻ] / DISCONNECT", 530, 210);

        g.drawLine(510, 315, 360, 210);
        g.drawString("Bấm [Ngắt kết nối]", 370, 285);

        g.dispose();
        save(img, "hinh2_7_state_diagram.png");
    }

    // 11. HÌNH 3.1: GIAO DIỆN MÔ PHỎNG SERVER DASHBOARD
    private static void createHinh31ServerDashboard() throws IOException {
        BufferedImage img = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, new Color(241, 245, 249));

        // Top bar
        g.setColor(new Color(15, 23, 42));
        g.fillRect(0, 0, 1000, 75);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.drawString("CENTRAL RELAY SERVER - HỆ THỐNG GIÁM SÁT & ĐIỀU PHỐI PHIÊN", 25, 32);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(148, 163, 184));
        g.drawString("Kiến trúc Đa luồng Java 21 Virtual Threads • Lắng nghe Port: 9000 • Cơ chế Zero-Parsing Relay", 25, 55);

        drawRoundRect(g, 770, 18, 100, 38, 6, new Color(16, 185, 129), null, 0);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g.drawString("ĐANG CHẠY", 785, 42);

        drawRoundRect(g, 880, 18, 100, 38, 6, new Color(239, 68, 68), null, 0);
        g.drawString("Dừng Server", 895, 42);

        // Table 1: Online Clients
        drawRoundRect(g, 20, 90, 465, 260, 8, Color.WHITE, new Color(203, 213, 225), 1.5f);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("1. Danh sách Client đang Online (TableView)", 35, 115);

        g.setColor(new Color(248, 250, 252));
        g.fillRect(35, 130, 435, 26);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("Client ID   Địa chỉ IP:Port       Trạng thái    Kết nối lúc", 40, 148);

        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.drawString("482 910     192.168.1.15:52104    Đang bị ĐK    08:15:20", 40, 180);
        g.drawString("731 205     192.168.1.28:52110    Đang ĐK       08:16:05", 40, 210);
        g.drawString("195 842     192.168.1.42:52118    Đang rảnh     08:20:12", 40, 240);

        // Table 2: Active Sessions
        drawRoundRect(g, 505, 90, 475, 260, 8, Color.WHITE, new Color(203, 213, 225), 1.5f);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("2. Các phiên ghép cặp hoạt động (Active Sessions)", 520, 115);

        g.setColor(new Color(248, 250, 252));
        g.fillRect(520, 130, 445, 26);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("Session ID  Controller -> Host    Đã Relay    Thao tác", 525, 148);

        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.drawString("SES-1001    731 205 -> 482 910    48.52 MB   [Ngắt phiên]", 525, 180);

        // Log Console
        drawRoundRect(g, 20, 365, 960, 175, 8, new Color(15, 23, 42), new Color(51, 65, 85), 1.5f);
        g.setColor(new Color(56, 189, 248));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("3. Nhật ký hệ thống thời gian thực (Real-time Server Log Console)", 35, 390);

        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.setColor(new Color(148, 163, 184));
        g.drawString("[08:15:00.120] Khởi động Central Relay Server thành công trên cổng 9000 (Java 21 Virtual Threads).", 35, 420);
        g.drawString("[08:15:20.450] Client đăng ký mới: ID [482 910] | IP [192.168.1.15:52104] | Máy [DESKTOP-VKU - Windows 11]", 35, 442);
        g.drawString("[08:16:05.880] Client đăng ký mới: ID [731 205] | IP [192.168.1.28:52110] | Máy [LAPTOP-ADMIN - Windows 10]", 35, 464);
        g.drawString("[08:16:12.310] Yêu cầu ghép cặp: Controller [731 205] ===> Host [482 910]", 35, 486);
        g.setColor(new Color(52, 211, 153));
        g.drawString("[08:16:15.920] Thiết lập phiên [SES-1001] thành công! Bắt đầu Zero-Parsing Relay dữ liệu màn hình & sự kiện.", 35, 508);

        g.dispose();
        save(img, "hinh3_1_server_dashboard.png");
    }

    // 12. HÌNH 3.2: GIAO DIỆN CLIENT MAINSTAGE
    private static void createHinh32ClientMainStage() throws IOException {
        BufferedImage img = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, new Color(241, 245, 249));

        g.setColor(new Color(15, 23, 42));
        g.fillRect(0, 0, 1000, 70);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.drawString("RDP REMOTE DESKTOP AGENT (HOST & CONTROLLER)", 25, 30);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(52, 211, 153));
        g.drawString("Relay Server: 127.0.0.1:9000 • [Đã kết nối Server]", 25, 52);

        Color cBorder = new Color(203, 213, 225);
        Color cHeader = new Color(248, 250, 252);

        // Left Card: Allow Control
        drawRoundRect(g, 35, 85, 440, 450, 10, Color.WHITE, cBorder, 1.5f);
        drawRoundRect(g, 55, 100, 220, 26, 12, new Color(224, 242, 254), null, 0);
        g.setColor(new Color(3, 105, 161));
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("VAI TRÒ HOST - BỊ ĐIỀU KHIỂN", 65, 118);

        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.drawString("Cho phép điều khiển", 55, 155);

        // ID Box
        drawRoundRect(g, 55, 175, 400, 75, 8, cHeader, cBorder, 1.2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.setColor(new Color(100, 116, 139));
        g.drawString("ID CỦA BẠN (6 CHỮ SỐ)", 70, 195);
        g.setFont(new Font("Consolas", Font.BOLD, 28));
        g.setColor(new Color(2, 132, 199));
        g.drawString("482 910", 70, 230);

        // Pass Box
        drawRoundRect(g, 55, 260, 400, 75, 8, cHeader, cBorder, 1.2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.setColor(new Color(100, 116, 139));
        g.drawString("MẬT KHẨU PHIÊN (4 CHỮ SỐ)", 70, 280);
        g.setFont(new Font("Consolas", Font.BOLD, 28));
        g.setColor(new Color(15, 23, 42));
        g.drawString("7392", 70, 315);

        // Options
        drawRoundRect(g, 55, 345, 400, 95, 8, cHeader, cBorder, 1.2f);
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.setColor(new Color(15, 23, 42));
        g.drawString("TÙY CHỌN BẢO MẬT & QUYỀN RIÊNG TƯ", 70, 365);
        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.drawString("[X] Yêu cầu tôi xác nhận trước khi cho phép ĐK (15s)", 70, 390);
        g.drawString("[ ] Chỉ cho phép xem màn hình (Khóa chuột & phím)", 70, 415);

        // Right Card: Remote Control
        drawRoundRect(g, 520, 85, 440, 450, 10, Color.WHITE, cBorder, 1.5f);
        drawRoundRect(g, 540, 100, 240, 26, 12, new Color(220, 252, 231), null, 0);
        g.setColor(new Color(21, 128, 61));
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("VAI TRÒ CONTROLLER - ĐIỀU KHIỂN", 550, 118);

        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.drawString("Điều khiển máy tính khác", 540, 155);

        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("ID ĐỐI TÁC", 540, 190);
        drawRoundRect(g, 540, 200, 400, 45, 6, cHeader, cBorder, 1.2f);
        g.setFont(new Font("Consolas", Font.BOLD, 16));
        g.drawString("731 205", 555, 228);

        // Recent history
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.setColor(new Color(100, 116, 139));
        g.drawString("LỊCH SỬ KẾT NỐI GẦN ĐÂY:", 540, 265);
        drawRoundRect(g, 540, 275, 120, 32, 6, cHeader, cBorder, 1.2f);
        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.setColor(new Color(15, 23, 42));
        g.drawString("🕒 731 205", 555, 295);

        drawRoundRect(g, 670, 275, 120, 32, 6, cHeader, cBorder, 1.2f);
        g.drawString("🕒 195 842", 685, 295);

        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("MẬT KHẨU ĐỐI TÁC", 540, 330);
        drawRoundRect(g, 540, 340, 400, 45, 6, cHeader, cBorder, 1.2f);
        g.setFont(new Font("Consolas", Font.BOLD, 16));
        g.drawString("••••", 555, 368);

        drawRoundRect(g, 540, 415, 400, 55, 8, new Color(2, 132, 199), null, 0);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.drawString("BẮT ĐẦU ĐIỀU KHIỂN  ➔", 645, 448);

        g.dispose();
        save(img, "hinh3_2_client_mainstage.png");
    }

    // 13. HÌNH 3.3: HOST OVERLAY VÀ CONSENT DIALOG
    private static void createHinh33HostOverlay() throws IOException {
        BufferedImage img = new BufferedImage(1000, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, Color.WHITE);

        g.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g.setColor(new Color(15, 23, 42));
        g.drawString("GIAO DIỆN BẢO MẬT PHÍA HOST: OVERLAY GÓC MÀN HÌNH VÀ CONSENT DIALOG 15S", 30, 35);

        Color cBorder = new Color(203, 213, 225);

        // Left: Host Consent Dialog
        drawRoundRect(g, 50, 70, 430, 380, 10, Color.WHITE, cBorder, 2f);
        drawRoundRect(g, 70, 90, 230, 25, 10, new Color(224, 242, 254), null, 0);
        g.setColor(new Color(3, 105, 161));
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("🛡️ BẢO MẬT PHIÊN ĐIỀU KHIỂN", 80, 107);

        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.drawString("Đối tác ID [731 205] đang yêu cầu", 70, 140);
        g.drawString("điều khiển máy bạn. Cho phép?", 70, 165);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(100, 116, 139));
        g.drawString("Hệ thống sẽ tự động từ chối nếu bạn không phản hồi sau 15 giây.", 70, 195);

        drawRoundRect(g, 70, 225, 390, 50, 6, new Color(248, 250, 252), cBorder, 1.2f);
        g.setColor(new Color(15, 23, 42));
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("[X] Chỉ cho phép xem màn hình (Khóa chuột & phím)", 85, 255);

        g.setColor(new Color(239, 68, 68));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("Tự động từ chối sau: 11 giây", 70, 305);
        drawRoundRect(g, 70, 325, 290, 12, 6, new Color(239, 68, 68), null, 0);

        drawRoundRect(g, 70, 365, 130, 45, 6, new Color(239, 68, 68), null, 0);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("✕ Từ chối", 100, 392);

        drawRoundRect(g, 220, 365, 190, 45, 6, new Color(16, 185, 129), null, 0);
        g.drawString("✓ Đồng ý (11s)", 265, 392);

        // Right: Host Overlay Stage (Floating at bottom-right)
        drawRoundRect(g, 520, 110, 440, 310, 12, new Color(15, 23, 42), new Color(239, 68, 68), 2f);
        g.setColor(new Color(239, 68, 68));
        g.fillOval(540, 135, 16, 16);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.drawString("Đang được điều khiển bởi ID: 731 205", 565, 148);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g.setColor(new Color(148, 163, 184));
        g.drawString("Chấm đỏ nhấp nháy • AlwaysOnTop • Kéo thả tự do", 565, 168);

        // Action Buttons
        drawRoundRect(g, 540, 195, 85, 34, 6, new Color(30, 41, 59), new Color(71, 85, 105), 1.2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("💬 Chat", 555, 217);

        drawRoundRect(g, 635, 195, 85, 34, 6, new Color(30, 41, 59), new Color(71, 85, 105), 1.2f);
        g.drawString("📁 File", 650, 217);

        drawRoundRect(g, 730, 195, 85, 34, 6, new Color(30, 41, 59), new Color(71, 85, 105), 1.2f);
        g.drawString("📋 Copy", 745, 217);

        drawRoundRect(g, 825, 195, 115, 34, 6, new Color(239, 68, 68), null, 0);
        g.drawString("Dừng chia sẻ", 835, 217);

        // Chat Box in Overlay
        drawRoundRect(g, 540, 245, 400, 155, 8, new Color(30, 41, 59), new Color(71, 85, 105), 1.2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Consolas", Font.PLAIN, 11));
        g.drawString("[08:16:15] Hệ thống: Phiên điều khiển bắt đầu.", 550, 270);
        g.drawString("[08:16:25] Đối tác (731 205): Chào bạn, tôi bắt đầu nhé.", 550, 295);
        g.drawString("[08:16:32] Bạn: Vâng anh kiểm tra giúp em lỗi mạng.", 550, 320);
        g.setColor(new Color(56, 189, 248));
        g.drawString("[08:17:05] Nhận file: HuongDan.pdf (124 KB)", 550, 345);

        g.dispose();
        save(img, "hinh3_3_host_overlay.png");
    }

    // 14. HÌNH 3.4: GIAO DIỆN REMOTE SESSION STAGE
    private static void createHinh34RemoteSession() throws IOException {
        BufferedImage img = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initGraphics(img, new Color(2, 6, 23));

        // Top Toolbar
        g.setColor(new Color(15, 23, 42));
        g.fillRect(0, 0, 1000, 60);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("Đối tác: 482 910", 15, 35);

        drawRoundRect(g, 150, 16, 75, 28, 8, new Color(16, 185, 129), null, 0);
        g.setFont(new Font("Consolas", Font.BOLD, 11));
        g.drawString("22 FPS", 165, 34);

        drawRoundRect(g, 235, 16, 120, 28, 8, new Color(30, 41, 59), null, 0);
        g.drawString("1920x1080 (75KB)", 240, 34);

        drawRoundRect(g, 365, 16, 100, 28, 6, new Color(2, 132, 199), null, 0);
        g.drawString("🎮 ĐK: BẬT", 378, 34);

        drawRoundRect(g, 475, 16, 105, 28, 6, new Color(30, 41, 59), null, 0);
        g.drawString("ℹ️ Máy đối tác", 482, 34);

        drawRoundRect(g, 590, 16, 85, 28, 6, new Color(30, 41, 59), null, 0);
        g.drawString("📸 Chụp ảnh", 595, 34);

        drawRoundRect(g, 685, 16, 85, 28, 6, new Color(30, 41, 59), null, 0);
        g.drawString("📁 Gửi File", 695, 34);

        drawRoundRect(g, 875, 16, 105, 28, 6, new Color(239, 68, 68), null, 0);
        g.drawString("Ngắt kết nối", 888, 34);

        // Remote Screen (Left Center)
        drawRoundRect(g, 15, 75, 690, 470, 8, new Color(30, 41, 59), new Color(71, 85, 105), 1.5f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g.drawString("[KHUNG HÌNH MÁY HOST HIỂN THỊ THỜI GIAN THỰC (1920x1080)]", 45, 230);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(148, 163, 184));
        g.drawString("• Luồng ảnh JPEG 0.6f giải mã trên Background Network Thread thành ImageFX", 45, 270);
        g.drawString("• Thu thập sự kiện Chuột (Move, Drag, Click, Scroll) chuẩn hóa ratioX, Y", 45, 300);
        g.drawString("• Bắt sự kiện Bàn phím (KeyPressed, KeyReleased) chuyển mã tương thích AWT", 45, 330);
        g.drawString("• Hỗ trợ công tắc Toggle 'Chế độ xem' để test 2 cửa sổ trên cùng một máy", 45, 360);

        // Chat Sidebar (Right)
        drawRoundRect(g, 720, 75, 265, 470, 8, new Color(15, 23, 42), new Color(71, 85, 105), 1.5f);
        g.setColor(new Color(56, 189, 248));
        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g.drawString("💬 Chat & File trực tiếp", 735, 100);

        drawRoundRect(g, 735, 120, 235, 330, 6, new Color(30, 41, 59), new Color(71, 85, 105), 1.2f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Consolas", Font.PLAIN, 10));
        g.drawString("[08:16:15] Hệ thống: Kết nối thành công!", 742, 140);
        g.drawString("[08:16:25] Bạn: Chào bạn, tôi bắt đầu nhé.", 742, 165);
        g.drawString("[08:16:32] Đối tác: Vâng anh xem giúp em.", 742, 190);
        g.setColor(new Color(56, 189, 248));
        g.drawString("[08:17:00] Đã nhận: HuongDan.pdf (124 KB)", 742, 220);

        drawRoundRect(g, 735, 470, 180, 40, 6, new Color(30, 41, 59), new Color(71, 85, 105), 1.2f);
        g.setColor(new Color(148, 163, 184));
        g.drawString("Nhập tin nhắn...", 745, 495);

        drawRoundRect(g, 920, 470, 50, 40, 6, new Color(16, 185, 129), null, 0);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("Gửi", 932, 495);

        g.dispose();
        save(img, "hinh3_4_remote_session.png");
    }
}

