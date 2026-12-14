package com.ruralareas.print.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.print.vo.PrintVos.DocRecordVo;
import com.ruralareas.print.vo.PrintVos.PrintRecordVo;
import java.io.IOException;
import java.util.List;

/**
 * 打印资料服务：监理通知单 / 监理日志 / 施工日志三类统一查询与 Word 生成。
 *
 * @author AI-Generated
 */
public interface PrintService {

    /**
     * 统一列表（按提交时间倒序，便于查看最新记录）。
     *
     * @param category notice / supervision / construction，空表示全部
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<PrintRecordVo> list(String category, long pageNum, long pageSize);

    /**
     * 取全部匹配记录并按时间正序整理成 Word 段落数据。
     *
     * @param category 类别
     * @return 时间正序的资料列表
     */
    List<DocRecordVo> documents(String category);

    /**
     * 生成 Word 字节。
     *
     * @param category 类别
     * @return docx 字节
     */
    byte[] word(String category) throws IOException;

    /**
     * 筛选条件摘要，用于 Word 副标题。
     *
     * @param category 类别
     * @return 摘要文本
     */
    String description(String category);
}
