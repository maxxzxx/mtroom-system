package com.mtroom.system.stats.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StatsMapper {

    @Select("SELECT * FROM v_room_usage_stats")
    List<Map<String, Object>> roomUsage();

    @Select("SELECT * FROM v_booking_daily_stats")
    List<Map<String, Object>> bookingDaily();

    @Select("SELECT * FROM v_booking_monthly_stats")
    List<Map<String, Object>> bookingMonthly();

    @Select("SELECT * FROM v_approval_rate")
    List<Map<String, Object>> approvalRate();

    @Select("SELECT * FROM v_room_booking_frequency")
    List<Map<String, Object>> roomFrequency();
}
