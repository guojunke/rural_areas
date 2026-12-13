package com.ruralareas.nodeapproval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 节点报验请求参数。
 */
public final class NodeApprovalDtos {

    private NodeApprovalDtos() {
    }

    public record SubmitRequest(
        @NotNull Long proTypeId,
        @NotBlank String nodeKey,
        @NotBlank String content) {
    }

    public record ResubmitRequest(
        @NotNull Long proTypeId,
        @NotBlank String nodeKey,
        @NotBlank String content) {
    }

    public record ReviewRequest(
        @NotNull Long proTypeId,
        @NotBlank String nodeKey,
        @NotBlank @Pattern(regexp = "approve|reject") String decision,
        String comment) {
    }
}
