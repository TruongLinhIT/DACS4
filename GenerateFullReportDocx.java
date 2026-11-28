import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.*;

public class GenerateFullReportDocx {

    public static void main(String[] args) {
        try {
            System.out.println("=== BAT DAU TAO TAI LIEU BAO CAO WORD DO AN LTM ===");

            StringBuilder docXml = new StringBuilder();
            docXml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
            docXml.append("<w:document xmlns:wpc=\"http://schemas.microsoft.com/office/word/2010/wordprocessingCanvas\" ");
            docXml.append("xmlns:mo=\"http://schemas.microsoft.com/office/mac/office/2008/main\" ");
            docXml.append("xmlns:mc=\"http://schemas.openxmlformats.org/markup-compatibility/2006\" ");
            docXml.append("xmlns:mv=\"urn:schemas-microsoft-com:mac:vml\" ");
            docXml.append("xmlns:o=\"urn:schemas-microsoft-com:office:office\" ");
            docXml.append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" ");
            docXml.append("xmlns:m=\"http://schemas.openxmlformats.org/officeDocument/2006/math\" ");
            docXml.append("xmlns:v=\"urn:schemas-microsoft-com:vml\" ");
            docXml.append("xmlns:wp14=\"http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing\" ");
            docXml.append("xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" ");
            docXml.append("xmlns:w10=\"urn:schemas-microsoft-com:office:word\" ");
            docXml.append("xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" ");
            docXml.append("xmlns:w14=\"http://schemas.microsoft.com/office/word/2010/wordml\" ");
            docXml.append("xmlns:wpg=\"http://schemas.microsoft.com/office/word/2010/wordprocessingGroup\" ");
            docXml.append("xmlns:wpi=\"http://schemas.microsoft.com/office/word/2010/wordprocessingInk\" ");
            docXml.append("xmlns:wne=\"http://schemas.microsoft.com/office/word/2006/wordml\" ");
            docXml.append("xmlns:wps=\"http://schemas.microsoft.com/office/word/2010/wordprocessingShape\" ");
            docXml.append("mc:Ignorable=\"w14 wp14\">\n<w:body>\n");

            // 1. Front part (Bia 1, Bia 2, Nhan xet, Cam on, Muc luc, Danh muc...)
            System.out.println("-> Dang tao phan dau tai lieu (Trang bia, Nhan xet, Muc luc)...");
            docXml.append(DocPartFront.build());

            // 2. Mo dau + Chuong 1
            System.out.println("-> Dang tao phan Mo dau va Chuong 1 (Co so ly thuyet)...");
            docXml.append(DocPartIntroAndChap1.build());

            // 3. Chuong 2
            System.out.println("-> Dang tao Chuong 2 (Phan tich va thiet ke he thong)...");
            docXml.append(DocPartChap2.build());

            // 4. Chuong 3 + Ket luan + Tai lieu tham khao + Phu luc
            System.out.println("-> Dang tao Chuong 3 (Cai dat kiem thu) va Ket luan, Phu luc...");
            docXml.append(DocPartChap3AndBack.build());

            // Section cuoi cung: danh so trang chu so A Rap (1, 2, 3...)
            docXml.append("<w:sectPr w:rsidR=\"00FC693F\" w:rsidRPr=\"0006063C\" w:rsidSect=\"00034616\">");
            docXml.append("<w:footerReference w:type=\"default\" r:id=\"rId11\"/>");
            docXml.append("<w:pgSz w:w=\"11906\" w:h=\"16838\"/>");
            docXml.append("<w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1701\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/>");
            docXml.append("<w:cols w:space=\"720\"/>");
            docXml.append("<w:docGrid w:linePitch=\"360\"/>");
            docXml.append("<w:pgNumType w:fmt=\"decimal\" w:start=\"1\"/>");
            docXml.append("</w:sectPr>\n");

            docXml.append("</w:body></w:document>");

            // Ghi file document.xml vao report_package
            Path docXmlPath = Paths.get("d:/DoAnLTM/report_package/word/document.xml");
            Files.writeString(docXmlPath, docXml.toString(), StandardCharsets.UTF_8);
            System.out.println("-> Da ghi thanh cong file document.xml (kich thuoc: " + Files.size(docXmlPath) + " bytes)");

            // Dong goi report_package thanh file docx
            File sourceDir = new File("d:/DoAnLTM/report_package");
            File zipFile = new File("d:/DoAnLTM/BaoCao_DoAn_LapTrinhMang_VKU_RemoteDesktop.docx");
            if (zipFile.exists() && !zipFile.delete()) {
                zipFile = new File("d:/DoAnLTM/BaoCao_DoAn_LapTrinhMang_VKU_RemoteDesktop_Updated.docx");
                if (zipFile.exists()) {
                    zipFile.delete();
                }
            }

            System.out.println("-> Dang nen toan bo goi report_package thanh " + zipFile.getName() + "...");
            try {
                zipDirectory(sourceDir, sourceDir, zipFile);
            } catch (FileNotFoundException lockedEx) {
                zipFile = new File("d:/DoAnLTM/BaoCao_DoAn_LapTrinhMang_VKU_RemoteDesktop_Updated.docx");
                if (zipFile.exists()) {
                    zipFile.delete();
                }
                System.out.println("-> File goc dang duoc mo boi ung dung khac, luu sang ban moi: " + zipFile.getName());
                zipDirectory(sourceDir, sourceDir, zipFile);
            }

            System.out.println("=== HOAN TAT! TEP TIN DA XUAT RA THANH CONG: ===");
            System.out.println("Duong dan: " + zipFile.getAbsolutePath());
            System.out.println("Dung luong: " + (zipFile.length() / 1024) + " KB");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void zipDirectory(File rootDir, File sourceDir, File zipFile) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
            zipFolderRecursive(rootDir, sourceDir, zos);
        }
    }

    private static void zipFolderRecursive(File rootDir, File folder, ZipOutputStream zos) throws IOException {
        for (File file : folder.listFiles()) {
            if (file.isDirectory()) {
                zipFolderRecursive(rootDir, file, zos);
            } else {
                String relativePath = rootDir.toURI().relativize(file.toURI()).getPath();
                // Ensure forward slash in zip entry names
                relativePath = relativePath.replace("\\", "/");
                ZipEntry zipEntry = new ZipEntry(relativePath);
                zos.putNextEntry(zipEntry);
                try (FileInputStream fis = new FileInputStream(file)) {
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }
}
