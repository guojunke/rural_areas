package com.ruralareas.nodeapproval.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.nodeapproval.dto.NodeApprovalDtos.ResubmitRequest;
import com.ruralareas.nodeapproval.dto.NodeApprovalDtos.ReviewRequest;
import com.ruralareas.nodeapproval.dto.NodeApprovalDtos.SubmitRequest;
import com.ruralareas.nodeapproval.service.NodeApprovalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 工程量施工节点报验接口。
 */
@RestController
@RequestMapping("/api/nodeApproval")
public class NodeApprovalController {

    private final NodeApprovalService nodeApprovalService;

    public NodeApprovalController(NodeApprovalService nodeApprovalService) {
        this.nodeApprovalService = nodeApprovalService;
    }

    @GetMapping("/permissions")
    public ApiResult<?> permissions() {
        return ApiResult.ok(nodeApprovalService.permissions());
    }

    @GetMapping("/list")
    public ApiResult<?> list(@RequestParam(required = false) String status,
                             @RequestParam(required = false) Long tenderId,
                             @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResult.ok(nodeApprovalService.list(status, tenderId,
            Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
    }

    @GetMapping("/reviewList")
    public ApiResult<?> reviewList(@RequestParam(required = false) Long tenderId,
                                   @RequestParam(defaultValue = "1") int pageNum,
                                   @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResult.ok(nodeApprovalService.reviewList(tenderId,
            Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
    }

    @GetMapping("/detail")
    public ApiResult<?> detail(@RequestParam Long proTypeId,
                               @RequestParam String nodeKey) {
        return ApiResult.ok(nodeApprovalService.detail(proTypeId, nodeKey));
    }

    @PostMapping("/submit")
    public ApiResult<?> submit(@Valid @ModelAttribute SubmitRequest request,
                               @RequestParam(value = "files", required = false) MultipartFile[] files) {
        nodeApprovalService.submit(request.proTypeId(), request.nodeKey(), request.content(), files);
        return ApiResult.ok();
    }

    @PostMapping("/resubmit")
    public ApiResult<?> resubmit(@Valid @ModelAttribute ResubmitRequest request,
                                 @RequestParam(value = "files", required = false) MultipartFile[] files) {
        nodeApprovalService.resubmit(request.proTypeId(), request.nodeKey(), request.content(), files);
        return ApiResult.ok();
    }

    @PostMapping("/review")
    public ApiResult<?> review(@Valid @RequestBody ReviewRequest request) {
        nodeApprovalService.review(request.proTypeId(), request.nodeKey(),
            request.decision(), request.comment());
        return ApiResult.ok();
    }
}
