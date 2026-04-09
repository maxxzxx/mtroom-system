package com.mtroom.system.room.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.CheckinCodeUtil;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.room.dto.RoomCreateRequest;
import com.mtroom.system.room.entity.MeetingRoom;
import com.mtroom.system.room.mapper.MeetingRoomMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RoomService {

    private final MeetingRoomMapper meetingRoomMapper;

    public RoomService(MeetingRoomMapper meetingRoomMapper) {
        this.meetingRoomMapper = meetingRoomMapper;
    }

    public Page<MeetingRoom> page(Integer pageNum, Integer pageSize, String status, String keyword) {
        LambdaQueryWrapper<MeetingRoom> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            qw.eq(MeetingRoom::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(MeetingRoom::getRoomCode, keyword).or().like(MeetingRoom::getRoomName, keyword));
        }
        qw.orderByDesc(MeetingRoom::getCreatedAt);
        return meetingRoomMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public MeetingRoom getById(Long id) {
        MeetingRoom room = meetingRoomMapper.selectById(id);
        if (room == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "会议室不存在");
        }
        return room;
    }

    public Long create(RoomCreateRequest req) {
        MeetingRoom exists = meetingRoomMapper.selectOne(new LambdaQueryWrapper<MeetingRoom>()
                .eq(MeetingRoom::getRoomCode, req.getRoomCode()));
        if (exists != null) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "会议室编号已存在");
        }
        MeetingRoom room = new MeetingRoom();
        room.setRoomCode(req.getRoomCode());
        room.setRoomName(req.getRoomName());
        room.setBuilding(req.getBuilding());
        room.setRoomNo(req.getRoomNo());
        room.setCapacity(req.getCapacity());
        room.setImageUrl(req.getImageUrl());
        room.setStatus(req.getStatus() == null ? "AVAILABLE" : req.getStatus());
        room.setRemark(req.getRemark());
        meetingRoomMapper.insert(room);
        return room.getId();
    }

    public void update(Long id, RoomCreateRequest req) {
        MeetingRoom room = getById(id);
        room.setRoomName(req.getRoomName());
        room.setBuilding(req.getBuilding());
        room.setRoomNo(req.getRoomNo());
        room.setCapacity(req.getCapacity());
        room.setImageUrl(req.getImageUrl());
        room.setStatus(req.getStatus() == null ? room.getStatus() : req.getStatus());
        room.setRemark(req.getRemark());
        meetingRoomMapper.updateById(room);
    }

    public void updateStatus(Long id, String status) {
        MeetingRoom room = getById(id);
        room.setStatus(status);
        meetingRoomMapper.updateById(room);
    }

    public void delete(Long id) {
        getById(id);
        meetingRoomMapper.deleteById(id);
    }

    public Map<String, Object> getCheckinCodes() {
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        LocalDateTime expireAt = now.plusMinutes(1);
        
        // 生成统一的签到码
        String checkinCode = CheckinCodeUtil.generate(now);
        
        // 获取所有可用房间
        List<MeetingRoom> rooms = meetingRoomMapper.selectList(new LambdaQueryWrapper<MeetingRoom>()
                .eq(MeetingRoom::getStatus, "AVAILABLE")
                .orderByAsc(MeetingRoom::getBuilding)
                .orderByAsc(MeetingRoom::getRoomNo));
        
        List<Map<String, Object>> roomList = rooms.stream().map(room -> {
            Map<String, Object> item = new HashMap<>();
            item.put("roomId", room.getId());
            item.put("roomCode", room.getRoomCode());
            item.put("roomName", room.getRoomName());
            item.put("building", room.getBuilding());
            item.put("roomNo", room.getRoomNo());
            return item;
        }).collect(Collectors.toList());
        
        Map<String, Object> result = new HashMap<>();
        result.put("checkinCode", checkinCode);
        result.put("expireAt", expireAt);
        result.put("rooms", roomList);
        return result;
    }
}
