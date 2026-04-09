package com.mtroom.system.stats.service;

import com.mtroom.system.stats.mapper.StatsMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final StatsMapper statsMapper;

    public StatsService(StatsMapper statsMapper) {
        this.statsMapper = statsMapper;
    }

    public List<Map<String, Object>> roomUsage() {
        return statsMapper.roomUsage();
    }

    public List<Map<String, Object>> bookingDaily() {
        return statsMapper.bookingDaily();
    }

    public List<Map<String, Object>> bookingMonthly() {
        return statsMapper.bookingMonthly();
    }

    public List<Map<String, Object>> approvalRate() {
        return statsMapper.approvalRate();
    }

    public List<Map<String, Object>> roomFrequency() {
        return statsMapper.roomFrequency();
    }
}
