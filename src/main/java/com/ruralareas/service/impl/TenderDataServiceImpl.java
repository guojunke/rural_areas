package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.TenderDataAddRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Tender;
import com.ruralareas.entity.TenderData;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.TenderDataMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.service.TenderDataService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.TenderDataVo;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TenderDataServiceImpl implements TenderDataService {

  private static final Set<String> TYPES = Set.of("开工资料", "过程资料", "竣工资料", "付款资料", "验收资料");

  private final TenderDataMapper tenderDataMapper;
  private final TenderMapper tenderMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public TenderDataServiceImpl(TenderDataMapper tenderDataMapper, TenderMapper tenderMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.tenderDataMapper = tenderDataMapper;
    this.tenderMapper = tenderMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<TenderDataVo> page(LocalDate date, Long projectId, Long tenderId, String type,
      long pageNum, long pageSize) {
    ScopeFilter.Scope scope = ScopeFilter.resolve(projectId, tenderId);
    IPage<TenderDataVo> page = tenderDataMapper.selectTenderDataPage(
        new Page<>(pageNum, pageSize), scope.projectId(), scope.tenderId(), type, date);
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_TENDER_DATA, page.getRecords().stream().map(TenderDataVo::getId).toList());
    page.getRecords().forEach(row -> row.setFileNameList(files.getOrDefault(row.getId(), List.of())));
    return new PageResult<>(page.getRecords(), page.getTotal());
  }

  @Override
  @Transactional
  public void add(TenderDataAddRequest request, MultipartFile[] files) {
    if (files == null || files.length == 0) {
      throw new BizException("请选择要上传的文件");
    }
    ScopeFilter.checkProjectId(request.projectId());
    ScopeFilter.checkTenderId(request.tenderId());
    if (!TYPES.contains(request.type())) {
      throw new BizException("资料类型不合法");
    }
    Tender tender = tenderMapper.selectById(request.tenderId());
    if (tender == null || !request.projectId().equals(tender.getProjectId())) {
      throw new BizException("标段不属于所选项目区");
    }
    TenderData data = new TenderData();
    data.setTitle(request.title());
    data.setProjectId(request.projectId());
    data.setTenderId(request.tenderId());
    data.setType(request.type());
    data.setRemark(request.remark());
    tenderDataMapper.insert(data);
    for (MultipartFile file : files) {
      fileStorage.attach(file, FileAttachment.BIZ_TENDER_DATA, data.getId());
    }
  }

  @Override
  @Transactional
  public void delete(Long id) {
    TenderData data = tenderDataMapper.selectById(id);
    if (data == null) {
      throw new BizException("标段资料不存在");
    }
    ScopeFilter.checkProjectId(data.getProjectId());
    ScopeFilter.checkTenderId(data.getTenderId());
    List<FileAttachment> attachments = attachmentMapper.selectList(new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_TENDER_DATA).eq("business_id", id));
    tenderDataMapper.deleteById(id);
    attachmentMapper.delete(new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_TENDER_DATA).eq("business_id", id));
    attachments.forEach(attachment -> fileStorage.deleteStored(attachment.getStoredPath()));
  }
}
