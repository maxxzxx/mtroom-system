package com.mtroom.system.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mtroom.system.ai.dto.AiReservationConfirmRequest;
import com.mtroom.system.ai.dto.AiReservationRecommendRequest;
import com.mtroom.system.ai.dto.AiReservationRecommendResponse;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.reservation.dto.ReservationCreateRequest;
import com.mtroom.system.reservation.mapper.ReservationMapper;
import com.mtroom.system.reservation.service.ReservationService;
import com.mtroom.system.room.entity.MeetingRoom;
import com.mtroom.system.room.mapper.MeetingRoomMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AiReservationService {

    private final MeetingRoomMapper meetingRoomMapper;
    private final ReservationMapper reservationMapper;
    private final ReservationService reservationService;

    public AiReservationService(MeetingRoomMapper meetingRoomMapper,
                                ReservationMapper reservationMapper,
                                ReservationService reservationService) {
        this.meetingRoomMapper = meetingRoomMapper;
        this.reservationMapper = reservationMapper;
        this.reservationService = reservationService;
    }

    public AiReservationRecommendResponse recommend(AiReservationRecommendRequest req) {
        validateTime(req.getStartTime().toString(), req.getEndTime().toString(), req.getStartTime().isBefore(req.getEndTime()));

        LambdaQueryWrapper<MeetingRoom> qw = new LambdaQueryWrapper<MeetingRoom>()
                .eq(MeetingRoom::getStatus, "AVAILABLE")
                .ge(MeetingRoom::getCapacity, req.getAttendeeCount())
                .orderByAsc(MeetingRoom::getCapacity)
                .orderByAsc(MeetingRoom::getBuilding)
                .orderByAsc(MeetingRoom::getRoomNo);

        if (req.getBuilding() != null && !req.getBuilding().isBlank()) {
            qw.like(MeetingRoom::getBuilding, req.getBuilding().trim());
        }

        List<MeetingRoom> rooms = meetingRoomMapper.selectList(qw);
        List<AiReservationRecommendResponse.OptionItem> options = new ArrayList<>();

        for (MeetingRoom room : rooms) {
            Integer conflict = reservationMapper.countConflict(
                    room.getId(),
                    req.getBookingDate().toString(),
                    req.getStartTime().toString(),
                    req.getEndTime().toString()
            );
            if (conflict != null && conflict > 0) {
                continue;
            }
            options.add(AiReservationRecommendResponse.OptionItem.builder()
                    .roomId(room.getId())
                    .roomCode(room.getRoomCode())
                    .roomName(room.getRoomName())
                    .building(room.getBuilding())
                    .roomNo(room.getRoomNo())
                    .capacity(room.getCapacity())
                    .imageUrl(room.getImageUrl())
                    .build());

            if (options.size() >= 3) {
                break;
            }
        }

        String message = options.isEmpty()
                ? "该时段暂无可用会议室，请调整时间或人数后重试"
                : "已为您找到可预约会议室，请选择后确认预约";

        return AiReservationRecommendResponse.builder()
                .message(message)
                .options(options)
                .build();
    }

    public Long confirm(String username, AiReservationConfirmRequest req) {
        if (!req.getStartTime().isBefore(req.getEndTime())) {
            throw new BizException(ErrorCode.TIME_INVALID.getCode(), ErrorCode.TIME_INVALID.getMessage());
        }

        ReservationCreateRequest createRequest = new ReservationCreateRequest();
        createRequest.setTopic(req.getTopic());
        createRequest.setContactPhone(req.getContactPhone());
        createRequest.setRoomId(req.getRoomId());
        createRequest.setBookingDate(req.getBookingDate());
        createRequest.setStartTime(req.getStartTime());
        createRequest.setEndTime(req.getEndTime());
        createRequest.setAttendeeCount(req.getAttendeeCount());
        createRequest.setDescription(req.getDescription());
        return reservationService.create(username, createRequest);
    }

    private void validateTime(String startTime, String endTime, boolean valid) {
        if (!valid) {
            throw new BizException(ErrorCode.TIME_INVALID.getCode(),
                    "开始时间必须早于结束时间: " + startTime + " ~ " + endTime);
        }
    }
}
