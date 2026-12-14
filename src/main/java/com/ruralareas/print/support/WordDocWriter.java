package com.ruralareas.print.support;

import com.ruralareas.print.vo.PrintVos.DocEntryVo;
import com.ruralareas.print.vo.PrintVos.DocRecordVo;
import com.ruralareas.support.FileStorage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.apache.poi.util.Units;
import org.apache.poi.wp.usermodel.HeaderFooterType;
import org.apache.poi.xwpf.usermodel.BreakType;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTInd;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTShd;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSimpleField;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STShd;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * 工程资料 Word 归档排版：深蓝主色 + 暖金点缀的专业简约风格。
 *
 * <p>版面结构：页眉品牌线、封面标题区与资料概览、每条记录独立卡片（类别色签 + 标题 +
 * 元信息 + 时间轴内容 + 带编号的图片网格）、页脚自动页码。图片计数整篇共享，
 * 满 4 张即分页，单条与批量生成都保证每页最多 4 张图片。
 *
 * @author AI-Generated
 */
@Component
public class WordDocWriter {

    private static final Logger log = LoggerFactory.getLogger(WordDocWriter.class);

    private static final int IMAGES_PER_PAGE = 4;
    private static final int TABLE_COLUMNS = 2;

    /* 设计语言：沉稳工程蓝 + 暖金点缀 + 中性灰阶 */
    private static final String COLOR_PRIMARY = "1F3B63";
    private static final String COLOR_PRIMARY_LIGHT = "5B7B9F";
    private static final String COLOR_ACCENT = "B08A3E";
    private static final String COLOR_TEXT = "2B2B2B";
    private static final String COLOR_MUTED = "6B7280";
    private static final String COLOR_SURFACE = "F4F6F8";
    private static final String COLOR_BORDER = "D8DEE6";

    private static final String FONT_HEADING = "微软雅黑";
    private static final String FONT_BODY = "宋体";

    private final FileStorage fileStorage;

    public WordDocWriter(FileStorage fileStorage) {
        this.fileStorage = fileStorage;
    }

    /** 生成 docx 字节。 */
    public byte[] write(String title, String subtitle, List<DocRecordVo> records) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            setupPage(doc);
            addHeader(doc);
            addFooter(doc);
            addCoverBlock(doc, title, subtitle, records);

