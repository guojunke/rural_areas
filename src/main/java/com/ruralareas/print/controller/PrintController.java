package com.ruralareas.print.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.print.service.PrintService;
import com.ruralareas.print.vo.PrintVos.PrintQuery;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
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
     * @param startTime 起始时间（yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss）
     * @param endTime 结束时间（同上，仅日期时包含当天）
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    @GetMapping("/list")
    public ApiResult<?> list(@RequestParam(required = false) String category,
                             @RequestParam(required = false) String startTime,
                             @RequestParam(required = false) String endTime,
                             @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "20") int pageSize) {
        PrintQuery query = new PrintQuery(category, startTime, endTime, null);
        return ApiResult.ok(mPrintService.list(query,
            Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))));
    }

    /**
     * 生成并下载 Word 文档。
     *
     * <p>传 key（category:id）只生成该条记录；否则按当前类别 + 时间范围批量生成，
     * 全部按时间正序，且无论单条还是批量都遵守每页最多 4 张图片。
     *
     * @param category 类别
     * @param startTime 起始时间
     * @param endTime 结束时间
     * @param key 单条记录标识，形如 notice:12
     * @param response 响应流
     */
    @GetMapping("/word")
    public void word(@RequestParam(required = false) String category,
                     @RequestParam(required = false) String startTime,
                     @RequestParam(required = false) String endTime,
                     @RequestParam(required = false) String key,
                     HttpServletResponse response) throws IOException {
        byte[] bytes = mPrintService.word(new PrintQuery(category, startTime, endTime, key));
        String fileName = (key == null || key.isBlank() ? "工程资料打印汇编_" : "工程资料_")
            + System.currentTimeMillis() + ".docx";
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
