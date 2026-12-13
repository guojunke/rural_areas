package com.ruralareas.supervisornotice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 通知单请求参数。
 *
 * @author AI-Generated
 */
public final class SupervisorNoticeDtos {

    private SupervisorNoticeDtos() {
    }

    /**
     * 发起请求。
     *
     * @param title 通知事项
     * @param content 通知内容
     */
    public record IssueRequest(@NotBlank String title, @NotBlank String content,
                               Long tenderId, String proType, Long proTypeId) {
    }

    /**
     * 回复请求。
     *
     * @param id 通知单 id
     * @param content 回复内容
     */
    public record ReplyRequest(@NotNull Long id, @NotBlank String content) {
    }

    /**
     * 审核请求。
     *
     * @param id 通知单 id
     * @param decision approve 或 reject
     * @param comment 操作意见
     */
    public record ReviewRequest(@NotNull Long id,
                                @NotBlank @Pattern(regexp = "approve|reject") String decision,
                                String comment) {
    }
}
