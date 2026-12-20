package com.ruralareas.nodeapproval.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.Tender;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.nodeapproval.entity.NodeApproval;
import com.ruralareas.nodeapproval.mapper.NodeApprovalMapper;
import com.ruralareas.nodeapproval.service.NodeApprovalService;
import com.ruralareas.nodeapproval.support.NodeApprovalAttachment;
import com.ruralareas.nodeapproval.support.NodeApprovalRoles;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.DetailVo;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.EntryVo;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.ImageVo;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.ListItemVo;
import com.ruralareas.nodeapproval.vo.NodeApprovalVos.PermissionVo;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ProcessItemDict;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * 节点报验业务实现。
 */
@Service
public class NodeApprovalServiceImpl implements NodeApprovalService {

    private static final int MAX_FILES = 9;
    private static final long MAX_IMAGE_SIZE = 10L * 1024L * 1024L;

    private final NodeApprovalMapper nodeApprovalMapper;
    private final ProjectTypeMapper projectTypeMapper;
    private final TenderMapper tenderMapper;
    private final FileStorage fileStorage;

    public NodeApprovalServiceImpl(NodeApprovalMapper nodeApprovalMapper,
                                   ProjectTypeMapper projectTypeMapper,
                                   TenderMapper tenderMapper,
                                   FileStorage fileStorage) {
        this.nodeApprovalMapper = nodeApprovalMapper;
        this.projectTypeMapper = projectTypeMapper;
        this.tenderMapper = tenderMapper;
        this.fileStorage = fileStorage;
    }

    @Override
    public PermissionVo permissions() {
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        return new PermissionVo(NodeApprovalRoles.canSubmit(user.roleId()),
            NodeApprovalRoles.canReview(user.roleId()));
    }

    @Override
    public PageResult<ListItemVo> list(String status, Long tenderId, long pageNum, long pageSize) {
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        validateStatus(status);
        QueryWrapper<NodeApproval> wrapper = currentRows();
        applyScope(wrapper, user, tenderId);
        if (status != null && !status.isBlank()) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("submit_at").orderByDesc("id");
        IPage<NodeApproval> page = nodeApprovalMapper.selectPage(
            new Page<>(pageNum, pageSize), wrapper);
        return toPage(page);
    }

    @Override
    public PageResult<ListItemVo> reviewList(Long tenderId, long pageNum, long pageSize) {
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        NodeApprovalRoles.requireReviewer(user.roleId());
        QueryWrapper<NodeApproval> wrapper = currentRows();
        wrapper.eq("status", NodeApprovalRoles.STATUS_PENDING);
        if (tenderId != null) {
            wrapper.eq("tender_id", tenderId);
        }
        wrapper.orderByDesc("submit_at").orderByDesc("id");
        IPage<NodeApproval> page = nodeApprovalMapper.selectPage(
            new Page<>(pageNum, pageSize), wrapper);
        return toPage(page);
    }

    @Override
    public DetailVo detail(Long proTypeId, String nodeKey) {
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        ProjectType projectType = requireProjectType(proTypeId, nodeKey);
        List<NodeApproval> rows = nodeApprovalMapper.selectList(
            new QueryWrapper<NodeApproval>()
                .eq("pro_type_id", proTypeId)
                .eq("node_key", nodeKey)
                .orderByAsc("round"));
        if (rows.isEmpty()) {
            throw new BizException("节点报验不存在");
        }
        checkTenderScope(user, rows.get(0).getTenderId());
        NodeApproval current = rows.get(rows.size() - 1);
        Map<Long, List<ImageVo>> images = imagesByEntryIds(
            rows.stream().map(NodeApproval::getId).toList());
        List<EntryVo> entries = new ArrayList<>();
        for (NodeApproval row : rows) {
            entries.add(new EntryVo(row.getId(), row.getRound(), row.getContent(), row.getStatus(),
                NodeApprovalRoles.format(row.getSubmitAt()), row.getReporterName(),
                row.getReviewerName(), row.getReviewComment(),
                NodeApprovalRoles.format(row.getReviewedAt()),
                images.getOrDefault(row.getId(), List.of())));
        }
        return new DetailVo(proTypeId, nodeKey, nodeLabel(projectType, nodeKey),
            current.getStatus(), current.getTenderId(), current.getTenderName(),
            NodeApprovalRoles.format(current.getSubmitAt()), entries);
    }

    @Override
    @Transactional
    public void submit(Long proTypeId, String nodeKey, String content, MultipartFile[] files) {
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        NodeApprovalRoles.requireSubmitter(user.roleId());
        ProjectType projectType = requireProjectType(proTypeId, nodeKey);
        checkSubmitTender(user, projectType);
        checkFiles(files);
        if (latest(proTypeId, nodeKey) != null) {
            throw new BizException("该节点已有报验流程，请使用重新报验");
        }
        Tender tender = requireTender(projectType.getTenderId());
        NodeApproval row = newRound(proTypeId, nodeKey, tender, 1, content, user);
        insert(row);
        attachFiles(files, row.getId());
    }

