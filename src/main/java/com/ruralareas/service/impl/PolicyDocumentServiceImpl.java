package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.PolicyDocumentAddRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.PolicyDocument;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.PolicyDocumentMapper;
import com.ruralareas.service.PolicyDocumentService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.vo.PolicyDocumentVo;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PolicyDocumentServiceImpl implements PolicyDocumentService {

  /** 规范政策文件类型：上传时按此区分，与前端下拉保持一致。 */
  private static final Set<String> TYPES = Set.of("标段规范", "政策");

  private final PolicyDocumentMapper policyDocumentMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public PolicyDocumentServiceImpl(PolicyDocumentMapper policyDocumentMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.policyDocumentMapper = policyDocumentMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<PolicyDocumentVo> page(String type, String keyword, long pageNum, long pageSize) {
    QueryWrapper<PolicyDocument> query = new QueryWrapper<>();
    if (type != null && !type.isBlank()) {
      query.eq("type", type.trim());
    }
    if (keyword != null && !keyword.isBlank()) {
      query.like("file_name", keyword.trim());
    }
    query.orderByDesc("gmt_create");

    IPage<PolicyDocument> result = policyDocumentMapper.selectPage(new Page<>(pageNum, pageSize), query);
    List<PolicyDocumentVo> rows = result.getRecords().stream().map(row -> {
      PolicyDocumentVo vo = new PolicyDocumentVo();
      vo.setId(row.getId());
      vo.setFileName(row.getFileName());
      vo.setType(row.getType());
      vo.setGmtCreate(row.getGmtCreate());
      return vo;
    }).toList();
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_POLICY_DOCUMENT, rows.stream().map(PolicyDocumentVo::getId).toList());
    rows.forEach(row -> row.setFileNameList(files.getOrDefault(row.getId(), List.of())));
    return new PageResult<>(rows, result.getTotal());
  }

  @Override
  @Transactional
  public void add(PolicyDocumentAddRequest request, MultipartFile[] files) {
    if (files == null || files.length == 0) {
      throw new BizException("请选择要上传的附件");
    }
    if (!TYPES.contains(request.type())) {
      throw new BizException("文件类型不合法");
    }
    PolicyDocument document = new PolicyDocument();
    document.setFileName(request.fileName());
    document.setType(request.type());
    policyDocumentMapper.insert(document);
    for (MultipartFile file : files) {
      fileStorage.attach(file, FileAttachment.BIZ_POLICY_DOCUMENT, document.getId());
    }
  }

  @Override
  @Transactional
  public void delete(Long id) {
    PolicyDocument document = policyDocumentMapper.selectById(id);
    if (document == null) {
      throw new BizException("文件记录不存在");
    }
    QueryWrapper<FileAttachment> fileQuery = new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_POLICY_DOCUMENT).eq("business_id", id);
    List<FileAttachment> attachments = attachmentMapper.selectList(fileQuery);
    attachmentMapper.delete(fileQuery);
    attachments.forEach(attachment -> fileStorage.deleteStored(attachment.getStoredPath()));
    policyDocumentMapper.deleteById(id);
  }
}