            PageState page = new PageState();
            if (records.isEmpty()) {
                addEmptyState(doc);
            }
            int total = records.size();
            for (int i = 0; i < total; i++) {
                addRecord(doc, records.get(i), page, i + 1, total);
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    /* ---------------- 页面与页眉页脚 ---------------- */

    private void setupPage(XWPFDocument doc) {
        doc.getDocument().getBody().addNewSectPr();
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr sect =
            doc.getDocument().getBody().getSectPr();
        sect.addNewPgSz().setW(BigInteger.valueOf(11906));
        sect.getPgSz().setH(BigInteger.valueOf(16838));
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar mar = sect.addNewPgMar();
        mar.setTop(BigInteger.valueOf(1247));
        mar.setBottom(BigInteger.valueOf(1247));
        mar.setLeft(BigInteger.valueOf(1134));
        mar.setRight(BigInteger.valueOf(1134));
        mar.setHeader(BigInteger.valueOf(709));
        mar.setFooter(BigInteger.valueOf(709));
    }

    private void addHeader(XWPFDocument doc) {
        XWPFHeader header = doc.createHeader(HeaderFooterType.DEFAULT);
        XWPFParagraph p = header.getParagraphs().isEmpty() ? header.createParagraph()
            : header.getParagraphs().get(0);
        p.setAlignment(ParagraphAlignment.LEFT);
        addText(p, "工程资料归档文档", FONT_HEADING, 9, COLOR_PRIMARY_LIGHT, false);
        addTabText(p, "RURAL PROJECT ARCHIVE", FONT_HEADING, 8, COLOR_MUTED, false);
        borderBottom(p, COLOR_BORDER, 4);
    }

    private void addFooter(XWPFDocument doc) {
        XWPFFooter footer = doc.createFooter(HeaderFooterType.DEFAULT);
        XWPFParagraph p = footer.getParagraphs().isEmpty() ? footer.createParagraph()
            : footer.getParagraphs().get(0);
        p.setAlignment(ParagraphAlignment.CENTER);
        addText(p, "—  ", FONT_BODY, 9, COLOR_MUTED, false);
        addField(p, "PAGE", "1");
        addText(p, "  /  ", FONT_BODY, 9, COLOR_MUTED, false);
        addField(p, "NUMPAGES", "1");
        addText(p, "  —", FONT_BODY, 9, COLOR_MUTED, false);
    }

    /* ---------------- 封面标题区 ---------------- */

    private void addCoverBlock(XWPFDocument doc, String title, String subtitle,
                               List<DocRecordVo> records) {
        XWPFParagraph heading = doc.createParagraph();
        heading.setAlignment(ParagraphAlignment.CENTER);
        heading.setSpacingBefore(120);
        heading.setSpacingAfter(100);
        addText(heading, title, FONT_HEADING, 22, COLOR_PRIMARY, true);

        XWPFParagraph rule = doc.createParagraph();
        rule.setSpacingAfter(160);
        borderBottom(rule, COLOR_ACCENT, 10);

        XWPFParagraph sub = doc.createParagraph();
        sub.setAlignment(ParagraphAlignment.CENTER);
        sub.setSpacingAfter(220);
        addText(sub, subtitle, FONT_BODY, 9, COLOR_MUTED, false);

        Set<String> names = new LinkedHashSet<>();
        int imageCount = 0;
        for (DocRecordVo record : records) {
            names.add(record.categoryName());
            for (DocEntryVo entry : nullSafe(record.entries())) {
                List<String> entryImages = entry.imageFileNames();
                imageCount += entryImages == null ? 0 : entryImages.size();
            }
        }
        String[] labels = {"资料类别", "记录条数", "图片数量"};
        String[] values = {String.join(" / ", names), records.size() + " 条", imageCount + " 张"};
        XWPFTable table = doc.createTable(1, 3);
        table.setWidth("100%");
        XWPFTableRow row = table.getRow(0);
        row.setHeight(560);
        for (int i = 0; i < labels.length; i++) {
            XWPFTableCell cell = row.getCell(i);
            shadeCell(cell, COLOR_SURFACE);
            cellBorders(cell, COLOR_BORDER, 4);
            cellMargins(cell, 90, 120, 90, 120);
            cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
            XWPFParagraph p = cell.getParagraphs().isEmpty() ? cell.addParagraph()
                : cell.getParagraphs().get(0);
            p.setAlignment(ParagraphAlignment.CENTER);
            p.setSpacingAfter(20);
            addText(p, labels[i], FONT_BODY, 8, COLOR_MUTED, false);
            addText(p, values[i], FONT_HEADING, 11, COLOR_PRIMARY, true);
        }
        doc.createParagraph().setSpacingAfter(60);
    }

    private void addEmptyState(XWPFDocument doc) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        p.setSpacingBefore(400);
        addText(p, "当前筛选条件下暂无资料", FONT_HEADING, 12, COLOR_MUTED, false);
    }

    /* ---------------- 单条记录卡片 ---------------- */

    private static final class PageState {
        private int imagesOnPage;
        private int imageNo;
        private XWPFTable imageTable;
    }