    @Override
    @Transactional
    public void resubmit(Long proTypeId, String nodeKey, String content, MultipartFile[] files) {
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        NodeApprovalRoles.requireSubmitter(user.roleId());
        ProjectType projectType = requireProjectType(proTypeId, nodeKey);
        checkSubmitTender(user, projectType);
        checkFiles(files);
        NodeApproval current = latest(proTypeId, nodeKey);
        if (current == null) {
            throw new BizException("节点报验不存在");
        }
        if (!user.userId().equals(current.getReporterId())) {
            throw new BizException("只有原施工单位上报人可以重新报验");
        }
        if (!NodeApprovalRoles.STATUS_REJECTED.equals(current.getStatus())) {
            throw new BizException("节点报验状态不允许重新上报");
        }
        Tender tender = requireTender(projectType.getTenderId());
        NodeApproval row = newRound(proTypeId, nodeKey, tender,
            current.getRound() + 1, content, user);
        insert(row);
        attachFiles(files, row.getId());
    }

    @Override
    @Transactional
    public void review(Long proTypeId, String nodeKey, String decision, String comment) {
        if (!"approve".equals(decision) && !"reject".equals(decision)) {
            throw new BizException("审核操作不合法");
        }
        CurrentUser.Principal user = NodeApprovalRoles.requireUser();
        NodeApprovalRoles.requireReviewer(user.roleId());
        requireProjectType(proTypeId, nodeKey);
        NodeApproval current = latest(proTypeId, nodeKey);
        if (current == null) {
            throw new BizException("节点报验不存在");
        }
        if (!NodeApprovalRoles.STATUS_PENDING.equals(current.getStatus())) {
            throw new BizException("节点报验状态不允许审核");
        }
        if ("reject".equals(decision) && (comment == null || comment.isBlank())) {
            throw new BizException("驳回必须填写审核意见");
        }
        String targetStatus = "approve".equals(decision)
            ? NodeApprovalRoles.STATUS_APPROVED : NodeApprovalRoles.STATUS_REJECTED;
        int rows = nodeApprovalMapper.update(null, new UpdateWrapper<NodeApproval>()
            .set("status", targetStatus)
            .set("reviewer_id", user.userId())
            .set("reviewer_name", user.username())
            .set("review_comment", comment == null ? "" : comment.trim())
            .set("reviewed_at", LocalDateTime.now())
            .eq("id", current.getId())
            .eq("status", NodeApprovalRoles.STATUS_PENDING));
        if (rows == 0) {
            throw new BizException("节点报验状态已变化，请刷新后重试");
        }
    }

    private QueryWrapper<NodeApproval> currentRows() {
        QueryWrapper<NodeApproval> wrapper = new QueryWrapper<>();
        wrapper.apply("id IN (SELECT MAX(id) FROM node_approval "
            + "WHERE is_deleted = 0 GROUP BY pro_type_id, node_key)");
        return wrapper;
    }

    private void applyScope(QueryWrapper<NodeApproval> wrapper,
                            CurrentUser.Principal user, Long tenderId) {
        long roleId = user.roleId() == null ? -1L : user.roleId();
        if (roleId == NodeApprovalRoles.ROLE_CONSTRUCTION
            || roleId == NodeApprovalRoles.ROLE_SUPERVISION) {
            if (user.tenderId() == null) {
                throw new BizException("当前账号未绑定标段");
            }
            if (tenderId != null && !user.tenderId().equals(tenderId)) {
                throw new BizException("无权访问该标段");
            }
            wrapper.eq("tender_id", user.tenderId());
        } else if (roleId == NodeApprovalRoles.ROLE_ADMIN
            || roleId == NodeApprovalRoles.ROLE_OWNER) {
            if (tenderId != null) {
                wrapper.eq("tender_id", tenderId);
            }
        } else {
            throw new BizException("无权查看节点报验");
        }
    }

    private void checkTenderScope(CurrentUser.Principal user, Long tenderId) {
        if (user.roleId() != null && (user.roleId() == NodeApprovalRoles.ROLE_CONSTRUCTION
            || user.roleId() == NodeApprovalRoles.ROLE_SUPERVISION)) {
            if (user.tenderId() == null || !user.tenderId().equals(tenderId)) {
                throw new BizException("无权访问该标段");
            }
        } else if (user.roleId() == null
            || (user.roleId() != NodeApprovalRoles.ROLE_ADMIN
            && user.roleId() != NodeApprovalRoles.ROLE_OWNER)) {
            throw new BizException("无权查看节点报验");
        }
    }

    private void checkSubmitTender(CurrentUser.Principal user, ProjectType projectType) {
        if (user.tenderId() == null || !user.tenderId().equals(projectType.getTenderId())) {
            throw new BizException("只能报验本人标段下的工程量");
        }
    }

    private ProjectType requireProjectType(Long proTypeId, String nodeKey) {
        if (proTypeId == null) {
            throw new BizException("工程量标识不能为空");
        }
        if (nodeKey == null || nodeKey.isBlank()) {
            throw new BizException("施工节点 key 不能为空");
        }
        ProjectType projectType = projectTypeMapper.selectById(proTypeId);
        if (projectType == null) {
            throw new BizException("工程量不存在");
        }
        if (!ProcessItemDict.isKnown(projectType.getType())) {
            throw new BizException("工程量类型未知");
        }
        boolean allowed = ProcessItemDict.itemsOf(projectType.getType()).stream()
            .anyMatch(item -> item.key().equals(nodeKey));
        if (!allowed) {
            throw new BizException("该工程量不存在施工节点：" + nodeKey);
        }
        return projectType;
    }

