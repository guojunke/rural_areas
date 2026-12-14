package com.ruralareas.print.support;

import com.ruralareas.print.vo.PrintVos.DocEntryVo;
import com.ruralareas.print.vo.PrintVos.DocRecordVo;
import com.ruralareas.support.FileStorage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.BreakType;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * 打印资料 Word 文档生成：按时间正序输出日期、内容、图片，每页最多 4 张图片。
 *
 * <p>图片以 2 列 × 2 行表格排版，图片计数在整个文档内共享，满 4 张即分页，
 * 单条生成与批量生成都遵守同一规则；图片字节来自 {@link FileStorage}，与 /file/download 同源。
 *
 * @author AI-Generated
 */
@Component
public class WordDocWriter {

    private static final Logger log = LoggerFactory.getLogger(WordDocWriter.class);

    /** 每页图片上限，需求约定 4 张。 */
    private static final int IMAGES_PER_PAGE = 4;
    private static final int TABLE_COLUMNS = 2;
    /** 表格内单张图片最大宽度（像素，96 DPI）。 */
    private static final int IMAGE_MAX_WIDTH = 230;
    private static final int IMAGE_MAX_HEIGHT = 150;

    private final FileStorage fileStorage;

    public WordDocWriter(FileStorage fileStorage) {
        this.fileStorage = fileStorage;
    }

