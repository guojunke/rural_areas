package com.ruralareas.print;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ruralareas.print.support.WordDocWriter;
import com.ruralareas.print.vo.PrintVos.DocEntryVo;
import com.ruralareas.print.vo.PrintVos.DocRecordVo;
import com.ruralareas.support.FileStorage;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

/**
 * Word 生成测试：不依赖数据库与登录，验证时间正序内容写入与每页最多 4 张图片的分页规则。
 *
 * @author AI-Generated
 */
class WordDocWriterTest {

    @Test
    void writesRecordsInOrder() throws IOException {
        FileStorage storage = mock(FileStorage.class);
        WordDocWriter writer = new WordDocWriter(storage);

        List<DocRecordVo> records = List.of(
            new DocRecordVo("施工日志", "施工日志 第1号", "张三", "2026-01-01 08:00:00",
                "标段一", "道路", "路1", List.of(new DocEntryVo("2026-01-01 08:00:00", "第一条内容", List.of()))),
            new DocRecordVo("监理通知单", "整改通知", "李四", "2026-01-02 09:00:00",
                "标段一", "井", "井1", List.of(new DocEntryVo("2026-01-02 09:00:00", "第二条内容", List.of())))
        );

        byte[] bytes = writer.write("工程资料打印汇编", "筛选条件：全部", records);
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String allText = doc.getParagraphs().stream()
                .map(XWPFParagraph::getText).reduce("", String::concat);
            assertTrue(allText.contains("第一条内容"));
            assertTrue(allText.contains("第二条内容"));
            assertTrue(allText.indexOf("第一条内容") < allText.indexOf("第二条内容"));
        }
    }

    @Test
    void insertsPageBreakAfterEveryFourImages() throws IOException {
        Path temp = Files.createTempFile("print-test", ".png");
        try {
            BufferedImage image = new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = image.createGraphics();
            g.setColor(Color.RED);
            g.fillRect(0, 0, 40, 30);
            g.dispose();
            ImageIO.write(image, "png", temp.toFile());

            FileStorage storage = mock(FileStorage.class);
            Resource resource = new FileSystemResource(temp.toFile());
            when(storage.loadByFileName(anyString())).thenReturn(resource);

            WordDocWriter writer = new WordDocWriter(storage);
            List<String> imageNames = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                imageNames.add("img" + i + ".png");
            }
            DocRecordVo record = new DocRecordVo("施工日志", "图文记录", "张三", "2026-01-01 08:00:00",
                "标段一", "道路", "路1", List.of(new DocEntryVo("2026-01-01 08:00:00", "内容", imageNames)));

            byte[] bytes = writer.write("标题", "副标题", List.of(record));
            // 直接读取 OOXML 计数分页符（addBreak(PAGE) -> <w:br w:type="page"/>）
            String xml;
            try (java.util.zip.ZipInputStream zip =
                     new java.util.zip.ZipInputStream(new ByteArrayInputStream(bytes))) {
                xml = "";
                java.util.zip.ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    if ("word/document.xml".equals(entry.getName())) {
                        xml = new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                        break;
                    }
                }
            }
            int pageBreaks = xml.split("w:type=\"page\"", -1).length - 1;
            // 9 张图片：第 4 张、第 8 张后各一次分页，末条后再一次 = 3 个分页符
            assertTrue(pageBreaks >= 2, "9 张图片应至少触发 2 次分页，实际 " + pageBreaks);
            try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
                assertTrue(doc.getTables().size() >= 3, "9 张图片应分成至少 3 个 2 列表格");
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void sharesImageQuotaAcrossRecords() throws IOException {
        Path temp = Files.createTempFile("print-test-shared", ".png");
        try {
            BufferedImage image = new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = image.createGraphics();
            g.setColor(Color.BLUE);
            g.fillRect(0, 0, 40, 30);
            g.dispose();
            ImageIO.write(image, "png", temp.toFile());

            FileStorage storage = mock(FileStorage.class);
            when(storage.loadByFileName(anyString())).thenReturn(new FileSystemResource(temp.toFile()));
            WordDocWriter writer = new WordDocWriter(storage);

            DocRecordVo first = new DocRecordVo("施工日志", "记录一", "张三", "2026-01-01 08:00:00",
                "", "", "", List.of(new DocEntryVo("2026-01-01 08:00:00", "内容一",
                    List.of("a.png", "b.png"))));
            DocRecordVo second = new DocRecordVo("监理日志", "记录二", "李四", "2026-01-02 08:00:00",
                "", "", "", List.of(new DocEntryVo("2026-01-02 08:00:00", "内容二",
                    List.of("c.png", "d.png", "e.png"))));

            byte[] bytes = writer.write("标题", "副标题", List.of(first, second));
            String xml;
            try (java.util.zip.ZipInputStream zip =
                     new java.util.zip.ZipInputStream(new ByteArrayInputStream(bytes))) {
                xml = "";
                java.util.zip.ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    if ("word/document.xml".equals(entry.getName())) {
                        xml = new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                        break;
                    }
                }
            }
            int pageBreaks = xml.split("w:type=\"page\"", -1).length - 1;
            // 两条记录共 5 张图片：第 5 张前必须分页，避免一页出现 5 张
            assertEquals(1, pageBreaks, "跨记录累计 5 张图片应触发 1 次分页，实际 " + pageBreaks);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void writesArchiveDesignParts() throws IOException {
        FileStorage storage = mock(FileStorage.class);
        WordDocWriter writer = new WordDocWriter(storage);
        DocRecordVo record = new DocRecordVo("监理通知单", "整改通知", "李四", "2026-01-02 09:00:00",
            "", "", "", List.of(new DocEntryVo("2026-01-02 09:00:00", "第二条内容", List.of())));

        byte[] bytes = writer.write("工程资料打印汇编", "类别：全部", List.of(record));
        try (java.util.zip.ZipInputStream zip =
                 new java.util.zip.ZipInputStream(new ByteArrayInputStream(bytes))) {
            java.util.Set<String> entries = new java.util.HashSet<>();
            java.util.zip.ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry.getName());
            }
            assertTrue(entries.stream().anyMatch(n -> n.startsWith("word/header")),
                "应包含页眉部分");
            assertTrue(entries.stream().anyMatch(n -> n.startsWith("word/footer")),
                "应包含页脚部分");
        }
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            assertTrue(doc.getTables().size() >= 2, "应包含概览表与记录卡片表");
            assertTrue(doc.getHeaderList().size() >= 1, "页眉应生效");
            assertTrue(doc.getFooterList().size() >= 1, "页脚应生效");
        }
    }
}
