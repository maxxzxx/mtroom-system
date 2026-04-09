package com.mtroom.system.log.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mtroom.system.log.entity.LoginLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LoginLogMapper extends BaseMapper<LoginLog> {
}
