package com.mtroom.system.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mtroom.system.ai.entity.AiConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AiConfigMapper extends BaseMapper<AiConfig> {
    @Select("SELECT config_value FROM ai_config WHERE config_key = #{configKey}")
    String getConfigValue(String configKey);
}