    private void addRecord(XWPFDocument doc, DocRecordVo record, PageState page,
                           int index, int total) {
        ensureRoom(doc, page);
        page.imageTable = null;

        XWPFTable header = doc.createTable(1, 2);
        header.setWidth("100%");
        XWPFTableRow row = header.getRow(0);
        row.setHeight(520);

        XWPFTableCell badge = row.getCell(0);
        badge.setColor(COLOR_PRIMARY);
        cellBorders(badge, COLOR_PRIMARY, 4);
        cellMargins(badge, 100, 100, 100, 100);
        badge.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
        XWPFParagraph badgeText = badge.getParagraphs().isEmpty() ? badge.addParagraph()
            : badge.getParagraphs().get(0);
        badgeText.setAlignment(ParagraphAlignment.CENTER);
        addText(badgeText, record.categoryName(), FONT_HEADING, 10, "FFFFFF", true);

        XWPFTableCell titleCell = row.getCell(1);
        shadeCell(titleCell, COLOR_SURFACE);
        cellBorders(titleCell, COLOR_BORDER, 4);
        cellMargins(titleCell, 100, 140, 100, 140);
        titleCell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
        XWPFParagraph titleText = titleCell.getParagraphs().isEmpty() ? titleCell.addParagraph()
            : titleCell.getParagraphs().get(0);
        addText(titleText, nullToEmpty(record.title()), FONT_HEADING, 12, COLOR_PRIMARY, true);

        XWPFParagraph meta = doc.createParagraph();
        meta.setSpacingBefore(80);
        meta.setSpacingAfter(80);
        indent(meta, 120);
        StringBuilder info = new StringBuilder();
        if (!isBlank(record.date())) {
            info.append("提交时间  ").append(record.date());
        }
        if (!isBlank(record.person())) {
            info.append("     填报人  ").append(record.person());
        }
        if (!isBlank(record.tenderName())) {
            info.append("     标段  ").append(record.tenderName());
        }
        info.append("     第 ").append(index).append(" / ").append(total).append(" 条");
        addText(meta, info.toString(), FONT_BODY, 9, COLOR_MUTED, false);

        for (DocEntryVo entry : nullSafe(record.entries())) {
            if (!isBlank(entry.date()) || !isBlank(entry.content())) {
                XWPFParagraph body = doc.createParagraph();
                body.setSpacingAfter(60);
                indent(body, 240);
                if (!isBlank(entry.date())) {
                    addText(body, entry.date(), FONT_HEADING, 9, COLOR_PRIMARY_LIGHT, true);
                    addText(body, "   ", FONT_BODY, 9, COLOR_MUTED, false);
                }
                addText(body, nullToEmpty(entry.content()), FONT_BODY, 10.5, COLOR_TEXT, false);
            }
            List<String> imageNames = entry.imageFileNames();
            for (String fileName : imageNames == null ? List.<String>of() : imageNames) {
                addImage(doc, page, fileName);
            }
        }
        XWPFParagraph gap = doc.createParagraph();
        gap.setSpacingAfter(80);
    }

    /* ---------------- 图片网格 ---------------- */

    private boolean ensureRoom(XWPFDocument doc, PageState page) {
        if (page.imagesOnPage >= IMAGES_PER_PAGE) {
            doc.createParagraph().createRun().addBreak(BreakType.PAGE);
            page.imagesOnPage = 0;
            page.imageTable = null;
            return true;
        }
        return false;
    }

    private void addImage(XWPFDocument doc, PageState page, String fileName) {
        boolean newPage = ensureRoom(doc, page);
        if (newPage || page.imageTable == null) {
            page.imageTable = doc.createTable(1, TABLE_COLUMNS);
            page.imageTable.setWidth("100%");
        }
        int cellIndex = page.imagesOnPage % TABLE_COLUMNS;
        XWPFTableRow row = page.imageTable.getRow(page.imageTable.getRows().size() - 1);
        XWPFTableCell cell = row.getCell(cellIndex);
        cellBorders(cell, COLOR_BORDER, 2);
        cellMargins(cell, 80, 80, 60, 80);
        cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);

        XWPFParagraph imageParagraph = cell.getParagraphs().isEmpty()
            ? cell.addParagraph() : cell.getParagraphs().get(0);
        imageParagraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = imageParagraph.createRun();
        page.imageNo++;
        try {
            byte[] bytes = loadImage(fileName);
            int[] size = scaledSize(bytes);
            run.addPicture(new ByteArrayInputStream(bytes), pictureType(fileName), safeName(fileName),
                Units.toEMU(size[0]), Units.toEMU(size[1]));
        } catch (Exception ex) {
            log.warn("Word 图片嵌入失败，已用占位文字替代: {}", fileName, ex);
            run.setText("[图片：" + safeName(fileName) + "]");
        }

        XWPFParagraph caption = cell.addParagraph();
        caption.setAlignment(ParagraphAlignment.CENTER);
        caption.setSpacingBefore(30);
        addText(caption, "图 " + page.imageNo + "  ·  " + shortName(fileName),
            FONT_BODY, 8, COLOR_MUTED, false);

