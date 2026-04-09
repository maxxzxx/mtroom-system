package com.mtroom.system.roomrepair.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoomRepairHandleRequest {

    @NotBlank
    private String status;

    private String handleRemark;
}