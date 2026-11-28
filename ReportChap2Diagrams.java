import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.AttributedString;
import javax.imageio.ImageIO;

/**
 * Tạo các biểu đồ chương 2 theo phong cách Draw.io / StarUML chuẩn mực học thuật.
 */
public class ReportChap2Diagrams {

    private static final String OUT_DIR = "d:/DoAnLTM/report_images";

    // Bảng màu chuẩn StarUML / Draw.io (Nền trắng, chữ đen sắc nét, đường viền mảnh rõ ràng)
    private static final Color C_BG = Color.WHITE;
    private static final Color C_TEXT = new Color(24, 24, 27);
    private static final Color C_TEXT_MUTED = new Color(82, 82, 91);
    private static final Color C_LINE = new Color(38, 38, 38);
    private static final Color C_DASH_LINE = new Color(100, 116, 139);
    private static final Color C_UML_CREAM = new Color(255, 255, 232); // #FFFFE8 chuẩn StarUML
    private static final Color C_UML_NOTE = new Color(255, 251, 214);
    private static final Color C_ZONE_BG = new Color(248, 250, 252);
    private static final Color C_BOX_HDR = new Color(241, 245, 249);
    private static final Color C_SERVER_BG = new Color(239, 246, 255);
    private static final Color C_BLUE = new Color(29, 78, 216);
    private static final Color C_GREEN = new Color(21, 128, 61);
    private static final Color C_RED = new Color(185, 28, 28);

    public static void main(String[] args) throws IOException {
        new File(OUT_DIR).mkdirs();
        createAll();
    }

    public static void createAll() throws IOException {
        createGeneralModelDiagram();
        createUseCaseDiagram();
        createSeqConnectDiagram();
        createSeqStreamDiagram();
        createSeqFeaturesDiagram();
        createActivityDiagram();
        createStateMachineDiagram();
        System.out.println("SUCCESS: Generated all 7 authentic Chapter 2 diagrams in " + OUT_DIR);
    }

