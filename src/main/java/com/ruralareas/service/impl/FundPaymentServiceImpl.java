package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.FundPayment;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.FundPaymentMapper;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.service.FundPaymentService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.vo.FundPaymentVo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FundPaymentServiceImpl implements FundPaymentService {

  /** 仅允许表格类文件。 */
  private static final Set<String> ALLOWED_EXTENSIONS = Set.of("xls", "xlsx", "csv");

  private final FundPaymentMapper fundPaymentMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public FundPaymentServiceImpl(FundPaymentMapper fundPaymentMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.fundPaymentMapper = fundPaymentMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<FundPaymentVo> page(String keyword, long pageNum, long pageSize) {
    requireView();
    QueryWrapper<FundPayment> query = new QueryWrapper<>();
    if (keyword != null && !keyword.isBlank()) {
      query.like("file_name", keyword.trim());
    }
    query.orderByDesc("gmt_create").orderByDesc("id");
    IPage<FundPayment> result = fundPaymentMapper.selectPage(new Page<>(pageNum, pageSize), query);
    List<FundPaymentVo> rows = result.getRecords().stream().map(this::toVo).toList();
    return new PageResult<>(rows, result.getTotal());
  }

  @Override
  @Transactional
  public void add(MultipartFile[] files) {
    requireWrite();
    if (files == null || files.length == 0) {
      throw new BizException("请选择要上传的表格文件");
    }
    // 先整体校验，避免部分文件已落盘后才失败。
    for (MultipartFile file : files) {
      if (file == null || file.isEmpty()) {
        throw new BizException("上传文件为空");
      }
      String originalName = file.getOriginalFilename();
      if (!isAllowedSpreadsheet(originalName)) {
        throw new BizException("仅支持上传表格文件（xls、xlsx、csv）");
      }
      String baseName = baseNameOf(originalName);
      if (baseName.length() > 255) {
        throw new BizException("文件名过长（最多 255 字符）");
      }
      if (baseName.startsWith(".") || baseName.contains("..")) {
        throw new BizException("非法的文件名");
      }
    }

    List<FileAttachment> stored = new ArrayList<>();
    List<Long> createdIds = new ArrayList<>();
    try {
      for (MultipartFile file : files) {
        FundPayment record = new FundPayment();
        record.setFileName(file.getOriginalFilename());
        record.setEnabled(0);
        fundPaymentMapper.insert(record);
        createdIds.add(record.getId());

        FileAttachment attachment = fileStorage.attach(
            file, FileAttachment.BIZ_FUND_PAYMENT, record.getId());
        stored.add(attachment);

        // 以附件落库时的清洗后文件名为准，列表展示与附件下载名保持一致。
        if (attachment.getFileName() != null && !attachment.getFileName().equals(record.getFileName())) {
          record.setFileName(attachment.getFileName());
          fundPaymentMapper.updateById(record);
        }
      }
    } catch (RuntimeException ex) {
      // 事务回滚数据库，同时清理已落盘文件，避免留下孤儿文件。
      for (FileAttachment attachment : stored) {
        fileStorage.deleteStored(attachment.getStoredPath());
      }
      throw ex;
    }

    // 表内还没有启用记录时，默认启用本次上传的第一条，保证“有且只有一条启用”。
    if (countEnabled() == 0 && !createdIds.isEmpty()) {
      enableRecord(createdIds.get(0));
    }
  }

  @Override
  @Transactional
  public void delete(Long id) {
    requireWrite();
    if (id == null) {
      throw new BizException("资金拨付记录不存在");
    }
    FundPayment record = fundPaymentMapper.selectById(id);
    if (record == null) {
      throw new BizException("资金拨付记录不存在");
    }
    boolean wasEnabled = isEnabled(record);

    QueryWrapper<FileAttachment> fileQuery = new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_FUND_PAYMENT)
        .eq("business_id", id);
    List<FileAttachment> attachments = attachmentMapper.selectList(fileQuery);
    attachmentMapper.delete(fileQuery);
    for (FileAttachment attachment : attachments) {
      fileStorage.deleteStored(attachment.getStoredPath());
    }
    // 物理删除记录本身。
    fundPaymentMapper.deleteById(id);

    // 删除的是启用记录且仍有剩余记录时，自动启用最新的一条，保持有且只有一条启用。
    if (wasEnabled) {
      FundPayment remaining = fundPaymentMapper.selectOne(new QueryWrapper<FundPayment>()
          .orderByDesc("id").last("LIMIT 1"));
      if (remaining != null) {
        enableRecord(remaining.getId());
      }
    }
  }

  @Override
  @Transactional
  public void enable(Long id) {
    requireWrite();
    if (id == null) {
      throw new BizException("资金拨付记录不存在");
    }
    FundPayment record = fundPaymentMapper.selectById(id);
    if (record == null) {
      throw new BizException("资金拨付记录不存在");
    }
    enableRecord(id);
  }

  @Override
  public FundPaymentVo enabled() {
    requireView();
    FundPayment record = fundPaymentMapper.selectOne(new QueryWrapper<FundPayment>()
        .eq("enabled", 1).orderByDesc("id").last("LIMIT 1"));
    return record == null ? null : toVo(record);
  }

  @Override
  public FileAttachment attachmentOf(Long id) {
    requireView();
    if (id == null) {
      throw new BizException("资金拨付记录不存在");
    }
    FundPayment record = fundPaymentMapper.selectById(id);
    if (record == null) {
      throw new BizException("资金拨付记录不存在");
    }
    FileAttachment attachment = attachmentMapper.selectOne(new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_FUND_PAYMENT)
        .eq("business_id", id)
        .orderByDesc("id").last("LIMIT 1"));
    if (attachment == null) {
      throw new BizException("附件不存在");
    }
    return attachment;
  }

  /** 事务内执行：先全部停用，再把目标记录置为启用，确保全表最多只有一条启用。 */
  private void enableRecord(Long id) {
    FundPayment disable = new FundPayment();
    disable.setEnabled(0);
    fundPaymentMapper.update(disable, new UpdateWrapper<FundPayment>()
        .eq("enabled", 1).ne("id", id));
    FundPayment target = new FundPayment();
    target.setId(id);
    target.setEnabled(1);
    fundPaymentMapper.updateById(target);
  }

  private long countEnabled() {
    return fundPaymentMapper.selectCount(new QueryWrapper<FundPayment>().eq("enabled", 1));
  }

  private boolean isEnabled(FundPayment record) {
    return record.getEnabled() != null && record.getEnabled() == 1;
  }

  private boolean isAllowedSpreadsheet(String fileName) {
    if (fileName == null || fileName.isBlank()) {
      return false;
    }
    String name = baseNameOf(fileName);
    int dot = name.lastIndexOf('.');
    if (dot < 0 || dot == name.length() - 1) {
      return false;
    }
    String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
    return ALLOWED_EXTENSIONS.contains(ext);
  }

  /** 去掉浏览器可能带上的路径前缀，只保留文件名本身。 */
  private String baseNameOf(String fileName) {
    if (fileName == null) {
      return "";
    }
    String name = fileName.replace('\\', '/');
    int slash = name.lastIndexOf('/');
    return slash >= 0 ? name.substring(slash + 1) : name;
  }

  private FundPaymentVo toVo(FundPayment row) {
    return new FundPaymentVo(row.getId(), row.getFileName(), isEnabled(row), row.getGmtCreate());
  }

  private void requireWrite() {
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null) {
      throw new BizException("登录状态已失效，请重新登录");
    }
    if (!principal.canWrite()) {
      throw new BizException("当前角色只有查看权限，无法操作资金拨付");
    }
  }

  private void requireView() {
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null) {
      throw new BizException("登录状态已失效，请重新登录");
    }
    if (!principal.canViewAll()) {
      throw new BizException("当前角色无权查看资金拨付");
    }
  }
}
