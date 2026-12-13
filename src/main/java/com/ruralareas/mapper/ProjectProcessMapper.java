package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.ProjectProcess;
import org.apache.ibatis.annotations.Mapper;

/**
 * 进度明细访问层。
 *
 * <p>保存进度时按 (proTypeId, itemKey) 判存在：存在 update、不存在 insert，
 * 依赖唯一键 uk_protype_item，不使用逻辑删除（表内无 is_deleted 列）。
 */
@Mapper
public interface ProjectProcessMapper extends BaseMapper<ProjectProcess> {
}
