package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.PolicyDocument;
import org.apache.ibatis.annotations.Mapper;

/**
 * 规范政策文件访问层：全局数据，查询条件在 service 中用 QueryWrapper 拼装。
 */
@Mapper
public interface PolicyDocumentMapper extends BaseMapper<PolicyDocument> {
}