        page.imagesOnPage++;
        if (cellIndex == TABLE_COLUMNS - 1 && page.imagesOnPage < IMAGES_PER_PAGE) {
            page.imageTable.createRow();
        }
    }

    /* ---------------- 基础样式工具 ---------------- */

    private void addText(XWPFParagraph paragraph, String text, String font, double size,
                         String color, boolean bold) {
        XWPFRun run = paragraph.createRun();
        applyRun(run, font, size, color, bold);
        run.setText(nullToEmpty(text));
    }

    private void addTabText(XWPFParagraph paragraph, String text, String font, double size,
                            String color, boolean bold) {
        paragraph.createRun().addTab();
        addText(paragraph, text, font, size, color, bold);
    }

    private void applyRun(XWPFRun run, String font, double size, String color, boolean bold) {
        run.setFontFamily(font);
        try {
            org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR ctr = run.getCTR();
            org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr rPr =
                ctr.isSetRPr() ? ctr.getRPr() : ctr.addNewRPr();
            org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts fonts =
                rPr.sizeOfRFontsArray() > 0 ? rPr.getRFontsArray(0) : rPr.addNewRFonts();
            fonts.setEastAsia(font);
        } catch (Exception ex) {
            log.debug("设置中文字体失败，沿用默认字体", ex);
        }
        run.setFontSize(size);
        run.setColor(color);
        run.setBold(bold);
    }

    private void addField(XWPFParagraph paragraph, String instruction, String fallback) {
        CTSimpleField field = paragraph.getCTP().addNewFldSimple();
        field.setInstr(instruction);
        field.addNewR().addNewT().setStringValue(fallback);
    }

    private org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr pPr(XWPFParagraph paragraph) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP p = paragraph.getCTP();
        return p.isSetPPr() ? p.getPPr() : p.addNewPPr();
    }

    private org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr tcPr(XWPFTableCell cell) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc tc = cell.getCTTc();
        return tc.isSetTcPr() ? tc.getTcPr() : tc.addNewTcPr();
    }

    private void borderBottom(XWPFParagraph paragraph, String color, int size) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPBdr borders =
            pPr(paragraph).isSetPBdr() ? pPr(paragraph).getPBdr() : pPr(paragraph).addNewPBdr();
        CTBorder bottom = borders.addNewBottom();
        bottom.setVal(STBorder.SINGLE);
        bottom.setColor(color);
        bottom.setSz(BigInteger.valueOf(size));
        bottom.setSpace(BigInteger.valueOf(2));
    }

    private void shadeCell(XWPFTableCell cell, String color) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr props = tcPr(cell);
        CTShd shd = props.isSetShd() ? props.getShd() : props.addNewShd();
        shd.setVal(STShd.CLEAR);
        shd.setColor("auto");
        shd.setFill(color);
    }

    private void cellBorders(XWPFTableCell cell, String color, int size) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr props = tcPr(cell);
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcBorders borders =
            props.isSetTcBorders() ? props.getTcBorders() : props.addNewTcBorders();
        for (CTBorder border : new CTBorder[]{borders.addNewTop(), borders.addNewLeft(),
            borders.addNewBottom(), borders.addNewRight()}) {
            border.setVal(STBorder.SINGLE);
            border.setColor(color);
            border.setSz(BigInteger.valueOf(size));
            border.setSpace(BigInteger.valueOf(0));
        }
    }

    private void cellMargins(XWPFTableCell cell, int top, int left, int bottom, int right) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr props = tcPr(cell);
        CTTcMar mar = props.isSetTcMar() ? props.getTcMar() : props.addNewTcMar();
        mar.addNewTop().setW(BigInteger.valueOf(top));
        mar.addNewTop().setType(STTblWidth.DXA);
        mar.addNewLeft().setW(BigInteger.valueOf(left));
        mar.addNewLeft().setType(STTblWidth.DXA);
        mar.addNewBottom().setW(BigInteger.valueOf(bottom));
        mar.addNewBottom().setType(STTblWidth.DXA);
        mar.addNewRight().setW(BigInteger.valueOf(right));
        mar.addNewRight().setType(STTblWidth.DXA);
    }

    private void indent(XWPFParagraph paragraph, int twips) {
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr props = pPr(paragraph);
        CTInd ind = props.isSetInd() ? props.getInd() : props.addNewInd();
        ind.setLeft(BigInteger.valueOf(twips));
    }

    private byte[] loadImage(String fileName) throws IOException {
        Resource resource = fileStorage.loadByFileName(fileName);
        try (InputStream in = resource.getInputStream()) {
            return in.readAllBytes();
        }
    }

    private int[] scaledSize(byte[] bytes) {
        int width = 240;
        int height = 160;
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image != null && image.getWidth() > 0 && image.getHeight() > 0) {
                double ratio = Math.min((double) width / image.getWidth(),
                    (double) height / image.getHeight());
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

    private String shortName(String fileName) {
        String name = safeName(fileName);
        return name.length() <= 28 ? name : name.substring(0, 12) + "…" + name.substring(name.length() - 12);
    }

    private List<DocEntryVo> nullSafe(List<DocEntryVo> list) {
        return list == null ? List.of() : list;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
