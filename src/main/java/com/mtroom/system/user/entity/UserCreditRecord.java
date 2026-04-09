package com.mtroom.system.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_credit_record")
public class UserCreditRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long reservationId;
    private Long operatorId;
    private Integer scoreChange;
    private Integer scoreBefore;
    private Integer scoreAfter;
    private String reasonType;
    private String reasonDetail;
    private LocalDateTime createdAt;
}
