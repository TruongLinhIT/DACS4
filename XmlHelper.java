import java.io.*;
import java.util.*;

public class XmlHelper {
    public static String esc(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&apos;");
    }

    public static String p(String text) {
        return p(text, "Normal", "both", false, false, 26, 0, 80, 360, 567);
    }

    public static String p(String text, String style, String align, boolean bold, boolean italic, 
                           int szHalfPts, int beforeDxa, int afterDxa, int lineSpacing, int firstLineIndentDxa) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr>");
        if (style != null && !style.isEmpty()) {
            sb.append("<w:pStyle w:val=\"").append(style).append("\"/>");
        }
        sb.append("<w:spacing w:line=\"").append(lineSpacing).append("\" w:lineRule=\"auto\"");
        if (beforeDxa > 0) sb.append(" w:before=\"").append(beforeDxa).append("\"");
        if (afterDxa > 0) sb.append(" w:after=\"").append(afterDxa).append("\"");
        sb.append("/>");
        if (firstLineIndentDxa > 0) {
            sb.append("<w:ind w:firstLine=\"").append(firstLineIndentDxa).append("\"/>");
        } else if (firstLineIndentDxa < 0) {
            sb.append("<w:ind w:left=\"").append(-firstLineIndentDxa).append("\" w:hanging=\"360\"/>");
        }
        if (align != null && !align.isEmpty()) {
            sb.append("<w:jc w:val=\"").append(align).append("\"/>");
        }
        sb.append("</w:pPr>");

