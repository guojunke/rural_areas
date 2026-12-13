package com.ruralareas.nodeapproval.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.DetailVo;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.ListItemVo;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.PermissionVo;
import org.springframework.web.multipart.MultipartFile;

/**
 * 节点报验业务接口。
 */
public interface NodeApprovalService {

    PermissionVo permissions();

    PageResult<ListItemVo> list(String status, Long tenderId, long pageNum, long pageSize);

    PageResult<ListItemVo> reviewList(Long tenderId, long pageNum, long pageSize);

    DetailVo detail(Long proTypeId, String nodeKey);

    void submit(Long proTypeId, String nodeKey, String content, MultipartFile[] files);

    void resubmit(Long proTypeId, String nodeKey, String content, MultipartFile[] files);

    void review(Long proTypeId, String nodeKey, String decision, String comment);
}
