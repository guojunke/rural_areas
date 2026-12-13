package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.FileAttachment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 附件访问层。列表接口的 fileNameList 由本表按 (businessType, businessId) 批量补齐。
 */
@Mapper
public interface FileAttachmentMapper extends BaseMapper<FileAttachment> {
}