    private Tender requireTender(Long tenderId) {
        Tender tender = tenderMapper.selectById(tenderId);
        if (tender == null) {
            throw new BizException("工程量所在标段不存在");
        }
        return tender;
    }

    private NodeApproval latest(Long proTypeId, String nodeKey) {
        return nodeApprovalMapper.selectOne(new QueryWrapper<NodeApproval>()
            .eq("pro_type_id", proTypeId)
            .eq("node_key", nodeKey)
            .orderByDesc("round")
            .last("LIMIT 1"));
    }

    private NodeApproval newRound(Long proTypeId, String nodeKey, Tender tender,
                                  int round, String content, CurrentUser.Principal user) {
        NodeApproval row = new NodeApproval();
        row.setProTypeId(proTypeId);
        row.setNodeKey(nodeKey);
        row.setTenderId(tender.getId());
        row.setTenderName(tender.getTenderName());
        row.setRound(round);
        row.setContent(content.trim());
        row.setStatus(NodeApprovalRoles.STATUS_PENDING);
        row.setReporterId(user.userId());
        row.setReporterName(user.username());
        row.setSubmitAt(LocalDateTime.now());
        return row;
    }

    private void insert(NodeApproval row) {
        try {
            nodeApprovalMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            throw new BizException("节点报验提交冲突，请刷新后重试");
        }
    }

    private PageResult<ListItemVo> toPage(IPage<NodeApproval> page) {
        List<NodeApproval> rows = page.getRecords();
        Map<Long, List<ImageVo>> images = imagesByEntryIds(
            rows.stream().map(NodeApproval::getId).toList());
        Map<Long, ProjectType> projectTypes = new HashMap<>();
        List<Long> projectTypeIds = rows.stream()
            .map(NodeApproval::getProTypeId)
            .distinct()
            .toList();
        if (!projectTypeIds.isEmpty()) {
            projectTypeMapper.selectBatchIds(projectTypeIds)
                .forEach(type -> projectTypes.put(type.getId(), type));
        }
        List<ListItemVo> items = new ArrayList<>();
        for (NodeApproval row : rows) {
            ProjectType projectType = projectTypes.get(row.getProTypeId());
            String label = projectType == null ? row.getNodeKey()
                : nodeLabel(projectType, row.getNodeKey());
            items.add(new ListItemVo(row.getId(), row.getProTypeId(), row.getNodeKey(), label,
                row.getStatus(), row.getRound(), row.getContent(), row.getReporterName(),
                row.getTenderId(), row.getTenderName(),
                NodeApprovalRoles.format(row.getSubmitAt()), row.getReviewerName(),
                row.getReviewComment(), NodeApprovalRoles.format(row.getReviewedAt()),
                images.getOrDefault(row.getId(), List.of())));
        }
        return new PageResult<>(items, page.getTotal());
    }

    private String nodeLabel(ProjectType projectType, String nodeKey) {
        return ProcessItemDict.itemsOf(projectType.getType()).stream()
            .filter(item -> item.key().equals(nodeKey))
            .map(ProcessItemDict.ProcessItem::label)
            .findFirst()
            .orElse(nodeKey);
    }

    private Map<Long, List<ImageVo>> imagesByEntryIds(List<Long> entryIds) {
        Map<Long, List<String>> names = fileStorage.fileNamesByBusinessIds(
            NodeApprovalAttachment.BIZ_TYPE, entryIds);
        Map<Long, List<ImageVo>> result = new HashMap<>();
        names.forEach((id, list) -> result.put(id, list.stream().map(this::imageVo).toList()));
        return result;
    }

    private ImageVo imageVo(String fileName) {
        String url = "/file/download?fileName=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8);
        return new ImageVo(fileName, url);
    }

    private void checkFiles(MultipartFile[] files) {
        if (files == null || files.length == 0) {
            return;
        }
        if (files.length > MAX_FILES) {
            throw new BizException("最多上传 9 张图片");
        }
        for (MultipartFile file : files) {
            String type = file.getContentType();
            if (type == null || !type.startsWith("image/")) {
                throw new BizException("只能上传图片文件");
            }
            if (file.getSize() > MAX_IMAGE_SIZE) {
                throw new BizException("单张图片不能超过 10 MB");
            }
        }
    }

    private void attachFiles(MultipartFile[] files, Long entryId) {
        if (files == null) {
            return;
        }
        for (MultipartFile file : files) {
            fileStorage.attach(file, NodeApprovalAttachment.BIZ_TYPE, entryId);
        }
    }

    private void validateStatus(String status) {
        if (status != null && !status.isBlank() && !NodeApprovalRoles.isStatus(status)) {
            throw new BizException("节点报验状态不合法");
        }
    }
}
