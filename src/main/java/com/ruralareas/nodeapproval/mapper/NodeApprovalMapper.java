package com.ruralareas.nodeapproval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.nodeapproval.entity.NodeApproval;
import org.apache.ibatis.annotations.Mapper;

/**
 * 节点报验表访问。
 */
@Mapper
public interface NodeApprovalMapper extends BaseMapper<NodeApproval> {
}
