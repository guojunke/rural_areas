package com.ruralareas.print.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.print.service.PrintService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 打印资料接口：三类资料统一列表 + Word 生成。
 *
 * @author AI-Generated
 */
@RestController
@RequestMapping("/api/print")
public class PrintController {

    private static final String DOCX_TYPE =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final PrintService mPrintService;

    public PrintController(PrintService printService) {
        mPrintService = printService;
    }

    /**
     * 统一列表。
     *
     * @param category notice / supervision / construction，空为全部
     * @param tenderId 标段 id
     * @param proType 工程类型编码
     * @param proTypeId 工程量 id
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    @GetMapping("/list")
    public ApiResult<?> list(@RequestParam(required = false) String category,
                             @RequestParam(required = false) Long tenderId,
                             @RequestParam(required = false) String proType,
                             @RequestParam(required = false) Long proTypeId,
                             @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResult.ok(mPrintService.list(category, tenderId, proType, proTypeId,
            Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))));
    }

    /**
     * 生成并下载 Word 文档（时间正序，每页最多 4 张图片）。
     *
     * @param category 类别
     * @param tenderId 标段 id
     * @param proType 工程类型编码
     * @param proTypeId 工程量 id
     * @param response 响应流
     */
    @GetMapping("/word")
    public void word(@RequestParam(required = false) String category,
                     @RequestParam(required = false) Long tenderId,
                     @RequestParam(required = false) String proType,
                     @RequestParam(required = false) Long proTypeId,
                     HttpServletResponse response) throws IOException {
        byte[] bytes = mPrintService.word(category, tenderId, proType, proTypeId);
        String fileName = "工程资料打印汇编_" + System.currentTimeMillis() + ".docx";
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(DOCX_TYPE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename*=UTF-8''" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.flushBuffer();
    }
}
