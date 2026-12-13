package com.ruralareas.worklog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 日志模块请求参数。
 *
 * @author AI-Generated
 */
public final class WorkLogDtos {

    private WorkLogDtos() {
    }

    /**
     * 上报请求。
     *
     * @param content 日志内容
     */
    public record SubmitRequest(@NotBlank String content,
                                Long tenderId, String proType, Long proTypeId) {
    }

    /**
     * 重新上报请求。
     *
     * @param id 日志 id
     * @param content 日志内容
     */
    public record ResubmitRequest(@NotNull Long id, @NotBlank String content) {
    }

    /**
     * 审核请求。
     *
     * @param id 日志 id
     * @param decision approve 或 reject
     * @param comment 操作意见
     */
    public record ReviewRequest(@NotNull Long id,
                                @NotBlank @Pattern(regexp = "approve|reject") String decision,
                                String comment) {
    }
}
