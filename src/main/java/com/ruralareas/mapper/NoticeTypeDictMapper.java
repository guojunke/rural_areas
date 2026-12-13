package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.NoticeTypeDict;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通知单类型字典访问层，供 /api/notice/getAllNoticeType 返回字符串数组。
 */
@Mapper
public interface NoticeTypeDictMapper extends BaseMapper<NoticeTypeDict> {
}
