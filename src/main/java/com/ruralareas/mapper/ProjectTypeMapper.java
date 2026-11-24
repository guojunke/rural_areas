package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.ProjectType;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工程量访问层。
 *
 * <p>描述列在本系统是 description（pc 用保留字 desc），实体字段同名，无需额外注解。
 */
@Mapper
public interface ProjectTypeMapper extends BaseMapper<ProjectType> {
}
