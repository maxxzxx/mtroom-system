package com.mtroom.system.approval.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reservation_approval")
public class ReservationApproval {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reservationId;
    private Long approverId;
    private String decision;
    private String comment;
    private LocalDateTime createdAt;
}