    private static Graphics2D initG(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(C_BG);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void save(BufferedImage img, String filename) throws IOException {
        ImageIO.write(img, "PNG", new File(OUT_DIR + "/" + filename));
    }

    private static void fillAndDrawRect(Graphics2D g, int x, int y, int w, int h, int arc, Color fill, Color border, float stroke) {
        Shape s = (arc > 0) ? new RoundRectangle2D.Float(x, y, w, h, arc, arc) : new Rectangle2D.Float(x, y, w, h);
        if (fill != null) {
            g.setColor(fill);
            g.fill(s);
        }
        if (border != null) {
            g.setColor(border);
            g.setStroke(new BasicStroke(stroke));
            g.draw(s);
        }
    }

    private static void drawDashedRect(Graphics2D g, int x, int y, int w, int h, int arc, Color fill, Color border, float stroke) {
        Shape s = (arc > 0) ? new RoundRectangle2D.Float(x, y, w, h, arc, arc) : new Rectangle2D.Float(x, y, w, h);
        if (fill != null) {
            g.setColor(fill);
            g.fill(s);
        }
        if (border != null) {
            g.setColor(border);
            g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f));
            g.draw(s);
        }
    }

    // Vẽ khung chuẩn UML với thẻ ngũ giác ở góc trên trái (StarUML style)
    private static void drawUmlFrame(Graphics2D g, int w, int h, String diagramTitle) {
        int m = 18;
        fillAndDrawRect(g, m, m, w - 2 * m, h - 2 * m, 0, Color.WHITE, C_LINE, 1.5f);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        int tabW = fm.stringWidth(diagramTitle) + 34;
        int tabH = 30;
        Polygon tab = new Polygon();
        tab.addPoint(m, m);
        tab.addPoint(m + tabW, m);
        tab.addPoint(m + tabW, m + tabH - 10);
        tab.addPoint(m + tabW - 10, m + tabH);
        tab.addPoint(m, m + tabH);
        g.setColor(new Color(248, 250, 252));
        g.fill(tab);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(tab);
        g.drawString(diagramTitle, m + 12, m + 20);
    }

    // Vẽ mũi tên hở V (UML open arrowhead) hoặc mũi tên đặc (filled triangle)
    private static void drawArrowHead(Graphics2D g, double x1, double y1, double x2, double y2, boolean filled, int size) {
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double a1 = angle - Math.PI / 7.0;
        double a2 = angle + Math.PI / 7.0;
        int ax1 = (int) Math.round(x2 - size * Math.cos(a1));
        int ay1 = (int) Math.round(y2 - size * Math.sin(a1));
        int ax2 = (int) Math.round(x2 - size * Math.cos(a2));
        int ay2 = (int) Math.round(y2 - size * Math.sin(a2));
        g.setStroke(new BasicStroke(1.4f));
        if (filled) {
            Polygon p = new Polygon(new int[]{(int) Math.round(x2), ax1, ax2}, new int[]{(int) Math.round(y2), ay1, ay2}, 3);
            g.fill(p);
        } else {
            g.drawLine((int) Math.round(x2), (int) Math.round(y2), ax1, ay1);
            g.drawLine((int) Math.round(x2), (int) Math.round(y2), ax2, ay2);
        }
    }

    private static void drawCenteredString(Graphics2D g, String text, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, y);
    }

    private static void drawUnderlinedCenteredString(Graphics2D g, String text, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        int x = cx - fm.stringWidth(text) / 2;
        AttributedString as = new AttributedString(text);
        as.addAttribute(TextAttribute.FONT, g.getFont());
        as.addAttribute(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
        g.drawString(as.getIterator(), x, y);
    }

    // Nhãn chữ có nền trắng che đường nối để dễ đọc chuẩn Draw.io
    private static void drawTextWithWhiteBg(Graphics2D g, String[] lines, int cx, int topY, Color textColor, Font font) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int maxW = 0;
        for (String line : lines) {
            maxW = Math.max(maxW, fm.stringWidth(line));
        }
        int lineH = fm.getHeight();
        int boxW = maxW + 14;
        int boxH = lines.length * lineH + 6;
        g.setColor(new Color(255, 255, 255, 240));
        g.fillRect(cx - boxW / 2, topY, boxW, boxH);
        g.setColor(textColor);
        int curY = topY + fm.getAscent() + 3;
        for (String line : lines) {
            g.drawString(line, cx - fm.stringWidth(line) / 2, curY);
            curY += lineH;
        }
    }

    // =========================================================================
    // 1. HÌNH 2.1 (2.2): MÔ HÌNH TỔNG QUÁT HỆ THỐNG (TINH GỌN CHUẨN DRAW.IO)
    // =========================================================================
    private static void createGeneralModelDiagram() throws IOException {
        int W = 1400, H = 640;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        // Tiêu đề giản dị chuẩn kỹ thuật
        g.setFont(new Font("Arial", Font.BOLD, 19));
        g.setColor(C_TEXT);
        drawCenteredString(g, "MÔ HÌNH TỔNG QUÁT HỆ THỐNG REMOTE DESKTOP QUA CENTRAL RELAY SERVER", W / 2, 36);

        // --- 1. TRÊN GIỮA: CENTRAL RELAY SERVER ---
        int srvX = 520, srvY = 72, srvW = 360, srvH = 112;
        fillAndDrawRect(g, srvX, srvY, srvW, srvH, 6, C_SERVER_BG, C_LINE, 1.8f);
        drawServerIcon(g, srvX + srvW / 2 - 13, srvY + 16);
        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(C_TEXT);
        drawCenteredString(g, "CENTRAL RELAY SERVER", srvX + srvW / 2, srvY + 68);
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(C_TEXT_MUTED);
        drawCenteredString(g, "(Máy chủ trung gian - Public IP : Port 9000)", srvX + srvW / 2, srvY + 90);

        // --- 2. MẠNG INTERNET WAN CLOUD (Trái & Phải) ---
        drawCloudShape(g, 285, 225, 220, 84, "Mạng Internet (WAN)", "Giao thức định tuyến IPv4");
        drawCloudShape(g, 895, 225, 220, 84, "Mạng Internet (WAN)", "Giao thức định tuyến IPv4");

        // --- 3. DƯỚI TRÁI: LAN 1 & CONTROLLER AGENT ---
        drawDashedRect(g, 35, 375, 485, 220, 8, C_ZONE_BG, C_DASH_LINE, 1.5f);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        g.setColor(C_TEXT_MUTED);
        g.drawString("Mạng cục bộ 1 (LAN 1 - Sau NAT)", 52, 398);

        // Controller Agent Box (tinh gọn chỉ icon + tên đối tượng)
        int ctrlX = 55, ctrlY = 430, ctrlW = 240, ctrlH = 128;
        fillAndDrawRect(g, ctrlX, ctrlY, ctrlW, ctrlH, 6, Color.WHITE, C_LINE, 1.7f);
        drawPcIcon(g, ctrlX + ctrlW / 2 - 12, ctrlY + 22);
        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(C_TEXT);
        drawCenteredString(g, "CONTROLLER AGENT", ctrlX + ctrlW / 2, ctrlY + 78);
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(C_TEXT_MUTED);
        drawCenteredString(g, "(Máy điều khiển từ xa)", ctrlX + ctrlW / 2, ctrlY + 100);

        // NAT Router 1
        drawRouterIcon(g, 340, 448, "NAT / Firewall 1");

        // --- 4. DƯỚI PHẢI: LAN 2 & HOST AGENT ---
        drawDashedRect(g, 880, 375, 485, 220, 8, C_ZONE_BG, C_DASH_LINE, 1.5f);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        g.setColor(C_TEXT_MUTED);
        g.drawString("Mạng cục bộ 2 (LAN 2 - Sau NAT)", 897, 398);

        // NAT Router 2
        drawRouterIcon(g, 950, 448, "NAT / Firewall 2");

        // Host Agent Box (tinh gọn chỉ icon + tên đối tượng)
        int hostX = 1105, hostY = 430, hostW = 240, hostH = 128;
        fillAndDrawRect(g, hostX, hostY, hostW, hostH, 6, Color.WHITE, C_LINE, 1.7f);
        drawPcIcon(g, hostX + hostW / 2 - 12, hostY + 22);
        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(C_TEXT);
        drawCenteredString(g, "HOST AGENT", hostX + hostW / 2, hostY + 78);
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(C_TEXT_MUTED);
        drawCenteredString(g, "(Máy bị điều khiển)", hostX + hostW / 2, hostY + 100);

        // --- 5. ĐƯỜNG KẾT NỐI & GIAO THỨC TINH GỌN ---
        g.setStroke(new BasicStroke(1.8f));
        // Controller <-> Router 1
        g.setColor(C_LINE);
        g.drawLine(ctrlX + ctrlW, 488, 355, 488);
        drawArrowHead(g, ctrlX + ctrlW, 488, 355, 488, true, 9);
        drawArrowHead(g, 355, 488, ctrlX + ctrlW, 488, true, 9);

        // Router 2 <-> Host
        g.drawLine(1045, 488, hostX, 488);
        drawArrowHead(g, 1045, 488, hostX, 488, true, 9);
        drawArrowHead(g, hostX, 488, 1045, 488, true, 9);

        // Nhánh Trái: Router 1 <-> Cloud 1 <-> Server
        // Luồng lên: Outbound TCP (Port 9000)
        g.setColor(C_BLUE);
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(375, 448, 375, 309);
        drawArrowHead(g, 375, 448, 375, 309, true, 9);
        g.drawLine(375, 225, 375, 105);
        g.drawLine(375, 105, srvX, 105);
        drawArrowHead(g, 375, 105, srvX, 105, true, 10);

        // Luồng xuống: Zero-Parsing Relay (TCP)
        g.setColor(C_GREEN);
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(srvX, 152, 418, 152);
        g.drawLine(418, 152, 418, 225);
        drawArrowHead(g, 418, 152, 418, 225, true, 9);
        g.drawLine(418, 309, 418, 455);
        drawArrowHead(g, 418, 309, 418, 455, true, 9);

        // Nhãn tinh gọn bên trái
        drawTextWithWhiteBg(g, new String[]{"Outbound TCP (Port 9000)"}, 255, 92, C_BLUE, new Font("Arial", Font.BOLD, 13));
        drawTextWithWhiteBg(g, new String[]{"Zero-Parsing Relay (TCP)"}, 255, 145, C_GREEN, new Font("Arial", Font.BOLD, 13));

        // Nhánh Phải: Router 2 <-> Cloud 2 <-> Server
        // Luồng lên: Outbound TCP (Port 9000)
        g.setColor(C_BLUE);
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(1025, 448, 1025, 309);
        drawArrowHead(g, 1025, 448, 1025, 309, true, 9);
        g.drawLine(1025, 225, 1025, 105);
        g.drawLine(1025, 105, srvX + srvW, 105);
        drawArrowHead(g, 1025, 105, srvX + srvW, 105, true, 10);

        // Luồng xuống: Zero-Parsing Relay (TCP)
        g.setColor(C_GREEN);
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(srvX + srvW, 152, 982, 152);
        g.drawLine(982, 152, 982, 225);
        drawArrowHead(g, 982, 152, 982, 225, true, 9);
        g.drawLine(982, 309, 982, 455);
        drawArrowHead(g, 982, 309, 982, 455, true, 9);

        // Nhãn tinh gọn bên phải
        drawTextWithWhiteBg(g, new String[]{"Outbound TCP (Port 9000)"}, 1145, 92, C_BLUE, new Font("Arial", Font.BOLD, 13));
        drawTextWithWhiteBg(g, new String[]{"Zero-Parsing Relay (TCP)"}, 1145, 145, C_GREEN, new Font("Arial", Font.BOLD, 13));

        // Đường gạch đứt giữa LAN 1 và LAN 2 minh họa lý do vượt NAT
        g.setColor(C_RED);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
        g.drawLine(450, 488, 950, 488);
        drawTextWithWhiteBg(g, new String[]{
            "X  Kết nối P2P trực tiếp bị chặn bởi NAT / Firewall"
        }, W / 2, 473, C_RED, new Font("Arial", Font.BOLD, 12));

        g.dispose();
        save(img, "hinh1_1_tong_quan_relay.png");
        save(img, "hinh2_1_mo_hinh_tong_quat.png");
    }

    private static void drawPcIcon(Graphics2D g, int x, int y) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(x, y, 24, 17);
        g.fillRect(x + 3, y + 3, 18, 11);
        g.drawLine(x + 12, y + 17, x + 12, y + 22);
        g.drawLine(x + 6, y + 22, x + 18, y + 22);
    }

    private static void drawServerIcon(Graphics2D g, int x, int y) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < 3; i++) {
            g.setColor(Color.WHITE);
            g.fillRect(x, y + i * 9, 26, 7);
            g.setColor(C_LINE);
            g.drawRect(x, y + i * 9, 26, 7);
            g.fillOval(x + 20, y + i * 9 + 2, 3, 3);
        }
    }

    private static void drawRouterIcon(Graphics2D g, int x, int y, String label) {
        // Vẽ khối Router hình trụ phẳng kiểu Draw.io / Cisco
        g.setColor(new Color(224, 242, 254));
        g.fillOval(x + 15, y + 18, 80, 40);
        g.fillRect(x + 15, y + 18, 80, 22);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(x + 15, y + 6, 80, 28);
        g.drawLine(x + 15, y + 20, x + 15, y + 40);
        g.drawLine(x + 95, y + 20, x + 95, y + 40);
        g.drawArc(x + 15, y + 26, 80, 28, 180, 180);
        // Mũi tên chéo trên mặt router
        g.drawLine(x + 38, y + 15, x + 72, y + 25);
        g.drawLine(x + 38, y + 25, x + 72, y + 15);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        drawCenteredString(g, label, x + 55, y + 73);
    }

    private static void drawCloudShape(Graphics2D g, int x, int y, int w, int h, String t1, String t2) {
        g.setColor(Color.WHITE);
        g.fillOval(x + 25, y + 5, w - 50, h - 18);
        g.fillOval(x + 5, y + 22, w / 2, h - 28);
        g.fillOval(x + w / 2 - 15, y + 20, w / 2 + 10, h - 26);
        g.setColor(new Color(148, 163, 184));
        g.setStroke(new BasicStroke(1.6f));
        Area cloud = new Area(new Ellipse2D.Float(x + 25, y + 5, w - 50, h - 18));
        cloud.add(new Area(new Ellipse2D.Float(x + 5, y + 22, w / 2f, h - 28)));
        cloud.add(new Area(new Ellipse2D.Float(x + w / 2f - 15, y + 20, w / 2f + 10, h - 26)));
        g.setColor(new Color(241, 245, 249));
        g.fill(cloud);
        g.setColor(C_LINE);
        g.draw(cloud);
        g.setFont(new Font("Arial", Font.BOLD, 13));
        drawCenteredString(g, t1, x + w / 2, y + 42);
        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(C_TEXT_MUTED);
        drawCenteredString(g, t2, x + w / 2, y + 60);
    }

    // =========================================================================
    // 2. HÌNH 2.3 (2.3.2): BIỂU ĐỒ USE CASE CHUẨN STARUML (CÓ INCLUDE & EXTEND)
    // =========================================================================
    private static void createUseCaseDiagram() throws IOException {
        int W = 1520, H = 960;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        // Khung gói hệ thống (System Boundary) chuẩn StarUML
        int sysX = 250, sysY = 35, sysW = 1020, sysH = 895;
        fillAndDrawRect(g, sysX, sysY, sysW, sysH, 0, Color.WHITE, C_LINE, 1.8f);
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.setColor(C_TEXT);
        drawCenteredString(g, "Hệ thống Remote Desktop qua Central Relay Server", sysX + sysW / 2, sysY + 28);

        // Actors bên trái & bên phải
        drawUmlActor(g, 115, 115, "Quản trị viên", "(Admin Server)");
        drawUmlActor(g, 115, 560, "Host", "(Máy bị điều khiển)");
        drawUmlActor(g, 1405, 420, "Controller", "(Máy điều khiển)");

        // --- CÁC USE CASE (ELLIPSE CHUẨN STARUML #FFFFE8) ---
        // Nhóm Admin (Top)
        int[] ucStartStop = {510, 95, 270, 58};
        int[] ucMonitor   = {510, 175, 270, 58};
        int[] ucKick      = {860, 135, 270, 58};

        // Nhóm Kết nối & Xác thực (Upper-Mid)
        int[] ucRegister  = {520, 275, 270, 60};
        int[] ucConnect   = {850, 325, 280, 62};
        int[] ucAuth      = {850, 225, 280, 56}; // <<include>> từ Connect
        int[] ucConsent   = {470, 385, 290, 64}; // <<extend>> tới Connect

        // Nhóm Phiên Điều khiển & Tiện ích (Lower-Mid & Bottom)
        int[] ucControl   = {840, 505, 280, 64}; // Trung tâm phiên ĐK của Controller
        int[] ucStream    = {470, 505, 290, 64}; // <<include>> từ Control, gắn Host
        int[] ucViewOnly  = {350, 620, 285, 62}; // <<extend>> tới Stream (Host bật)
        int[] ucInput     = {850, 630, 270, 58}; // <<extend>> tới Control
        int[] ucFileChat  = {500, 730, 285, 64}; // <<extend>> tới Control (Host & Ctrl dùng chung)
        int[] ucSysInfo   = {850, 740, 285, 64}; // <<extend>> tới Control
        int[] ucDisconn   = {550, 835, 270, 58}; // Cả Host & Ctrl

        // VẼ ĐƯỜNG LIÊN KẾT ASSOCIATION (Nét liền mảnh, trước khi vẽ oval để oval đè gọn đầu dây)
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.3f));

        // Admin associations
        int admRx = 140, admCy = 155;
        g.drawLine(admRx, admCy - 15, ucStartStop[0], ucStartStop[1] + 29);
        g.drawLine(admRx, admCy, ucMonitor[0], ucMonitor[1] + 29);
        g.drawLine(admRx, admCy + 15, 420, 260);
        g.drawLine(420, 260, 800, 260);
        g.drawLine(800, 260, ucKick[0], ucKick[1] + 29);

        // Host associations
        int hstRx = 140, hstCy = 600;
        g.drawLine(hstRx, hstCy - 45, 360, 305); // to Register
        g.drawLine(360, 305, ucRegister[0], ucRegister[1] + 30);
        g.drawLine(hstRx, hstCy - 25, ucConsent[0], ucConsent[1] + 32);
        g.drawLine(hstRx, hstCy - 5, ucStream[0], ucStream[1] + 32);
        g.drawLine(hstRx, hstCy + 15, ucViewOnly[0], ucViewOnly[1] + 31);
        g.drawLine(hstRx, hstCy + 35, ucFileChat[0], ucFileChat[1] + 32);
        g.drawLine(hstRx, hstCy + 55, ucDisconn[0], ucDisconn[1] + 29);

        // Controller associations
        int ctlLx = 1380, ctlCy = 460;
        g.drawLine(ctlLx, ctlCy - 45, 1180, 305); // to Register
        g.drawLine(1180, 305, ucRegister[0] + ucRegister[2], ucRegister[1] + 30);
        g.drawLine(ctlLx, ctlCy - 20, ucConnect[0] + ucConnect[2], ucConnect[1] + 31);
        g.drawLine(ctlLx, ctlCy + 5, ucControl[0] + ucControl[2], ucControl[1] + 32);
        g.drawLine(ctlLx, ctlCy + 30, 1210, 772);
        g.drawLine(1210, 772, ucSysInfo[0] + ucSysInfo[2], ucSysInfo[1] + 32);
        g.drawLine(ctlLx, ctlCy + 45, 1230, 864);
        g.drawLine(1230, 864, ucDisconn[0] + ucDisconn[2], ucDisconn[1] + 29);

        // VẼ QUAN HỆ <<include>> VÀ <<extend>> (Đường gạch đứt + Mũi tên hở V)
        // 1. Connect --<<include>>--> Auth (hướng lên)
        drawUmlDep(g, 990, ucConnect[1], 990, ucAuth[1] + ucAuth[3], "«include»", 990, 297);
        // 2. Host Consent --<<extend>>--> Connect (sang phải)
        drawUmlDep(g, ucConsent[0] + ucConsent[2], ucConsent[1] + 25, ucConnect[0], ucConnect[1] + 38, "«extend»", 795, 380);
        // 3. Control --<<include>>--> Stream (sang trái)
        drawUmlDep(g, ucControl[0], ucControl[1] + 32, ucStream[0] + ucStream[2], ucStream[1] + 32, "«include»", 800, 530);
        // 4. View-Only --<<extend>>--> Stream (hướng lên)
        drawUmlDep(g, ucViewOnly[0] + 180, ucViewOnly[1], ucStream[0] + 105, ucStream[1] + ucStream[3], "«extend»", 550, 588);
        // 5. Input Control --<<extend>>--> Control (hướng lên)
        drawUmlDep(g, ucInput[0] + 135, ucInput[1], ucControl[0] + 140, ucControl[1] + ucControl[3], "«extend»", 985, 594);
        // 6. File & Chat --<<extend>>--> Control (chéo lên phải)
        drawUmlDep(g, ucFileChat[0] + 230, ucFileChat[1] + 6, ucControl[0] + 55, ucControl[1] + ucControl[3], "«extend»", 790, 646);
        // 7. System Info & Snapshot --<<extend>>--> Control (đi vòng phải lên Control)
        int[] sx = {ucSysInfo[0] + ucSysInfo[2] - 20, 1165, 1165, ucControl[0] + ucControl[2] - 20};
        int[] sy = {ucSysInfo[1] + 15, 755, 552, 552};
        drawUmlDepPoly(g, sx, sy, "«extend»", 1165, 650);

        // VẼ CÁC HÌNH ELIP USE CASE ĐÈ LÊN TRÊN
        drawUmlUseCase(g, ucStartStop, "Khởi động / Dừng", "Central Relay Server");
        drawUmlUseCase(g, ucMonitor, "Giám sát Client Online", "& Băng thông phiên");
        drawUmlUseCase(g, ucKick, "Ngắt phiên bắt buộc", "(Admin Disconnect)");

        drawUmlUseCase(g, ucRegister, "Đăng ký kết nối", "(Nhận ID 6 số & Mật khẩu)");
        drawUmlUseCase(g, ucAuth, "Xác thực ID & Mật khẩu", "(Kiểm tra trạng thái đối tác)");
        drawUmlUseCase(g, ucConnect, "Yêu cầu ghép cặp", "điều khiển từ xa");
        drawUmlUseCase(g, ucConsent, "Xác nhận quyền truy cập", "(Host Consent đếm ngược 15s)");

        drawUmlUseCase(g, ucControl, "Điều khiển máy tính", "từ xa trong phiên");
        drawUmlUseCase(g, ucStream, "Chia sẻ & Chiếu màn hình", "(AWT Robot + JPEG 0.6f)");
        drawUmlUseCase(g, ucViewOnly, "Bật chế độ Chỉ xem", "(View-Only Authorization)");
        drawUmlUseCase(g, ucInput, "Điều khiển Chuột", "& Bàn phím từ xa");
        drawUmlUseCase(g, ucFileChat, "Chat trực tiếp, Truyền File", "32KB & Sync Clipboard");
        drawUmlUseCase(g, ucSysInfo, "Truy vấn System Info", "& Chụp ảnh Snapshot");
        drawUmlUseCase(g, ucDisconn, "Ngắt phiên kết nối", "(Hoàn tất / Dừng chia sẻ)");

        g.dispose();
        save(img, "hinh2_2_usecase.png");
    }

    private static void drawUmlActor(Graphics2D g, int cx, int topY, String name, String sub) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.6f));
        g.drawOval(cx - 14, topY, 28, 28);
        g.drawLine(cx, topY + 28, cx, topY + 68);
        g.drawLine(cx - 22, topY + 42, cx + 22, topY + 42);
        g.drawLine(cx, topY + 68, cx - 18, topY + 100);
        g.drawLine(cx, topY + 68, cx + 18, topY + 100);
        g.setFont(new Font("Arial", Font.BOLD, 13));
        drawCenteredString(g, name, cx, topY + 120);
        if (sub != null && !sub.isEmpty()) {
            g.setFont(new Font("Arial", Font.PLAIN, 11));
            g.setColor(C_TEXT_MUTED);
            drawCenteredString(g, sub, cx, topY + 136);
        }
    }

    private static void drawUmlUseCase(Graphics2D g, int[] r, String l1, String l2) {
        g.setColor(C_UML_CREAM);
        g.fillOval(r[0], r[1], r[2], r[3]);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.4f));
        g.drawOval(r[0], r[1], r[2], r[3]);
        g.setColor(C_TEXT);
        if (l2 == null || l2.isEmpty()) {
            g.setFont(new Font("Arial", Font.BOLD, 12));
            drawCenteredString(g, l1, r[0] + r[2] / 2, r[1] + r[3] / 2 + 5);
        } else {
            g.setFont(new Font("Arial", Font.BOLD, 12));
            drawCenteredString(g, l1, r[0] + r[2] / 2, r[1] + r[3] / 2 - 2);
            g.setFont(new Font("Arial", Font.PLAIN, 11));
            drawCenteredString(g, l2, r[0] + r[2] / 2, r[1] + r[3] / 2 + 14);
        }
    }

    private static void drawUmlDep(Graphics2D g, int x1, int y1, int x2, int y2, String label, int lx, int ly) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
        g.drawLine(x1, y1, x2, y2);
        drawArrowHead(g, x1, y1, x2, y2, false, 10);
        drawTextWithWhiteBg(g, new String[]{label}, lx, ly - 10, C_TEXT, new Font("Arial", Font.ITALIC, 12));
    }

    private static void drawUmlDepPoly(Graphics2D g, int[] xs, int[] ys, String label, int lx, int ly) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
        for (int i = 0; i < xs.length - 1; i++) {
            g.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }
        int n = xs.length;
        drawArrowHead(g, xs[n - 2], ys[n - 2], xs[n - 1], ys[n - 1], false, 10);
        drawTextWithWhiteBg(g, new String[]{label}, lx, ly - 10, C_TEXT, new Font("Arial", Font.ITALIC, 12));
    }

    // =========================================================================
    // HELPER BIỂU ĐỒ TUẦN TỰ CHUẨN STARUML
    // =========================================================================
    private static void drawSeqLifeline(Graphics2D g, int cx, int topY, int endY, String objLabel) {
        g.setFont(new Font("Arial", Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        int bw = Math.max(185, fm.stringWidth(objLabel) + 34);
        int bh = 42;
        fillAndDrawRect(g, cx - bw / 2, topY, bw, bh, 0, C_UML_CREAM, C_LINE, 1.4f);
        g.setColor(C_TEXT);
        drawUnderlinedCenteredString(g, objLabel, cx, topY + 26);

        g.setColor(C_DASH_LINE);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
        g.drawLine(cx, topY + bh, cx, endY);
    }

    private static void drawActivation(Graphics2D g, int cx, int y1, int y2) {
        fillAndDrawRect(g, cx - 7, y1, 14, y2 - y1, 0, Color.WHITE, C_LINE, 1.2f);
    }

    private static void drawSeqMsg(Graphics2D g, int x1, int x2, int y, String label, boolean isReturn) {
        g.setColor(C_LINE);
        if (isReturn) {
            g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
            g.drawLine(x1, y, x2, y);
            drawArrowHead(g, x1, y, x2, y, false, 10);
        } else {
            g.setStroke(new BasicStroke(1.4f));
            g.drawLine(x1, y, x2, y);
            drawArrowHead(g, x1, y, x2, y, true, 10);
        }
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();
        int mid = (x1 + x2) / 2;
        int tw = fm.stringWidth(label);
        g.setColor(new Color(255, 255, 255, 230));
        g.fillRect(mid - tw / 2 - 4, y - 19, tw + 8, 15);
        g.setColor(C_TEXT);
        g.drawString(label, mid - tw / 2, y - 6);
    }

    private static void drawSelfCall(Graphics2D g, int cx, int y, String label, boolean onLeft) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.3f));
        int dir = onLeft ? -1 : 1;
        int ox = cx + dir * 36;
        g.drawLine(cx + dir * 7, y, ox, y);
        g.drawLine(ox, y, ox, y + 22);
        g.drawLine(ox, y + 22, cx + dir * 7, y + 22);
        drawArrowHead(g, ox, y + 22, cx + dir * 7, y + 22, true, 8);

        g.setFont(new Font("Arial", Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(label);
        if (onLeft) {
            g.setColor(new Color(255, 255, 255, 235));
            g.fillRect(ox - tw - 12, y + 2, tw + 8, 17);
            g.setColor(C_TEXT);
            g.drawString(label, ox - tw - 8, y + 15);
        } else {
            g.setColor(new Color(255, 255, 255, 235));
            g.fillRect(ox + 6, y + 2, tw + 8, 17);
            g.setColor(C_TEXT);
            g.drawString(label, ox + 10, y + 15);
        }
    }

    private static void drawFragment(Graphics2D g, int x, int y, int w, int h, String op, String guard, int[] dividerYs) {
        drawFragment(g, x, y, w, h, op, guard, -1, dividerYs);
    }

    private static void drawFragment(Graphics2D g, int x, int y, int w, int h, String op, String guard, int guardX, int[] dividerYs) {
        g.setColor(new Color(100, 116, 139));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRect(x, y, w, h);

        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int pw = fm.stringWidth(op) + 22;
        int ph = 22;
        Polygon tab = new Polygon(new int[]{x, x + pw, x + pw, x + pw - 7, x},
                                  new int[]{y, y, y + ph - 7, y + ph, y + ph}, 5);
        g.setColor(new Color(241, 245, 249));
        g.fill(tab);
        g.setColor(new Color(100, 116, 139));
        g.draw(tab);
        g.setColor(C_TEXT);
        g.drawString(op, x + 7, y + 15);

        if (guard != null && !guard.isEmpty()) {
            g.setFont(new Font("Arial", Font.BOLD, 12));
            FontMetrics gfm = g.getFontMetrics();
            int gx = (guardX > 0) ? guardX : (x + pw + 10);
            int gw = gfm.stringWidth(guard);
            g.setColor(new Color(255, 255, 255, 235));
            g.fillRect(gx - 4, y + 3, gw + 8, 17);
            g.setColor(C_TEXT);
            g.drawString(guard, gx, y + 16);
        }

        if (dividerYs != null) {
            g.setColor(new Color(148, 163, 184));
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
            for (int dy : dividerYs) {
                g.drawLine(x, dy, x + w, dy);
            }
        }
    }

    private static void drawGuardText(Graphics2D g, String text, int x, int y, Color color) {
        g.setFont(new Font("Arial", Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(255, 255, 255, 235));
        g.fillRect(x - 4, y - 12, fm.stringWidth(text) + 8, 15);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private static void drawUmlNote(Graphics2D g, int x, int y, int w, int h, String[] lines) {
        int fold = 12;
        Polygon poly = new Polygon(
            new int[]{x, x + w - fold, x + w, x + w, x},
            new int[]{y, y, y + fold, y + h, y + h}, 5);
        g.setColor(C_UML_NOTE);
        g.fill(poly);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.1f));
        g.draw(poly);
        g.drawLine(x + w - fold, y, x + w - fold, y + fold);
        g.drawLine(x + w - fold, y + fold, x + w, y + fold);

        g.setFont(new Font("Arial", Font.PLAIN, 11));
        int cy = y + 18;
        for (String l : lines) {
            g.drawString(l, x + 10, cy);
            cy += 16;
        }
    }

    // =========================================================================
    // 3. HÌNH 2.4 (2.3.3 - 1): SEQUENCE ĐĂNG KÝ, GHÉP CẶP & HOST CONSENT 15S
    // =========================================================================
    private static void createSeqConnectDiagram() throws IOException {
        int W = 1480, H = 940;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        drawUmlFrame(g, W, H, "sd  Đăng ký Client, Ghép cặp & Xác nhận Host Consent 15s");

        int cX = 250, sX = 740, hX = 1230;
        drawSeqLifeline(g, cX, 65, H - 45, "controller : ControllerAgent");
        drawSeqLifeline(g, sX, 65, H - 45, "server : RelayServer");
        drawSeqLifeline(g, hX, 65, H - 45, "host : HostAgent");

        // Activation bars chính
        drawActivation(g, cX, 130, 875);
        drawActivation(g, sX, 135, 875);
        drawActivation(g, hX, 200, 875);

        drawSeqMsg(g, cX + 7, sX - 7, 145, "1: REGISTER_REQ (hostname, osName)", false);
        drawSeqMsg(g, sX - 7, cX + 7, 178, "2: REGISTER_RES (ID: 123456, pass: 7890)", true);

        drawSeqMsg(g, hX - 7, sX + 7, 215, "3: REGISTER_REQ (hostname, osName)", false);
        drawSeqMsg(g, sX + 7, hX - 7, 248, "4: REGISTER_RES (ID: 654321, pass: 4321)", true);

        drawSeqMsg(g, cX + 7, sX - 7, 290, "5: CONNECT_REQ (targetId: 654321, pass: 4321)", false);
        drawSelfCall(g, sX, 305, "6: verifyTargetAndPassword()", false);

        // alt Fragment 1: Kiểm tra mật khẩu & trạng thái trên Server
        drawFragment(g, 90, 355, 1300, 505, "alt", "[Kiểm tra ID & Mật khẩu trên Server]", 268, new int[]{432});

        drawGuardText(g, "[Không tìm thấy ID || Sai mật khẩu || Host đang bận]", 268, 392, C_TEXT_MUTED);
        drawSeqMsg(g, sX - 7, cX + 7, 418, "7a: CONNECT_RES (success=false, errorMsg)", true);

        drawGuardText(g, "[Hợp lệ - Ghép cặp thành công]", 268, 452, C_TEXT);
        drawSeqMsg(g, sX - 7, cX + 7, 472, "7b: CONNECT_RES (success=true, role=CONTROLLER, partnerId)", true);
        drawSeqMsg(g, sX + 7, hX - 7, 495, "8: CONNECT_RES (success=true, role=HOST, partnerId)", true);

        // Nested alt Fragment 2: Host Consent
        drawFragment(g, 125, 515, 1235, 330, "alt", "[Tùy chọn requireHostConsent trên máy Host]", 268, new int[]{770});

        drawGuardText(g, "[requireHostConsent == true]", 268, 552, C_TEXT);

        drawSeqMsg(g, hX - 7, sX + 7, 568, "9a: SESSION_PERMISSION (waitingConsent=true)", false);
        drawSeqMsg(g, sX - 7, cX + 7, 586, "10a: Forward SESSION_PERMISSION (Đang chờ Host...)", true);
        drawSelfCall(g, hX, 600, "11: showHostConsentDialog(15s)", true);

        // Nested alt 3: Kết quả đếm ngược 15s
        drawFragment(g, 160, 640, 1170, 120, "alt", "[Phản hồi từ chủ máy Host trong 15 giây]", 268, new int[]{706});
        drawGuardText(g, "[Chủ máy nhấn Đồng ý]", 268, 672, C_TEXT);
        drawSeqMsg(g, hX - 7, sX + 7, 686, "12a: SESSION_PERMISSION (granted=true, viewOnly)", false);
        drawSeqMsg(g, sX - 7, cX + 7, 696, "13a: Forward SESSION_PERMISSION -> Bắt đầu nhận ảnh", true);

        drawGuardText(g, "[Nhấn Từ chối || Hết giờ 15s]", 268, 725, C_TEXT);
        drawSeqMsg(g, hX - 7, sX + 7, 740, "12b: DISCONNECT (\"Host từ chối hoặc hết 15s\")", false);
        drawSeqMsg(g, sX - 7, cX + 7, 750, "13b: Forward DISCONNECT -> Hủy phiên", true);

        drawGuardText(g, "[else: Tự động vào phiên (requireHostConsent == false)]", 268, 790, C_TEXT);
        drawSeqMsg(g, hX - 7, sX + 7, 812, "9b: SESSION_PERMISSION (granted=true, viewOnly)", false);
        drawSeqMsg(g, sX - 7, cX + 7, 828, "10b: Forward SESSION_PERMISSION & Bắt đầu ScreenCaptureTask", true);

        g.dispose();
        save(img, "hinh2_3_sequence_connect.png");
    }

    // =========================================================================
    // 4. HÌNH 2.5 (2.3.3 - 2): SEQUENCE ZERO-PARSING RELAY STREAM & INPUT
    // =========================================================================
    private static void createSeqStreamDiagram() throws IOException {
        int W = 1480, H = 850;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        drawUmlFrame(g, W, H, "sd  Luồng truyền màn hình & Điều khiển Chuột/Phím (Zero-Parsing Relay)");

        int hX = 250, sX = 740, cX = 1230;
        drawSeqLifeline(g, hX, 65, H - 45, "host : HostAgent");
        drawSeqLifeline(g, sX, 65, H - 45, "server : RelayServer");
        drawSeqLifeline(g, cX, 65, H - 45, "controller : ControllerAgent");

        drawActivation(g, hX, 125, 785);
        drawActivation(g, sX, 145, 785);
        drawActivation(g, cX, 240, 785);

        // Vòng lặp chính trong phiên
        drawFragment(g, 80, 120, 1320, 655, "loop", "[while inActiveSession == true]", 268, new int[]{370});

        // Nhánh trên: Luồng chiếu màn hình 30 FPS
        drawGuardText(g, "Luồng 1: Truyền phát màn hình thời gian thực (~25-30 FPS)", 268, 160, C_TEXT_MUTED);

        drawSelfCall(g, hX, 175, "1: Robot.createScreenCapture() -> JPEG (0.6f)", false);
        drawSeqMsg(g, hX + 7, sX - 7, 218, "2: SCREEN_FRAME (Header 5B + raw JPEG payload)", false);

        drawUmlNote(g, 765, 225, 345, 64, new String[]{
            "Cơ chế Zero-Parsing Relay trên Server:",
            "- Chỉ đọc 5-byte Header [1B Type + 4B Length]",
            "- Đẩy thẳng raw byte[] sang Socket đối tác (không giải mã)"
        });

        drawSeqMsg(g, sX + 7, cX - 7, 308, "3: Forward SCREEN_FRAME (raw bytes + cộng dồn traffic)", true);
        drawSelfCall(g, cX, 322, "4: Giải mã Image nền -> Platform.runLater(ImageView)", true);

        // Nhánh dưới: Luồng điều khiển Chuột & Bàn phím
        drawGuardText(g, "Luồng 2: Phản hồi sự kiện Chuột & Bàn phím", 268, 392, C_TEXT_MUTED);

        drawFragment(g, 110, 405, 1260, 350, "opt", "[controller.inputControlEnabled == true]", 268, null);

        drawSeqMsg(g, cX - 7, sX + 7, 455, "5: MOUSE_EVENT (action, ratioX, ratioY, button)", false);
        drawSeqMsg(g, sX - 7, hX + 7, 482, "6: Forward MOUSE_EVENT (Zero-Parsing)", true);

        drawSeqMsg(g, cX - 7, sX + 7, 525, "7: KEY_EVENT (PRESS / RELEASE, keyCode)", false);
        drawSeqMsg(g, sX - 7, hX + 7, 552, "8: Forward KEY_EVENT (Zero-Parsing)", true);

        drawFragment(g, 140, 580, 1000, 160, "alt", "[Kiểm tra quyền View-Only trên máy Host]", 268, new int[]{676});
        drawGuardText(g, "[hostConsentApproved && !hostViewOnlyMode]", 268, 616, C_TEXT);
        drawSelfCall(g, hX, 624, "9a: hostInputExecutor.execute(AWT Robot)", false);

        drawGuardText(g, "[else: Chế độ Chỉ xem (hostViewOnlyMode == true)]", 268, 698, C_TEXT);
        drawSelfCall(g, hX, 706, "9b: ignoreInputEvent() (Bỏ qua thao tác)", false);

        g.dispose();
        save(img, "hinh2_4_sequence_stream.png");
    }

    // =========================================================================
    // 5. HÌNH 2.6 (2.3.3 - 3): SEQUENCE TÍNH NĂNG MỞ RỘNG (CHAT, FILE, INFO)
    // =========================================================================
    private static void createSeqFeaturesDiagram() throws IOException {
        int W = 1480, H = 860;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        drawUmlFrame(g, W, H, "sd  Chức năng mở rộng: Chat trực tiếp, Truyền File 32KB, Clipboard & System Info");

        int cX = 250, sX = 740, hX = 1230;
        drawSeqLifeline(g, cX, 65, H - 45, "controller : ControllerAgent");
        drawSeqLifeline(g, sX, 65, H - 45, "server : RelayServer");
        drawSeqLifeline(g, hX, 65, H - 45, "host : HostAgent");

        drawActivation(g, cX, 125, 795);
        drawActivation(g, sX, 130, 795);
        drawActivation(g, hX, 145, 795);

        // Khối 1: Chat & Clipboard
        drawFragment(g, 90, 118, 1300, 145, "opt", "[Nhắn tin Chat trực tiếp & Đồng bộ Clipboard]", 268, null);
        drawSeqMsg(g, cX + 7, sX - 7, 165, "1: CHAT_MESSAGE (senderId, message, timestamp)", false);
        drawSeqMsg(g, sX + 7, hX - 7, 185, "2: Forward CHAT_MESSAGE -> Hiển thị lên HostOverlay", true);

        drawSeqMsg(g, cX + 7, sX - 7, 222, "3: CLIPBOARD_SYNC (senderId, textContent)", false);
        drawSeqMsg(g, sX + 7, hX - 7, 242, "4: Forward CLIPBOARD_SYNC -> Cập nhật Clipboard hệ thống", true);

        // Khối 2: Chunked File Transfer 32KB
        drawFragment(g, 90, 280, 1300, 265, "opt", "[Truyền tệp tin phân đoạn (Chunked File Transfer 32KB)]", 268, null);
        drawSeqMsg(g, cX + 7, sX - 7, 325, "5: FILE_TRANSFER (START, fileName, totalSize)", false);
        drawSeqMsg(g, sX + 7, hX - 7, 345, "6: Forward START -> Tạo file tạm trên Host", true);

        drawFragment(g, 135, 365, 1210, 105, "loop", "[Cắt file thành từng khối 32 KB cho đến hết]", 268, null);
        drawSeqMsg(g, cX + 7, sX - 7, 408, "7: FILE_TRANSFER (CHUNK, data[32KB])", false);
        drawSeqMsg(g, sX + 7, hX - 7, 430, "8: Forward CHUNK -> Ghi luồng FileOutputStream & update Progress", true);

        drawSeqMsg(g, cX + 7, sX - 7, 502, "9: FILE_TRANSFER (COMPLETE)", false);
        drawSeqMsg(g, sX + 7, hX - 7, 524, "10: Forward COMPLETE -> Đóng stream, lưu tại Downloads/RDP_Files", true);

        // Khối 3: Remote System Info
        drawFragment(g, 90, 565, 1300, 225, "opt", "[Truy vấn thông tin phần cứng đối tác (Remote System Info)]", 268, null);
        drawSeqMsg(g, cX + 7, sX - 7, 610, "11: SYSTEM_INFO_REQ (Empty Payload)", false);
        drawSeqMsg(g, sX + 7, hX - 7, 635, "12: Forward SYSTEM_INFO_REQ", true);
        drawSelfCall(g, hX, 650, "13: HostSystemInfoCollector.collect(OS, CPU, RAM, Disks)", true);
        drawSeqMsg(g, hX - 7, sX + 7, 710, "14: SYSTEM_INFO_RES (SystemInfoResponsePayload)", false);
        drawSeqMsg(g, sX - 7, cX + 7, 740, "15: Forward SYSTEM_INFO_RES -> Hiển thị RemoteSystemInfoStage", true);

        g.dispose();
        save(img, "hinh2_5_sequence_features.png");
    }

    // =========================================================================
    // 6. HÌNH 2.7 (2.3.4): BIỂU ĐỒ HOẠT ĐỘNG CÓ SWIMLANES (ACTIVITY DIAGRAM)
    // =========================================================================
    private static void createActivityDiagram() throws IOException {
        int W = 1560, H = 1140;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        drawUmlFrame(g, W, H, "act  Luồng hoạt động tổng thể của hệ thống Remote Desktop");

        // 3 Swimlanes dọc (Partitions)
        int topY = 58, botY = H - 28;
        int l1X = 32, l2X = 536, l3X = 1040;
        String[] lanes = {
            "Controller Agent (Máy điều khiển)",
            "Central Relay Server (Máy chủ trung gian)",
            "Host Agent (Máy bị điều khiển)"
        };
        int[] xs = {l1X, l2X, l3X};
        int[] widths = {504, 504, 488};

        for (int i = 0; i < 3; i++) {
            fillAndDrawRect(g, xs[i], topY, widths[i], 36, 0, C_BOX_HDR, C_LINE, 1.4f);
            fillAndDrawRect(g, xs[i], topY + 36, widths[i], botY - topY - 36, 0, Color.WHITE, C_LINE, 1.4f);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.setColor(C_TEXT);
            drawCenteredString(g, lanes[i], xs[i] + widths[i] / 2, topY + 23);
        }

        int cMid = l1X + widths[0] / 2;   // 284
        int sMid = l2X + widths[1] / 2;   // 788
        int hMid = l3X + widths[2] / 2;   // 1284

        // 1. Initial Node ở Controller
        g.setColor(C_LINE);
        g.fillOval(cMid - 11, 115, 22, 22);
        drawOrthArrow(g, new int[]{cMid, cMid}, new int[]{137, 160});

        // Controller: Kết nối Server & Gửi REGISTER_REQ
        drawActBox(g, cMid, 160, 260, 48, "Mở Socket TCP:9000", "Gửi REGISTER_REQ");
        drawOrthArrow(g, new int[]{cMid + 130, sMid - 140}, new int[]{184, 184});

        // Server: Cấp ID 6 số & Mật khẩu
        drawActBox(g, sMid, 160, 280, 48, "Virtual Thread tiếp nhận", "Cấp ID 6 số & Pass 4 số");
        drawOrthArrow(g, new int[]{sMid, sMid, cMid + 130}, new int[]{208, 250, 250});

        // Controller: Nhập ID & Pass đối tác -> Gửi CONNECT_REQ
        drawActBox(g, cMid, 226, 260, 52, "Nhập ID & Mật khẩu Host", "Gửi CONNECT_REQ");
        drawOrthArrow(g, new int[]{cMid, cMid, sMid - 48}, new int[]{278, 320, 320});

        // Server Decision 1: ID & Mật khẩu hợp lệ? (rx=48, ry=28)
        drawDiamond(g, sMid, 320, 48, 28, "Hợp lệ?");
        drawOrthArrowWithLabel(g, new int[]{sMid, sMid, cMid + 120}, new int[]{348, 385, 385}, "[Sai Pass / Đang bận]", 595, 368);
        drawActBox(g, cMid, 362, 240, 46, "Hiển thị lỗi kết nối", "(Thử nhập lại)");

        // Nhánh Đúng -> sang phải -> Server tạo RelaySession -> Gửi CONNECT_RES tới Host
        drawOrthArrowWithLabel(g, new int[]{sMid + 48, hMid - 135}, new int[]{320, 320}, "[Hợp lệ -> Tạo RelaySession]", 980, 302);
        drawActBox(g, hMid, 296, 270, 48, "Nhận CONNECT_RES", "(Thông báo Partner ID)");
        drawOrthArrow(g, new int[]{hMid, hMid}, new int[]{344, 384});

        // Host Decision 2: Bật Host Consent 15s?
        drawDiamond(g, hMid, 412, 48, 28, "Consent?");
        drawOrthArrowWithLabel(g, new int[]{hMid, hMid}, new int[]{440, 470}, "[Có]", hMid + 26, 446);
        drawActBox(g, hMid, 470, 260, 48, "Popup Consent đếm 15s", "Chờ chủ máy xác nhận");
        drawOrthArrow(g, new int[]{hMid, hMid}, new int[]{518, 544});
        drawDiamond(g, hMid, 570, 46, 26, "Đồng ý?");

        // Nhánh Từ chối / Hết 15s -> sang trái qua Server -> đóng phiên -> End
        drawOrthArrowWithLabel(g, new int[]{hMid - 46, sMid + 135}, new int[]{570, 570}, "[Từ chối / Timeout 15s]", 1055, 554);
        drawActBox(g, sMid, 546, 270, 48, "Hủy RelaySession", "Đẩy DISCONNECT tới Controller");
        drawOrthArrow(g, new int[]{sMid - 135, cMid + 130}, new int[]{570, 570});
        drawActBox(g, cMid, 546, 260, 48, "Thông báo bị từ chối", "& Trở về MainStage");
        drawOrthArrow(g, new int[]{cMid - 130, 68, 68, cMid - 14}, new int[]{570, 570, 1085, 1085});

        // Nhánh Không cần Consent HOẶC Chủ máy Đồng ý -> Vào Fork Bar!
        drawOrthArrowWithLabel(g, new int[]{hMid + 48, hMid + 195, hMid + 195, hMid + 110},
                new int[]{412, 412, 638, 638}, "[Không]", hMid + 130, 396);
        drawOrthArrowWithLabel(g, new int[]{hMid, hMid}, new int[]{596, 635}, "[Đồng ý]", hMid + 32, 610);

        // Thanh Fork Synchronization Bar
        g.setColor(C_LINE);
        g.fillRect(cMid - 160, 635, 1280, 7);
        drawTextWithWhiteBg(g, new String[]{"Vào phiên song song (Fork): Bật RemoteSessionStage & HostOverlay"}, sMid, 628, C_BLUE, new Font("Arial", Font.BOLD, 12));

        // Luồng Trái (Controller -> Server -> Host: Điều khiển & Tiện ích)
        drawOrthArrow(g, new int[]{cMid, cMid}, new int[]{642, 675});
        drawActBox(g, cMid, 675, 290, 58, "Tương tác trên RemoteSession:", "Mouse/Key, Chat, File 32KB, SysInfo");
        drawOrthArrow(g, new int[]{cMid + 145, sMid - 140}, new int[]{704, 704});

        drawActBox(g, sMid, 675, 280, 58, "Zero-Parsing Relay:", "Đẩy thẳng byte[] & cộng Traffic");
        drawOrthArrow(g, new int[]{sMid + 140, hMid - 125}, new int[]{704, 704});

        drawActBox(g, hMid, 675, 250, 58, "Kiểm tra View-Only Mode", "Nếu mở -> Thực thi AWT Robot");

        // Luồng Phải (Host -> Server -> Controller: Screen Frame 30 FPS)
        drawOrthArrow(g, new int[]{hMid, hMid}, new int[]{733, 770});
        drawActBox(g, hMid, 770, 270, 54, "Chụp màn hình (AWT Robot)", "Nén JPEG 0.6f -> SCREEN_FRAME");
        drawOrthArrow(g, new int[]{hMid - 135, sMid + 140}, new int[]{797, 797});

        drawActBox(g, sMid, 770, 280, 54, "Zero-Parsing Relay (30 FPS):", "Không giải mã JPEG, forward byte[]");
        drawOrthArrow(g, new int[]{sMid - 140, cMid + 145}, new int[]{797, 797});

        drawActBox(g, cMid, 770, 290, 54, "Giải mã JPEG trên luồng nền", "Platform.runLater(ImageView)");

        // Thanh Join Bar (Khi kết thúc phiên)
        drawOrthArrow(g, new int[]{cMid, cMid}, new int[]{824, 870});
        drawOrthArrow(g, new int[]{sMid, sMid}, new int[]{824, 870});
        drawOrthArrow(g, new int[]{hMid, hMid}, new int[]{824, 870});

        g.setColor(C_LINE);
        g.fillRect(cMid - 160, 870, 1280, 7);
        drawTextWithWhiteBg(g, new String[]{"Kết thúc phiên (Join): Người dùng bấm Ngắt kết nối / Dừng chia sẻ / Mất mạng"}, sMid, 862, C_RED, new Font("Arial", Font.BOLD, 12));

        // Cleanup ở cả 3 làn
        drawOrthArrow(g, new int[]{sMid, sMid}, new int[]{877, 920});
        drawActBox(g, sMid, 920, 300, 52, "Gửi DISCONNECT tới 2 bên", "Đóng RelaySession & reset IDLE");

        drawOrthArrow(g, new int[]{cMid, cMid}, new int[]{877, 920});
        drawActBox(g, cMid, 920, 270, 52, "Đóng RemoteSessionStage", "Trở về trạng thái IDLE");

        drawOrthArrow(g, new int[]{hMid, hMid}, new int[]{877, 920});
        drawActBox(g, hMid, 920, 270, 52, "Dừng ScreenCaptureTask", "Ẩn HostOverlay & về IDLE");

        // Đường hợp nhất sạch sẽ về Bullseye Final Node (cMid, 1085)
        drawOrthArrow(g, new int[]{cMid, cMid}, new int[]{972, 1071});
        drawOrthArrow(g, new int[]{sMid, sMid, cMid}, new int[]{972, 1045, 1045});
        drawOrthArrow(g, new int[]{hMid, hMid, cMid + 14}, new int[]{972, 1085, 1085});

        // Bullseye Final Node tại (cMid, 1085)
        g.setColor(Color.WHITE);
        g.fillOval(cMid - 14, 1071, 28, 28);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(cMid - 14, 1071, 28, 28);
        g.fillOval(cMid - 8, 1077, 16, 16);

        g.dispose();
        save(img, "hinh2_6_activity_diagram.png");
        save(img, "hinh2_6_class_diagram.png");
    }

    private static void drawActBox(Graphics2D g, int cx, int topY, int w, int h, String l1, String l2) {
        fillAndDrawRect(g, cx - w / 2, topY, w, h, 20, C_UML_CREAM, C_LINE, 1.4f);
        g.setColor(C_TEXT);
        if (l2 == null || l2.isEmpty()) {
            g.setFont(new Font("Arial", Font.BOLD, 12));
            drawCenteredString(g, l1, cx, topY + h / 2 + 4);
        } else {
            g.setFont(new Font("Arial", Font.BOLD, 12));
            drawCenteredString(g, l1, cx, topY + h / 2 - 3);
            g.setFont(new Font("Arial", Font.PLAIN, 11));
            g.setColor(C_TEXT_MUTED);
            drawCenteredString(g, l2, cx, topY + h / 2 + 14);
        }
    }

    private static void drawDiamond(Graphics2D g, int cx, int cy, int rx, int ry, String label) {
        Polygon p = new Polygon(
            new int[]{cx, cx + rx, cx, cx - rx},
            new int[]{cy - ry, cy, cy + ry, cy}, 4);
        g.setColor(Color.WHITE);
        g.fill(p);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(p);
        if (label != null && !label.isEmpty()) {
            g.setFont(new Font("Arial", Font.BOLD, 11));
            drawCenteredString(g, label, cx, cy + 4);
        }
    }

    private static void drawOrthArrow(Graphics2D g, int[] xs, int[] ys) {
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.3f));
        for (int i = 0; i < xs.length - 1; i++) {
            g.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }
        int n = xs.length;
        drawArrowHead(g, xs[n - 2], ys[n - 2], xs[n - 1], ys[n - 1], false, 9);
    }

    private static void drawOrthArrowWithLabel(Graphics2D g, int[] xs, int[] ys, String label, int lx, int ly) {
        drawOrthArrow(g, xs, ys);
        drawTextWithWhiteBg(g, new String[]{label}, lx, ly, C_TEXT, new Font("Arial", Font.BOLD, 11));
    }

    // =========================================================================
    // 7. HÌNH 2.8 (2.3.5): BIỂU ĐỒ MÁY TRẠNG THÁI (STATE MACHINE - STARUML)
    // =========================================================================
    private static void createStateMachineDiagram() throws IOException {
        int W = 1600, H = 850;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = initG(img);

        drawUmlFrame(g, W, H, "stm  Vòng đời trạng thái của Client và Phiên kết nối");

        // 1. Initial Node (trái giữa)
        int initX = 62, initY = 400;
        g.setColor(C_LINE);
        g.fillOval(initX - 11, initY - 11, 22, 22);

        // Khoảng cách giữa các State rộng rãi (đủ chỗ cho nhãn chuyển trạng thái)
        int s1X = 122, s1Y = 355, s1W = 240, s1H = 95;   // DISCONNECTED (r=362)
        int s2X = 602, s2Y = 345, s2W = 270, s2H = 115;  // IDLE (r=872) - Gap 240px!
        int s3X = 1015, s3Y = 95, s3W = 300, s3H = 105;  // WAITING_CONSENT
        int s4X = 1215, s4Y = 345, s4W = 325, s4H = 115; // BEING_CONTROLLED - Gap 343px!
        int s5X = 1015, s5Y = 620, s5W = 320, s5H = 110; // CONTROLLING

        // Final State (dưới DISCONNECTED)
        int finX = 242, finY = 640;

        // Transitions
        drawOrthArrow(g, new int[]{initX + 11, s1X}, new int[]{initY, initY});

        // DISCONNECTED -> IDLE
        drawOrthArrow(g, new int[]{s1X + s1W, s2X}, new int[]{378, 378});
        drawTextWithWhiteBg(g, new String[]{"connect() + REGISTER_REQ", "[Kết nối Server OK]"}, 482, 336, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // IDLE -> DISCONNECTED
        drawOrthArrow(g, new int[]{s2X, s1X + s1W}, new int[]{428, 428});
        drawTextWithWhiteBg(g, new String[]{"Mất mạng / Dừng Server"}, 482, 434, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // IDLE -> WAITING_CONSENT
        drawOrthArrow(g, new int[]{s2X + 100, s2X + 100, s3X}, new int[]{s2Y, 148, 148});
        drawTextWithWhiteBg(g, new String[]{"Nhận CONNECT_REQ [requireHostConsent == true]"}, 795, 118, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // IDLE -> BEING_CONTROLLED
        drawOrthArrow(g, new int[]{s2X + s2W, s4X}, new int[]{375, 375});
        drawTextWithWhiteBg(g, new String[]{"Nhận CONNECT_REQ [!requireHostConsent]"}, 1043, 345, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // WAITING_CONSENT -> BEING_CONTROLLED
        drawOrthArrow(g, new int[]{s3X + s3W, 1410, 1410}, new int[]{148, 148, s4Y});
        drawTextWithWhiteBg(g, new String[]{"Chủ máy bấm [Đồng ý]", "/ SESSION_PERMISSION(granted)"}, 1390, 228, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // WAITING_CONSENT -> IDLE
        drawOrthArrow(g, new int[]{s3X + 90, s3X + 90, s2X + 205, s2X + 205},
            new int[]{s3Y + s3H, 265, 265, s2Y});
        drawTextWithWhiteBg(g, new String[]{"[Từ chối || Hết 15s] / DISCONNECT"}, 955, 240, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // BEING_CONTROLLED -> IDLE
        drawOrthArrow(g, new int[]{s4X, s2X + s2W}, new int[]{430, 430});
        drawTextWithWhiteBg(g, new String[]{"Bấm [Dừng chia sẻ] || Nhận DISCONNECT"}, 1043, 438, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // IDLE -> CONTROLLING
        drawOrthArrow(g, new int[]{s2X + 170, s2X + 170, s5X}, new int[]{s2Y + s2H, 650, 650});
        drawTextWithWhiteBg(g, new String[]{"Gửi CONNECT_REQ -> Nhận CONNECT_RES [success == true]"}, 810, 622, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // CONTROLLING -> IDLE
        drawOrthArrow(g, new int[]{s5X, s2X + 90, s2X + 90}, new int[]{700, 700, s2Y + s2H});
        drawTextWithWhiteBg(g, new String[]{"Bấm [Ngắt kết nối] || Nhận DISCONNECT"}, 810, 708, C_TEXT, new Font("Arial", Font.BOLD, 11));

        // DISCONNECTED -> Final Node
        drawOrthArrowWithLabel(g, new int[]{s1X + 120, finX}, new int[]{s1Y + s1H, finY - 14},
            "Đóng ứng dụng / Thoát", finX, 530);

        // Bullseye Final Node
        g.setColor(Color.WHITE);
        g.fillOval(finX - 14, finY - 14, 28, 28);
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(finX - 14, finY - 14, 28, 28);
        g.fillOval(finX - 8, finY - 8, 16, 16);

        // Vẽ các State Boxes chuẩn StarUML
        drawUmlStateBox(g, s1X, s1Y, s1W, s1H, "DISCONNECTED",
            new String[]{"entry / Đóng Socket & Reset UI", "do / Chờ khởi tạo kết nối"});

        drawUmlStateBox(g, s2X, s2Y, s2W, s2H, "IDLE (ONLINE)",
            new String[]{"entry / Lưu Client ID (6 số) & Pass (4 số)", "do / Hiển thị MainStage, chờ ghép cặp"});

        drawUmlStateBox(g, s3X, s3Y, s3W, s3H, "WAITING_CONSENT (Host)",
            new String[]{"entry / Bật HostConsentDialog (15s)", "do / Đếm ngược & chờ chủ máy chọn"});

        drawUmlStateBox(g, s4X, s4Y, s4W, s4H, "BEING_CONTROLLED (Host)",
            new String[]{"entry / Bật HostOverlay & ScreenCaptureTask", "do / Gửi JPEG 0.6f, chạy Robot (!ViewOnly)"});

        drawUmlStateBox(g, s5X, s5Y, s5W, s5H, "CONTROLLING (Controller)",
            new String[]{"entry / Mở RemoteSessionStage", "do / Giải mã ảnh & gửi Input/Chat/File"});

        g.dispose();
        save(img, "hinh2_7_state_diagram.png");
    }

    private static void drawUmlStateBox(Graphics2D g, int x, int y, int w, int h, String name, String[] actions) {
        fillAndDrawRect(g, x, y, w, h, 18, C_UML_CREAM, C_LINE, 1.5f);
        g.setColor(C_TEXT);
        g.setFont(new Font("Arial", Font.BOLD, 13));
        drawCenteredString(g, name, x + w / 2, y + 23);

        // Đường kẻ ngang phân tách tiêu đề State & nội dung hành động
        g.setColor(C_LINE);
        g.setStroke(new BasicStroke(1.1f));
        g.drawLine(x, y + 34, x + w, y + 34);

        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(C_TEXT);
        int cy = y + 54;
        for (String a : actions) {
            g.drawString(a, x + 12, cy);
            cy += 20;
        }
    }
}
