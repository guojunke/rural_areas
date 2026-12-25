package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.Milestone;
import org.apache.ibatis.annotations.Mapper;

/** 里程碑访问层。 */
@Mapper
public interface MilestoneMapper extends BaseMapper<Milestone> {
}
