package com.mtroom.system.room.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoomStatusRequest {
    @NotBlank
    private String status;
}
