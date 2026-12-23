package com.ruralareas.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruralareas.common.BizException;
import com.ruralareas.config.RuralProperties;
import com.ruralareas.entity.FundPayment;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.FundPaymentMapper;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.support.FileStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.multipart.MultipartFile;

/**
 * 资金拨付核心规则：仅表格可上传；启用需互斥（全表只有一条启用）；
 * 删除启用记录后自动启用剩余最新一条；非超管/业主不可写。
 */
class FundPaymentServiceImplTest {

  private FundPaymentMapper fundPaymentMapper;
  private FileAttachmentMapper attachmentMapper;
  private FundPaymentServiceImpl service;

  @BeforeEach
  void setUp() {
    fundPaymentMapper = mock(FundPaymentMapper.class);
    attachmentMapper = mock(FileAttachmentMapper.class);
    service = new FundPaymentServiceImpl(
        fundPaymentMapper, attachmentMapper,
        new FileStorage(new RuralProperties(), mock(FileAttachmentMapper.class)));
    CurrentUser.set(new CurrentUser.Principal(10L, "tester", 1L, null, null));
  }

  @AfterEach
  void tearDown() {
    CurrentUser.clear();
  }

  @Test
  void addRejectsNonSpreadsheetFile() {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("说明.pdf");

    BizException error = assertThrows(BizException.class,
        () -> service.add(new MultipartFile[] {file}));
    assertTrue(error.getMessage().contains("表格"));
    verify(fundPaymentMapper, never()).insert(any(FundPayment.class));
  }

  @Test
  void enableDisablesOthersThenEnablesTarget() {
    FundPayment record = new FundPayment();
    record.setId(2L);
    record.setEnabled(0);
    when(fundPaymentMapper.selectById(2L)).thenReturn(record);

    service.enable(2L);

    ArgumentCaptor<FundPayment> disabled = ArgumentCaptor.forClass(FundPayment.class);
    verify(fundPaymentMapper).update(disabled.capture(), any());
    assertTrue(disabled.getValue().getEnabled() == 0);

    ArgumentCaptor<FundPayment> enabled = ArgumentCaptor.forClass(FundPayment.class);
    verify(fundPaymentMapper).updateById(enabled.capture());
    assertTrue(enabled.getValue().getId() == 2L);
    assertTrue(enabled.getValue().getEnabled() == 1);
  }

  @Test
  void deleteEnabledRecordEnablesLatestRemaining() {
    FundPayment record = new FundPayment();
    record.setId(1L);
    record.setEnabled(1);
    when(fundPaymentMapper.selectById(1L)).thenReturn(record);
    when(attachmentMapper.selectList(any())).thenReturn(java.util.List.of());
    FundPayment remaining = new FundPayment();
    remaining.setId(9L);
    remaining.setEnabled(0);
    when(fundPaymentMapper.selectOne(any())).thenReturn(remaining);

    service.delete(1L);

    verify(fundPaymentMapper).deleteById(1L);
    ArgumentCaptor<FundPayment> enabled = ArgumentCaptor.forClass(FundPayment.class);
    verify(fundPaymentMapper).updateById(enabled.capture());
    assertTrue(enabled.getValue().getId() == 9L);
    assertTrue(enabled.getValue().getEnabled() == 1);
  }

  @Test
  void contractorCannotEnableOrDelete() {
    CurrentUser.set(new CurrentUser.Principal(20L, "contractor", 3L, null, 5L));

    assertThrows(BizException.class, () -> service.enable(1L));
    assertThrows(BizException.class, () -> service.delete(1L));
  }
}
