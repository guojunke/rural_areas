package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.vo.FundPaymentVo;
import org.springframework.web.multipart.MultipartFile;

public interface FundPaymentService {

  PageResult<FundPaymentVo> page(String keyword, long pageNum, long pageSize);

  void add(MultipartFile[] files);

  void delete(Long id);

  void enable(Long id);

  /** 查询当前启用的资金拨付记录；没有时返回 null。 */
  FundPaymentVo enabled();

  /** 取某条资金拨付记录对应的附件（用于查看表格内容）。 */
  FileAttachment attachmentOf(Long id);
}
