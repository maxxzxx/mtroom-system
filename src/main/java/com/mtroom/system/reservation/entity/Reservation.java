package com.mtroom.system.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("reservation")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bookingNo;
    private String topic;
    private Long applicantId;
    private String applicantName;
    private String contactPhone;
    private Long roomId;
    private LocalDate bookingDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer attendeeCount;
    private String description;
    private String status;
    private LocalDateTime checkinAt;
    private String checkinPhoto;
    private String checkinStatus;
    private LocalDateTime cancelledAt;
    private Long cancelledBy;
    private String cancelReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
