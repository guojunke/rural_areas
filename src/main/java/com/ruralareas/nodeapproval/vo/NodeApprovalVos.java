package com.ruralareas.nodeapproval.vo;

import java.util.List;

/**
 * 节点报验响应结构。
 */
public final class NodeApprovalVos {

    private NodeApprovalVos() {
    }

    public record PermissionVo(boolean canSubmit, boolean canReview) {
    }

    public record ImageVo(String fileName, String url) {
    }

    public record EntryVo(
        Long id,
        Integer round,
        String content,
        String status,
        String submitTime,
        String reporterName,
        String reviewerName,
        String reviewComment,
        String reviewedAt,
        List<ImageVo> images) {
    }

    public record ListItemVo(
        Long id,
        Long proTypeId,
        String nodeKey,
        String nodeLabel,
        String status,
        Integer round,
        String content,
        String reporterName,
        Long tenderId,
        String tenderName,
        String submitTime,
        String reviewerName,
        String reviewComment,
        String reviewedAt,
        List<ImageVo> images) {
    }

    public record DetailVo(
        Long proTypeId,
        String nodeKey,
        String nodeLabel,
        String status,
        Long tenderId,
        String tenderName,
        String submitTime,
        List<EntryVo> entries) {
    }
}
