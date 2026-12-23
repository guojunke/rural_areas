package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.MeetingMinutes;
import org.apache.ibatis.annotations.Mapper;

/** 会议纪要访问层。 */
@Mapper
public interface MeetingMinutesMapper extends BaseMapper<MeetingMinutes> {
}
