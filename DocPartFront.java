import java.util.*;

public class DocPartFront {

    public static String build() {
        StringBuilder sb = new StringBuilder();

        // ==================== TRANG BÌA 1 ====================
        sb.append("<w:p><w:pPr><w:spacing w:after=\"160\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"28\"/></w:rPr>");
        sb.append("<w:t>BỘ THÔNG TIN VÀ TRUYỀN THÔNG</w:t><w:br/><w:t>TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN &amp; TRUYỀN THÔNG VIỆT - HÀN</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>KHOA KHOA HỌC MÁY TÍNH</w:t></w:r></w:p>");

        // Logo VKU
        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"120\" w:after=\"200\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:drawing><wp:inline xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\" xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">");
        sb.append("<wp:extent cx=\"1440000\" cy=\"940000\"/><wp:docPr id=\"1\" name=\"Logo VKU\"/><wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>");
        sb.append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:pic><pic:nvPicPr><pic:cNvPr id=\"0\" name=\"vku_logo.png\"/><pic:cNvPicPr/></pic:nvPicPr>");
        sb.append("<pic:blipFill><a:blip r:embed=\"rId9\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>");
        sb.append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"1440000\" cy=\"940000\"/></a:xfrm><a:prstGeom prst=\"rect\"/></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");

        sb.append(XmlHelper.emptyP());
        sb.append("<w:p><w:pPr><w:spacing w:before=\"200\" w:after=\"240\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"34\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>BÁO CÁO ĐỒ ÁN MÔN LẬP TRÌNH MẠNG</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:before=\"120\" w:after=\"700\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"34\"/><w:color w:val=\"C00000\"/></w:rPr>");
        sb.append("<w:t>XÂY DỰNG HỆ THỐNG ĐIỀU KHIỂN MÁY TÍNH TỪ XA QUA MẠNG INTERNET THEO MÔ HÌNH CENTRAL RELAY SERVER SỬ DỤNG GIAO THỨC TCP</w:t></w:r></w:p>");

        // Bảng thông tin sinh viên
        sb.append("<w:tbl><w:tblPr><w:tblW w:type=\"auto\" w:w=\"0\"/><w:jc w:val=\"center\"/></w:tblPr>");
        sb.append("<w:tblGrid><w:gridCol w:w=\"3800\"/><w:gridCol w:w=\"6172\"/></w:tblGrid>");
        
        sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"3800\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr><w:t>Sinh viên thực hiện:</w:t></w:r></w:p></w:tc>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"6172\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr><w:t>Trương Vĩnh Trường Linh - 24IT141</w:t><w:br/><w:t>Phạm Kỳ Tân - 24ITB172</w:t></w:r></w:p></w:tc></w:tr>");

        sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"3800\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr><w:t>Lớp:</w:t></w:r></w:p></w:tc>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"6172\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr><w:t>Lập Trình Mạng (4)</w:t></w:r></w:p></w:tc></w:tr>");

        sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"3800\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr><w:t>Giảng viên hướng dẫn:</w:t></w:r></w:p></w:tc>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"6172\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr><w:t>ThS. Nguyễn Thanh Cẩm</w:t></w:r></w:p></w:tc></w:tr>");

        sb.append("</w:tbl>");

        sb.append(XmlHelper.emptyP());
        sb.append(XmlHelper.emptyP());
        sb.append(XmlHelper.emptyP());
        sb.append(XmlHelper.emptyP());

        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"300\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Đà Nẵng, tháng 11 năm 2026</w:t></w:r></w:p>");

        // Ngắt Section Bìa 1 (Viền trang màu xanh 4F81BD)
        sb.append("<w:p><w:pPr><w:sectPr><w:pgSz w:w=\"12240\" w:h=\"15840\"/><w:pgMar w:top=\"850\" w:right=\"1134\" w:bottom=\"850\" w:left=\"1134\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/><w:cols w:space=\"720\"/><w:docGrid w:linePitch=\"360\"/><w:pgBorders w:offsetFrom=\"page\"><w:top w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/><w:left w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/><w:bottom w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/><w:right w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/></w:pgBorders></w:sectPr></w:pPr></w:p>");

        // ==================== TRANG BÌA PHỤ 2 ====================
        sb.append("<w:p><w:pPr><w:spacing w:after=\"160\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"28\"/></w:rPr>");
        sb.append("<w:t>BỘ THÔNG TIN VÀ TRUYỀN THÔNG</w:t><w:br/><w:t>TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN &amp; TRUYỀN THÔNG VIỆT - HÀN</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>KHOA KHOA HỌC MÁY TÍNH</w:t></w:r></w:p>");

        // Logo VKU
        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"120\" w:after=\"200\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:drawing><wp:inline xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\" xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">");
        sb.append("<wp:extent cx=\"1440000\" cy=\"940000\"/><wp:docPr id=\"2\" name=\"Logo VKU 2\"/><wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>");
        sb.append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:pic><pic:nvPicPr><pic:cNvPr id=\"0\" name=\"vku_logo.png\"/><pic:cNvPicPr/></pic:nvPicPr>");
        sb.append("<pic:blipFill><a:blip r:embed=\"rId9\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>");
        sb.append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"1440000\" cy=\"940000\"/></a:xfrm><a:prstGeom prst=\"rect\"/></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");

        sb.append(XmlHelper.emptyP());
        sb.append("<w:p><w:pPr><w:spacing w:before=\"200\" w:after=\"240\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"34\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>BÁO CÁO ĐỒ ÁN MÔN LẬP TRÌNH MẠNG</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:before=\"120\" w:after=\"700\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/><w:b/><w:sz w:val=\"34\"/><w:color w:val=\"C00000\"/></w:rPr>");
        sb.append("<w:t>Xây dựng hệ thống điều khiển máy tính từ xa qua mạng Internet theo mô hình Central Relay Server sử dụng giao thức TCP</w:t></w:r></w:p>");

        // Bảng thông tin phụ bìa
        sb.append("<w:tbl><w:tblPr><w:tblW w:type=\"auto\" w:w=\"0\"/><w:jc w:val=\"center\"/></w:tblPr>");
        sb.append("<w:tblGrid><w:gridCol w:w=\"3800\"/><w:gridCol w:w=\"6172\"/></w:tblGrid>");
        
        sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"3800\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr><w:t>Sinh viên thực hiện:</w:t></w:r></w:p></w:tc>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"6172\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr><w:t>Trương Vĩnh Trường Linh - 24IT141</w:t><w:br/><w:t>Phạm Kỳ Tân - 24ITB172</w:t></w:r></w:p></w:tc></w:tr>");

        sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"3800\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr><w:t>Lớp:</w:t></w:r></w:p></w:tc>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"6172\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr><w:t>Lập Trình Mạng (4)</w:t></w:r></w:p></w:tc></w:tr>");

        sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"3800\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr><w:t>Giảng viên hướng dẫn:</w:t></w:r></w:p></w:tc>");
        sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"6172\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr><w:t>ThS. Nguyễn Thanh Cẩm</w:t></w:r></w:p></w:tc></w:tr>");

        sb.append("</w:tbl>");

        sb.append(XmlHelper.emptyP());
        sb.append(XmlHelper.emptyP());
        sb.append(XmlHelper.emptyP());
        sb.append(XmlHelper.emptyP());

        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"300\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Đà Nẵng, tháng 11 năm 2026</w:t></w:r></w:p>");

        // Ngắt Section Bìa Phụ 2
        sb.append("<w:p><w:pPr><w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"850\" w:right=\"1134\" w:bottom=\"850\" w:left=\"1134\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/><w:cols w:space=\"720\"/><w:docGrid w:linePitch=\"360\"/><w:pgBorders w:offsetFrom=\"page\"><w:top w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/><w:left w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/><w:bottom w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/><w:right w:val=\"single\" w:sz=\"18\" w:space=\"18\" w:color=\"4F81BD\"/></w:pgBorders></w:sectPr></w:pPr></w:p>");

        // ==================== TRANG NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN ====================
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/><w:spacing w:before=\"200\" w:after=\"240\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN</w:t></w:r></w:p>");

        String dotLine = "........................................................................................................................................................";
        for (int i = 0; i < 14; i++) {
            sb.append("<w:p><w:pPr><w:spacing w:line=\"360\" w:lineRule=\"auto\" w:after=\"40\"/></w:pPr>");
            sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:sz w:val=\"26\"/></w:rPr>");
            sb.append("<w:t>").append(dotLine).append("</w:t></w:r></w:p>");
        }

        sb.append("<w:p><w:pPr><w:spacing w:line=\"360\" w:lineRule=\"auto\" w:before=\"120\" w:after=\"60\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Điểm đánh giá quá trình: ........................................ (Bằng chữ: ....................................................)</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:line=\"360\" w:lineRule=\"auto\" w:before=\"60\" w:after=\"60\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Điểm đánh giá báo cáo: ........................................... (Bằng chữ: ....................................................)</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:line=\"360\" w:lineRule=\"auto\" w:before=\"60\" w:after=\"160\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Điểm tổng kết học phần: ........................................ (Bằng chữ: ....................................................)</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:before=\"200\" w:after=\"60\"/><w:jc w:val=\"right\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:i/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Đà Nẵng, ngày ..... tháng ..... năm 2026</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:before=\"60\" w:after=\"500\"/><w:jc w:val=\"right\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>GIẢNG VIÊN HƯỚNG DẪN      </w:t><w:br/><w:br/><w:br/>");
        sb.append("<w:rPr><w:i/><w:sz w:val=\"24\"/></w:rPr><w:t>(Ký và ghi rõ họ tên)           </w:t></w:r></w:p>");

        sb.append(XmlHelper.pageBreak());

        // ==================== LỜI CẢM ƠN ====================
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/><w:spacing w:before=\"200\" w:after=\"200\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>LỜI CẢM ƠN</w:t></w:r></w:p>");

        sb.append(XmlHelper.p("Lời đầu tiên, em xin được bày tỏ lòng biết ơn sâu sắc và chân thành nhất tới Giảng viên hướng dẫn cùng toàn thể quý Thầy, Cô thuộc Khoa Khoa học Máy tính - Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn (VKU) đã tận tâm truyền đạt những kiến thức chuyên môn vô cùng quý báu trong suốt quá trình em theo học học phần Lập trình mạng."));
        sb.append(XmlHelper.p("Bộ môn Lập trình mạng đã trang bị cho em hệ thống kiến thức nền tảng vững chắc về kiến trúc truyền thông máy tính, mô hình 7 tầng OSI, mô hình 4 tầng TCP/IP, cơ chế hoạt động của giao thức TCP/UDP, kỹ thuật lập trình Socket, lập trình đa luồng (multithreading) và các nguyên lý thiết kế ứng dụng phân tán. Đây chính là kim chỉ nam và nguồn cảm hứng lớn lao để em xây dựng và hoàn thiện đề tài đồ án: \"Xây dựng hệ thống Remote Desktop qua Central Relay Server bằng Java\"."));
        sb.append(XmlHelper.p("Trong suốt quá trình triển khai dự án, em đã có cơ hội được áp dụng thực tiễn những công nghệ tiên tiến nhất hiện nay: tận dụng sức mạnh xử lý đồng thời quy mô lớn của Virtual Threads trên nền tảng Java 21 LTS (Project Loom), thiết kế giao diện đồ họa hiện đại với JavaFX 21, can thiệp điều khiển phần cứng hiển thị và chuột/bàn phím qua Java AWT Robot, cũng như phát triển cơ chế truyền chuyển tiếp dữ liệu nhị phân không giải mã (Zero-Parsing Relay) trên máy chủ trung gian để kết nối xuyên qua các rào cản mạng riêng NAT/Firewall."));
        sb.append(XmlHelper.p("Mặc dù bản thân đã dành nhiều tâm huyết và nỗ lực để nghiên cứu, cài đặt và kiểm thử sản phẩm một cách kỹ lưỡng, song do giới hạn về thời gian và kinh nghiệm thực tế, báo cáo đồ án và hệ thống chắc chắn khó tránh khỏi những thiếu sót nhất định. Em rất mong nhận được những lời nhận xét, góp ý và chỉ dẫn quý báu từ quý Thầy, Cô để hệ thống ngày càng được hoàn thiện và có thể ứng dụng rộng rãi hơn trong thực tế."));
        sb.append(XmlHelper.p("Em xin kính chúc quý Thầy, Cô luôn dồi dào sức khỏe, hạnh phúc và gặt hái được nhiều thành công rực rỡ hơn nữa trong sự nghiệp giảng dạy và nghiên cứu khoa học cao quý!"));

        sb.append("<w:p><w:pPr><w:spacing w:before=\"200\" w:after=\"60\"/><w:jc w:val=\"right\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:i/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Đà Nẵng, tháng 11 năm 2026</w:t></w:r></w:p>");

        sb.append("<w:p><w:pPr><w:spacing w:before=\"60\" w:after=\"300\"/><w:jc w:val=\"right\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"26\"/></w:rPr>");
        sb.append("<w:t>Sinh viên thực hiện       </w:t><w:br/><w:br/><w:br/>");
        sb.append("<w:rPr><w:i/><w:sz w:val=\"24\"/></w:rPr><w:t>(Ký và ghi rõ họ tên)           </w:t></w:r></w:p>");

        sb.append(XmlHelper.pageBreak());

        // ==================== MỤC LỤC ====================
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/><w:spacing w:before=\"200\" w:after=\"200\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>MỤC LỤC</w:t></w:r></w:p>");

        sb.append(XmlHelper.tocEntry("LỜI CẢM ƠN", "iv", 1));
        sb.append(XmlHelper.tocEntry("DANH MỤC CÁC TỪ VIẾT TẮT", "vii", 1));
        sb.append(XmlHelper.tocEntry("DANH MỤC HÌNH VẼ", "viii", 1));
        sb.append(XmlHelper.tocEntry("DANH MỤC BẢNG BIỂU", "ix", 1));

        sb.append(XmlHelper.tocEntry("MỞ ĐẦU", "1", 1));
        sb.append(XmlHelper.tocEntry("1. Bối cảnh ra đời và lý do chọn đề tài", "1", 2));
        sb.append(XmlHelper.tocEntry("2. Mục tiêu và nhiệm vụ nghiên cứu", "2", 2));
        sb.append(XmlHelper.tocEntry("3. Đối tượng, phạm vi và phương pháp tiếp cận", "2", 2));
        sb.append(XmlHelper.tocEntry("4. Đóng góp và ý nghĩa thực tiễn của đề tài", "3", 2));
        sb.append(XmlHelper.tocEntry("5. Bố cục của báo cáo đồ án", "3", 2));

        sb.append(XmlHelper.tocEntry("CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VỀ MỘT SỐ CÔNG NGHỆ", "4", 1));
        sb.append(XmlHelper.tocEntry("1.1. Tổng quan về lập trình mạng", "4", 2));
        sb.append(XmlHelper.tocEntry("1.1.1. Mạng máy tính và các loại mạng cơ bản", "4", 3));
        sb.append(XmlHelper.tocEntry("1.1.2. Địa chỉ IP, Port và khái niệm Socket", "4", 3));
        sb.append(XmlHelper.tocEntry("1.1.3. Quá trình đóng gói và mở gói dữ liệu mạng", "5", 3));
        sb.append(XmlHelper.tocEntry("1.2. Các mô hình lập trình mạng", "5", 2));
        sb.append(XmlHelper.tocEntry("1.2.1. Mô hình tham chiếu 7 tầng OSI", "5", 3));
        sb.append(XmlHelper.tocEntry("1.2.2. Mô hình 4 tầng TCP/IP", "6", 3));
        sb.append(XmlHelper.tocEntry("1.2.3. Mô hình Client - Server truyền thống", "7", 3));
        sb.append(XmlHelper.tocEntry("1.2.4. Mô hình mạng ngang hàng Peer-to-Peer (P2P) và rào cản NAT", "7", 3));
        sb.append(XmlHelper.tocEntry("1.2.5. Hệ thống phân tán và cơ chế phân tầng mạng", "8", 3));
        sb.append(XmlHelper.tocEntry("1.3. Các giao thức mạng sử dụng làm cơ sở", "8", 2));
        sb.append(XmlHelper.tocEntry("1.3.1. Giao thức TCP và cơ chế bắt tay 3 bước", "8", 3));
        sb.append(XmlHelper.tocEntry("1.3.2. Giao thức UDP và phân tích lựa chọn cho bài toán Remote Desktop", "9", 3));
        sb.append(XmlHelper.tocEntry("1.3.3. Lập trình Socket trong Java và các tham số tối ưu", "10", 3));
        sb.append(XmlHelper.tocEntry("1.3.4. Vấn đề dính gói tin và kỹ thuật đóng khung Packet Framing", "10", 3));
        sb.append(XmlHelper.tocEntry("1.4. Sơ lược về các công nghệ ứng dụng trong dự án", "11", 2));
        sb.append(XmlHelper.tocEntry("1.4.1. Ngôn ngữ Java 21 và cơ chế Virtual Threads (Project Loom)", "11", 3));
        sb.append(XmlHelper.tocEntry("1.4.2. JavaFX 21 Framework xây dựng giao diện người dùng", "11", 3));
        sb.append(XmlHelper.tocEntry("1.4.3. Thư viện Java AWT Robot & Toolkit can thiệp phần cứng", "12", 3));
        sb.append(XmlHelper.tocEntry("1.4.4. ImageIO và giải thuật nén luồng ảnh JPEG 0.6f", "12", 3));
        sb.append(XmlHelper.tocEntry("1.4.5. Quản lý cấu trúc dự án với Maven Multi-Module", "12", 3));

        sb.append(XmlHelper.tocEntry("CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG", "14", 1));
        sb.append(XmlHelper.tocEntry("2.1. Giới thiệu sơ lược bài toán cần thực hiện", "14", 2));
        sb.append(XmlHelper.tocEntry("2.1.1. Yêu cầu chức năng của hệ thống", "14", 3));
        sb.append(XmlHelper.tocEntry("2.1.2. Yêu cầu phi chức năng", "15", 3));
        sb.append(XmlHelper.tocEntry("2.2. Mô hình tổng quát của hệ thống qua Central Relay Server", "16", 2));
        sb.append(XmlHelper.tocEntry("2.3. Phân tích thiết kế hướng đối tượng lồng ghép mô hình 7 tầng", "17", 2));
        sb.append(XmlHelper.tocEntry("2.3.1. Phân tích tương tác liên lạc 7 tầng giữa các máy ở xa nhau", "17", 3));
        sb.append(XmlHelper.tocEntry("2.3.2. Thiết kế Ca sử dụng (Use Case Diagram)", "18", 3));
        sb.append(XmlHelper.tocEntry("2.3.3. Thiết kế biểu đồ tuần tự (Sequence Diagrams)", "20", 3));
        sb.append(XmlHelper.tocEntry("2.3.4. Thiết kế biểu đồ hoạt động (Activity Diagram)", "22", 3));
        sb.append(XmlHelper.tocEntry("2.3.5. Thiết kế máy trạng thái phiên làm việc (State Machine)", "24", 3));
        sb.append(XmlHelper.tocEntry("2.4. Thiết kế xử lý đồng thời và cơ chế Zero-Parsing Relay", "25", 2));
        sb.append(XmlHelper.tocEntry("2.5. Thiết kế cơ chế bảo mật, phân quyền và xử lý lỗi mạng", "26", 2));
        sb.append(XmlHelper.tocEntry("2.6. Tóm tắt chương 2", "27", 2));

        sb.append(XmlHelper.tocEntry("CHƯƠNG 3. CÀI ĐẶT KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC", "28", 1));
        sb.append(XmlHelper.tocEntry("3.1. Môi trường cài đặt và tổ chức mã nguồn", "28", 2));
        sb.append(XmlHelper.tocEntry("3.2. Hướng dẫn sử dụng phần mềm", "29", 2));
        sb.append(XmlHelper.tocEntry("3.2.1. Vận hành Relay Server (Dashboard & Console)", "29", 3));
        sb.append(XmlHelper.tocEntry("3.2.2. Khởi chạy và thiết lập thông số trên Client Agent", "30", 3));
        sb.append(XmlHelper.tocEntry("3.2.3. Trải nghiệm phía máy Host: Hộp thoại Consent và Thanh Overlay", "31", 3));
        sb.append(XmlHelper.tocEntry("3.2.4. Thao tác điều khiển trên Remote Session Stage và bộ công cụ", "32", 3));
        sb.append(XmlHelper.tocEntry("3.3. Kịch bản kiểm thử và kết quả thực nghiệm chức năng", "33", 2));
        sb.append(XmlHelper.tocEntry("3.4. Đánh giá hiệu năng thực tế (FPS, độ trễ, băng thông, chịu tải)", "34", 2));

        sb.append(XmlHelper.tocEntry("KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN", "36", 1));
        sb.append(XmlHelper.tocEntry("1. Những kết quả đã học và làm được sau khi hoàn thành dự án", "36", 2));
        sb.append(XmlHelper.tocEntry("2. Những điểm hạn chế và khó khăn chưa giải quyết triệt để", "36", 2));
        sb.append(XmlHelper.tocEntry("3. Hướng phát triển và mở rộng trong tương lai", "37", 2));

        sb.append(XmlHelper.tocEntry("TÀI LIỆU THAM KHẢO", "39", 1));

        sb.append(XmlHelper.pageBreak());

        // ==================== DANH MỤC CÁC TỪ VIẾT TẮT ====================
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/><w:spacing w:before=\"200\" w:after=\"200\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>DANH MỤC CÁC TỪ VIẾT TẮT</w:t></w:r></w:p>");

        String[] abbrHeaders = {"Từ viết tắt", "Tên tiếng Anh đầy đủ", "Ý nghĩa / Giải thích tiếng Việt"};
        int[] abbrWidths = {2000, 3600, 4372};
        List<String[]> abbrRows = new ArrayList<>();
        abbrRows.add(new String[]{"RDP", "Remote Desktop Protocol", "Giao thức điều khiển máy tính từ xa"});
        abbrRows.add(new String[]{"TCP", "Transmission Control Protocol", "Giao thức truyền vận tin cậy hướng kết nối"});
        abbrRows.add(new String[]{"UDP", "User Datagram Protocol", "Giao thức truyền vận không hướng kết nối"});
        abbrRows.add(new String[]{"IP", "Internet Protocol", "Giao thức định tuyến địa chỉ mạng Internet"});
        abbrRows.add(new String[]{"NAT", "Network Address Translation", "Cơ chế dịch chuyển địa chỉ mạng riêng sang mạng công cộng"});
        abbrRows.add(new String[]{"LAN", "Local Area Network", "Mạng máy tính cục bộ trong văn phòng, phòng lab"});
        abbrRows.add(new String[]{"WAN", "Wide Area Network", "Mạng diện rộng kết nối các vùng địa lý khác nhau"});
        abbrRows.add(new String[]{"P2P", "Peer-to-Peer", "Mô hình mạng máy tính ngang hàng"});
        abbrRows.add(new String[]{"OSI", "Open Systems Interconnection", "Mô hình tham chiếu kết nối hệ thống mở 7 tầng"});
        abbrRows.add(new String[]{"OOAD", "Object-Oriented Analysis & Design", "Phương pháp phân tích và thiết kế hướng đối tượng"});
        abbrRows.add(new String[]{"JVM", "Java Virtual Machine", "Máy ảo Java thực thi mã bytecode"});
        abbrRows.add(new String[]{"AWT", "Abstract Window Toolkit", "Bộ công cụ đồ họa và can thiệp phần cứng của Java"});
        abbrRows.add(new String[]{"GUI", "Graphical User Interface", "Giao diện đồ họa tương tác người dùng"});
        abbrRows.add(new String[]{"FPS", "Frames Per Second", "Tốc độ khung hình hiển thị trên giây"});
        abbrRows.add(new String[]{"JPEG", "Joint Photographic Experts Group", "Chuẩn nén hình ảnh đồ họa dạng mất mát dữ liệu"});
        abbrRows.add(new String[]{"STUN/TURN", "Session Traversal Utilities / Traversal Using Relays around NAT", "Các giao thức hỗ trợ vượt tường lửa NAT trong mạng P2P"});

        sb.append(XmlHelper.table(abbrHeaders, abbrWidths, abbrRows));
        sb.append(XmlHelper.pageBreak());

        // ==================== DANH MỤC HÌNH VẼ ====================
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/><w:spacing w:before=\"200\" w:after=\"200\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>DANH MỤC HÌNH VẼ</w:t></w:r></w:p>");

        sb.append(XmlHelper.tocEntry("Hình 2.1. Sơ đồ kiến trúc tổng quát hệ thống Remote Desktop qua Central Relay Server", "16", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.2. Bảng đối chiếu mô hình 7 tầng OSI và mô hình 4 tầng TCP/IP ánh xạ vào hệ thống Remote Desktop", "17", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.3. Biểu đồ Ca sử dụng tổng quát của hệ thống (Use Case Diagram)", "19", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.4. Biểu đồ Tuần tự quá trình đăng ký, ghép cặp và xác nhận quyền điều khiển Host Consent", "20", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.5. Biểu đồ Tuần tự luồng truyền màn hình và điều khiển chuột/phím qua Zero-Parsing Relay", "21", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.6. Biểu đồ Tuần tự các chức năng mở rộng: Truyền File, Chat, Clipboard và Truy vấn Hệ thống", "22", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.7. Biểu đồ Hoạt động tổng thể của hệ thống (Activity Diagram)", "23", 1));
        sb.append(XmlHelper.tocEntry("Hình 2.8. Biểu đồ Máy trạng thái phiên kết nối và tiến trình điều khiển từ xa", "24", 1));
        sb.append(XmlHelper.tocEntry("Hình 3.1. Giao diện Trung tâm Điều phối và Quản trị Relay Server (Server Dashboard)", "29", 1));
        sb.append(XmlHelper.tocEntry("Hình 3.2. Giao diện Bảng điều khiển chính Client Agent (MainStage)", "30", 1));
        sb.append(XmlHelper.tocEntry("Hình 3.3. Giao diện Cửa sổ xác nhận kết nối đếm ngược (Host Consent) và Thanh trạng thái nổi (Host Overlay)", "31", 1));
        sb.append(XmlHelper.tocEntry("Hình 3.4. Giao diện Cửa sổ xem và điều khiển máy tính từ xa (Remote Session Stage) kèm bảng Chat và Công cụ", "32", 1));

        sb.append(XmlHelper.pageBreak());

        // ==================== DANH MỤC BẢNG BIỂU ====================
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/><w:spacing w:before=\"200\" w:after=\"200\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\"/><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/></w:rPr>");
        sb.append("<w:t>DANH MỤC BẢNG BIỂU</w:t></w:r></w:p>");

        sb.append(XmlHelper.tocEntry("Bảng 1.1. Bảng đối chiếu các tầng mạng và chức năng trong hệ thống Remote Desktop", "6", 1));
        sb.append(XmlHelper.tocEntry("Bảng 1.2. So sánh đặc tính giao thức TCP và UDP trong bài toán điều khiển từ xa", "9", 1));
        sb.append(XmlHelper.tocEntry("Bảng 2.1. Danh sách các ca sử dụng chính trong hệ thống", "19", 1));
        sb.append(XmlHelper.tocEntry("Bảng 2.2. Bảng chuyển trạng thái của Client và Session", "25", 1));
        sb.append(XmlHelper.tocEntry("Bảng 3.1. Bảng thông số môi trường phần cứng và phần mềm thử nghiệm", "28", 1));
        sb.append(XmlHelper.tocEntry("Bảng 3.2. Bảng kết quả kiểm thử các ca chức năng chính", "33", 1));
        sb.append(XmlHelper.tocEntry("Bảng 3.3. Bảng đo đạc thực nghiệm hiệu năng truyền hình ảnh và độ trễ", "35", 1));

        // Kết thúc Section La Mã (lowerRoman start=3)
        sb.append("<w:p><w:pPr><w:sectPr><w:footerReference w:type=\"default\" r:id=\"rId10\"/><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1701\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/><w:cols w:space=\"720\"/><w:docGrid w:linePitch=\"360\"/><w:pgNumType w:fmt=\"lowerRoman\" w:start=\"3\"/></w:sectPr></w:pPr></w:p>");

        return sb.toString();
    }
}

