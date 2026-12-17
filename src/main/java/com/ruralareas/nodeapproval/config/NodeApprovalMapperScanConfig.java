package com.ruralareas.nodeapproval.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * 节点报验模块 Mapper 扫描。
 */
@Configuration
@MapperScan("com.ruralareas.nodeapproval.mapper")
public class NodeApprovalMapperScanConfig {
}