        if (text != null && !text.isEmpty()) {
            sb.append("<w:r><w:rPr>");
            sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
            if (bold) sb.append("<w:b/>");
            if (italic) sb.append("<w:i/>");
            sb.append("<w:sz w:val=\"").append(szHalfPts).append("\"/>");
            sb.append("</w:rPr>");
            sb.append("<w:t>").append(esc(text)).append("</w:t></w:r>");
        }
        sb.append("</w:p>");
        return sb.toString();
    }

    public static String emptyP() {
        return "<w:p/>";
    }

    public static String heading1(String title) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:keepNext/>");
        sb.append("<w:spacing w:before=\"240\" w:after=\"160\"/><w:jc w:val=\"left\"/></w:pPr>");
        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        sb.append("<w:b/><w:sz w:val=\"30\"/><w:color w:val=\"002060\"/>");
        sb.append("</w:rPr>");
        sb.append("<w:t>").append(esc(title)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    public static String heading2(String title) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading2\"/><w:keepNext/>");
        sb.append("<w:spacing w:before=\"180\" w:after=\"80\"/><w:jc w:val=\"left\"/></w:pPr>");
        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        sb.append("<w:b/><w:sz w:val=\"28\"/><w:color w:val=\"1F497D\"/>");
        sb.append("</w:rPr>");
        sb.append("<w:t>").append(esc(title)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    public static String heading3(String title) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"Heading3\"/><w:keepNext/>");
        sb.append("<w:spacing w:before=\"140\" w:after=\"60\"/><w:jc w:val=\"left\"/></w:pPr>");
        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        sb.append("<w:b/><w:sz w:val=\"26\"/><w:color w:val=\"000000\"/>");
        sb.append("</w:rPr>");
        sb.append("<w:t>").append(esc(title)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    public static String bullet(String text) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:pStyle w:val=\"ListBullet\"/>");
        sb.append("<w:spacing w:line=\"360\" w:lineRule=\"auto\" w:after=\"40\"/>");
        sb.append("<w:ind w:left=\"720\" w:hanging=\"360\"/><w:jc w:val=\"both\"/></w:pPr>");
        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        sb.append("<w:sz w:val=\"26\"/>");
        sb.append("</w:rPr>");
        sb.append("<w:t>").append(esc(text)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    public static String image(String rId, int cx, int cy, int docPrId, String caption) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:keepNext/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        sb.append("<w:sz w:val=\"26\"/>");
        sb.append("</w:rPr>");
        sb.append("<w:drawing>");
        sb.append("<wp:inline xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" ");
        sb.append("xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\" ");
        sb.append("xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">");
        sb.append("<wp:extent cx=\"").append(cx).append("\" cy=\"").append(cy).append("\"/>");
        sb.append("<wp:docPr id=\"").append(docPrId).append("\" name=\"Picture ").append(docPrId).append("\"/>");
        sb.append("<wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>");
        sb.append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">");
        sb.append("<pic:pic><pic:nvPicPr><pic:cNvPr id=\"0\" name=\"img_").append(docPrId).append(".png\"/><pic:cNvPicPr/></pic:nvPicPr>");
        sb.append("<pic:blipFill><a:blip r:embed=\"").append(rId).append("\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"/>");
        sb.append("<a:stretch><a:fillRect/></a:stretch></pic:blipFill>");
        sb.append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"").append(cx).append("\" cy=\"").append(cy).append("\"/></a:xfrm>");
        sb.append("<a:prstGeom prst=\"rect\"/></pic:spPr></pic:pic>");
        sb.append("</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");

        if (caption != null && !caption.isEmpty()) {
            sb.append("<w:p><w:pPr><w:spacing w:before=\"60\" w:after=\"160\"/><w:jc w:val=\"center\"/></w:pPr>");
            sb.append("<w:r><w:rPr>");
            sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
            sb.append("<w:i/><w:b/><w:sz w:val=\"24\"/>");
            sb.append("</w:rPr>");
            sb.append("<w:t>").append(esc(caption)).append("</w:t></w:r></w:p>");
        }
        return sb.toString();
    }

    public static String tableCaption(String caption) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:spacing w:before=\"140\" w:after=\"60\"/><w:jc w:val=\"center\"/></w:pPr>");
        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        sb.append("<w:b/><w:sz w:val=\"24\"/>");
        sb.append("</w:rPr>");
        sb.append("<w:t>").append(esc(caption)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    public static String table(String[] headers, int[] colWidths, List<String[]> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:tbl>");
        sb.append("<w:tblPr>");
        sb.append("<w:tblStyle w:val=\"TableGrid\"/><w:tblW w:type=\"auto\" w:w=\"0\"/><w:jc w:val=\"center\"/>");
        sb.append("<w:tblBorders>");
        sb.append("<w:top w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"1F497D\"/>");
        sb.append("<w:left w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"BFBFBF\"/>");
        sb.append("<w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"1F497D\"/>");
        sb.append("<w:right w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"BFBFBF\"/>");
        sb.append("<w:insideH w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"D9D9D9\"/>");
        sb.append("<w:insideV w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"D9D9D9\"/>");
        sb.append("</w:tblBorders>");
        sb.append("</w:tblPr>");

        // Grid
        sb.append("<w:tblGrid>");
        for (int w : colWidths) {
            sb.append("<w:gridCol w:w=\"").append(w).append("\"/>");
        }
        sb.append("</w:tblGrid>");

        // Header Row
        if (headers != null && headers.length > 0) {
            sb.append("<w:tr><w:trPr><w:tblHeader w:val=\"true\"/><w:cantSplit/></w:trPr>");
            for (int i = 0; i < headers.length; i++) {
                int w = colWidths[i];
                sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"").append(w).append("\"/>");
                sb.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"DCE6F1\"/><w:vAlign w:val=\"center\"/></w:tcPr>");
                sb.append("<w:p><w:pPr><w:spacing w:line=\"240\" w:lineRule=\"auto\" w:before=\"80\" w:after=\"80\"/><w:jc w:val=\"center\"/></w:pPr>");
                sb.append("<w:r><w:rPr>");
                sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
                sb.append("<w:b/><w:sz w:val=\"22\"/><w:color w:val=\"002060\"/>");
                sb.append("</w:rPr><w:t>").append(esc(headers[i])).append("</w:t></w:r></w:p></w:tc>");
            }
            sb.append("</w:tr>");
        }

        // Data Rows
        boolean alternate = false;
        for (String[] row : rows) {
            sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
            String fill = alternate ? "F2F2F2" : "FFFFFF";
            alternate = !alternate;
            for (int i = 0; i < row.length; i++) {
                int w = colWidths[i];
                sb.append("<w:tc><w:tcPr><w:tcW w:type=\"dxa\" w:w=\"").append(w).append("\"/>");
                if (!fill.equals("FFFFFF")) {
                    sb.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"").append(fill).append("\"/>");
                }
                sb.append("<w:vAlign w:val=\"center\"/></w:tcPr>");
                sb.append("<w:p><w:pPr><w:spacing w:line=\"240\" w:lineRule=\"auto\" w:before=\"60\" w:after=\"60\"/>");
                // Left or center alignment based on first column
                if (i == 0 && row.length > 2) {
                    sb.append("<w:jc w:val=\"center\"/>");
                } else {
                    sb.append("<w:jc w:val=\"left\"/>");
                }
                sb.append("</w:pPr>");
                sb.append("<w:r><w:rPr>");
                sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
                sb.append("<w:sz w:val=\"22\"/>");
                sb.append("</w:rPr><w:t>").append(esc(row[i])).append("</w:t></w:r></w:p></w:tc>");
            }
            sb.append("</w:tr>");
        }

        sb.append("</w:tbl>");
        return sb.toString();
    }

    public static String tocEntry(String title, String pageNum, int level) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:tabs><w:tab w:pos=\"8617\" w:val=\"right\" w:leader=\"dot\"/></w:tabs>");
        sb.append("<w:spacing w:line=\"240\" w:lineRule=\"auto\" w:after=\"30\" w:before=\"0\"/>");
        if (level == 1) {
            sb.append("<w:ind w:left=\"0\"/>");
        } else if (level == 2) {
            sb.append("<w:ind w:left=\"397\"/>");
        } else if (level == 3) {
            sb.append("<w:ind w:left=\"794\"/>");
        }
        sb.append("</w:pPr>");

        sb.append("<w:r><w:rPr>");
        sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>");
        if (level == 1) sb.append("<w:b/>");
        sb.append("<w:sz w:val=\"24\"/>");
        sb.append("</w:rPr><w:t>").append(esc(title)).append("</w:t>");
        sb.append("<w:tab/>");
        sb.append("<w:t>").append(esc(pageNum)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    public static String pageBreak() {
        return "<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>";
    }
}

