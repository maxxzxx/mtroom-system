package com.mtroom.system.roomrepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RoomRepairCreateRequest {

    @NotNull
    private Long roomId;

    @NotBlank
    private String issueType;

    @NotBlank
    private String description;
}