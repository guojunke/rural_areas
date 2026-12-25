package com.ruralareas.print.vo;

import java.util.List;

/**
 * 打印模块响应结构：三类资料统一成同一套行结构。
 *
 * @author AI-Generated
 */
public final class PrintVos {

    private PrintVos() {
    }

    /**
     * 打印筛选条件。列表与 Word 共用，保证「看到什么就生成什么」。
     *
     * @param category notice / supervision / construction，空为全部
     * @param startTime 起始时间，格式 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss
     * @param endTime 结束时间，格式同上；仅日期时包含当天全部时间
     * @param key 单条记录标识（category:id），传入时只生成这一条
     */
    public record PrintQuery(String category, String startTime, String endTime, String key) {

        public boolean hasKey () {
            return key != null && !key.isBlank();
        }
    }

    /**
     * 图片引用。
     *
     * @param fileName 存储文件名（用于 /file/download）
     * @param url 可直接内联预览的地址
     */
    public record ImageVo(String fileName, String url) {
    }

    /**
     * 统一列表行。
     *
     * @param key 类别与主键组合，形如 notice:12
     * @param category notice / supervision / construction
     * @param categoryName 类别中文名
     * @param id 业务主键
     * @param title 标题（日志类为自动生成的编号标题）
     * @param date 最近提交时间
     * @param content 全部轮次内容（按轮次正序以分号连接）
     * @param person 填报/发起人
     * @param status 状态
     * @param tenderId 标段 id
     * @param tenderName 标段名称
     * @param proType 工程类型编码
     * @param proTypeName 工程类型名称
     * @param proTypeId 工程量 id
     * @param proQuantityName 工程量名称
     * @param imageCount 图片总数
     * @param images 全部轮次图片
     */
    public record PrintRecordVo(String key, String category, String categoryName, Long id, String title,
                                String date, String content, String person, String status,
                                Integer tenderId, String tenderName, String proType, String proTypeName,
                                Long proTypeId, String proQuantityName, Integer imageCount,
                                List<ImageVo> images) {
    }

    /**
     * Word 文档中的一轮记录。
     *
     * @param date 本轮时间
     * @param content 本轮内容
     * @param imageFileNames 本轮图片文件名
     */
    public record DocEntryVo(String date, String content, List<String> imageFileNames) {
    }

    /**
     * Word 文档中的一条资料。
     *
     * @param categoryName 类别中文名
     * @param title 标题
     * @param person 填报人
     * @param date 汇总时间
     * @param tenderName 标段名称
     * @param proTypeName 工程类型名称
     * @param proQuantityName 工程量名称
     * @param entries 全部轮次（按时间正序）
     */
    public record DocRecordVo(String categoryName, String title, String person, String date,
                              String tenderName, String proTypeName, String proQuantityName,
                              List<DocEntryVo> entries) {
    }
}
