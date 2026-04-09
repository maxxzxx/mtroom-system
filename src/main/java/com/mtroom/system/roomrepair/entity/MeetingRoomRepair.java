package com.mtroom.system.roomrepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("meeting_room_repair")
public class MeetingRoomRepair {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long roomId;
    private String roomName;
    private Long reporterId;
    private String reporterName;
    private String contactPhone;
    private String issueType;
    private String description;
    private String status;
    private Long handledBy;
    private String handledByName;
    private String handleRemark;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}