    /**
     * 生成 docx 字节。
     *
     * @param title 文档主标题
     * @param subtitle 副标题（筛选条件摘要）
     * @param records 已按时间正序排列的资料
     * @return docx 字节
     */
    public byte[] write(String title, String subtitle, List<DocRecordVo> records) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            addTitle(doc, title);
            addSubtitle(doc, subtitle);
            if (records.isEmpty()) {
                XWPFParagraph empty = doc.createParagraph();
                addText(empty, "当前筛选条件下暂无资料。", false, 11);
            }
            ImagePageState page = new ImagePageState();
            for (DocRecordVo record : records) {
                addRecord(doc, record, page);
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    /** 整篇文档共享的图片分页计数。 */
    private static final class ImagePageState {
        private int imagesOnPage;
    }

    private void addRecord(XWPFDocument doc, DocRecordVo record, ImagePageState page) {
        // 上一条资料刚好放满 4 张图片时，先换页再写本条标题
        ensureRoom(doc, page);
        XWPFParagraph heading = doc.createParagraph();
        heading.setSpacingBefore(240);
        addText(heading, "【" + record.categoryName() + "】" + nullToEmpty(record.title()), true, 14);

        XWPFParagraph meta = doc.createParagraph();
        StringBuilder metaText = new StringBuilder("时间：").append(nullToEmpty(record.date()));
        if (!isBlank(record.person())) {
            metaText.append("    填报人：").append(record.person());
        }
        if (!isBlank(record.tenderName())) {
            metaText.append("    标段：").append(record.tenderName());
        }
        if (!isBlank(record.proTypeName())) {
            metaText.append("    工程类型：").append(record.proTypeName());
        }
        if (!isBlank(record.proQuantityName())) {
            metaText.append("    工程量：").append(record.proQuantityName());
        }
        addText(meta, metaText.toString(), false, 10);

        List<DocEntryVo> entries = record.entries() == null ? List.of() : record.entries();
        XWPFTable imageTable = null;
        int cellIndex = 0;

        for (DocEntryVo entry : entries) {
            if (!isBlank(entry.date()) || !isBlank(entry.content())) {
                XWPFParagraph body = doc.createParagraph();
                String prefix = isBlank(entry.date()) ? "" : entry.date() + "  ";
                addText(body, prefix + nullToEmpty(entry.content()), false, 11);
            }
            List<String> imageNames = entry.imageFileNames() == null ? List.of() : entry.imageFileNames();
            for (String fileName : imageNames) {
                if (ensureRoom(doc, page)) {
                    imageTable = null;
                    cellIndex = 0;
                }
                // 每条资料的图片单独成表，避免跨记录回填到之前的表导致排版错位
                if (imageTable == null || page.imagesOnPage % IMAGES_PER_PAGE == 0) {
                    imageTable = doc.createTable(1, TABLE_COLUMNS);
                    imageTable.setWidth("100%");
                    cellIndex = 0;
                }
                XWPFTableCell cell = imageTable.getRow(imageTable.getRows().size() - 1)
                    .getCell(cellIndex % TABLE_COLUMNS);
                addImage(cell, fileName);
                cellIndex += 1;
                page.imagesOnPage += 1;
                if (cellIndex % TABLE_COLUMNS == 0 && page.imagesOnPage % IMAGES_PER_PAGE != 0) {
                    XWPFTableRow nextRow = imageTable.createRow();
                    nextRow.getCell(0);
                    nextRow.getCell(1);
                }
            }
        }
    }

    /** 当前页图片已满则插入分页符并清零，返回是否发生了换页。 */
    private boolean ensureRoom(XWPFDocument doc, ImagePageState page) {
        if (page.imagesOnPage >= IMAGES_PER_PAGE) {
            doc.createParagraph().createRun().addBreak(BreakType.PAGE);
            page.imagesOnPage = 0;
            return true;
        }
        return false;
    }

    private void addImage(XWPFTableCell cell, String fileName) {
        XWPFParagraph paragraph = cell.getParagraphs().isEmpty() ? cell.addParagraph() : cell.getParagraphs().get(0);
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = paragraph.createRun();
        try {
            byte[] bytes = loadImage(fileName);
            int[] size = scaledSize(bytes);
            int type = pictureType(fileName);
            run.addPicture(new java.io.ByteArrayInputStream(bytes), type, safeName(fileName),
                Units.toEMU(size[0]), Units.toEMU(size[1]));
        } catch (Exception ex) {
            log.warn("Word 图片嵌入失败，已用占位文字替代: {}", fileName, ex);
            run.setText("[图片：" + safeName(fileName) + "]");
        }
        XWPFParagraph caption = cell.addParagraph();
        caption.setAlignment(ParagraphAlignment.CENTER);
        addText(caption, safeName(fileName), false, 8);
    }

    private byte[] loadImage(String fileName) throws IOException {
        Resource resource = fileStorage.loadByFileName(fileName);
        try (InputStream in = resource.getInputStream()) {
            return in.readAllBytes();
        }
    }

    private int[] scaledSize(byte[] bytes) {
        int width = IMAGE_MAX_WIDTH;
        int height = IMAGE_MAX_HEIGHT;
        try {
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
            if (image != null && image.getWidth() > 0 && image.getHeight() > 0) {
                double ratio = Math.min((double) IMAGE_MAX_WIDTH / image.getWidth(),
                    (double) IMAGE_MAX_HEIGHT / image.getHeight());
                width = Math.max(1, (int) Math.round(image.getWidth() * Math.min(ratio, 1)));
                height = Math.max(1, (int) Math.round(image.getHeight() * Math.min(ratio, 1)));
            }
        } catch (IOException ex) {
            log.debug("读取图片尺寸失败，使用默认尺寸", ex);
        }
        return new int[]{width, height};
    }

    private int pictureType(String fileName) {
        String name = safeName(fileName).toLowerCase();
        if (name.endsWith(".png")) {
            return XWPFDocument.PICTURE_TYPE_PNG;
        }
        if (name.endsWith(".gif")) {
            return XWPFDocument.PICTURE_TYPE_GIF;
        }
        if (name.endsWith(".bmp")) {
            return XWPFDocument.PICTURE_TYPE_BMP;
        }
        return XWPFDocument.PICTURE_TYPE_JPEG;
    }

    private String safeName(String fileName) {
        if (isBlank(fileName)) {
            return "image.jpg";
        }
        String name = fileName.replace('\\', '/');
        return name.substring(name.lastIndexOf('/') + 1);
    }

    private void addTitle(XWPFDocument doc, String title) {
        XWPFParagraph paragraph = doc.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        addText(paragraph, title, true, 18);
    }

    private void addSubtitle(XWPFDocument doc, String subtitle) {
        if (isBlank(subtitle)) {
            return;
        }
        XWPFParagraph paragraph = doc.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        addText(paragraph, subtitle, false, 10);
    }

    private void addText(XWPFParagraph paragraph, String text, boolean bold, int size) {
        XWPFRun run = paragraph.createRun();
        run.setBold(bold);
        run.setFontSize(size);
        run.setFontFamily("宋体");
        run.setText(nullToEmpty(text));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
