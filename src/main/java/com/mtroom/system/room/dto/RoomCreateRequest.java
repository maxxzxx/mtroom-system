package com.mtroom.system.room.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RoomCreateRequest {
    @NotBlank
    private String roomCode;
    @NotBlank
    private String roomName;
    @NotBlank
    private String building;
    @NotBlank
    private String roomNo;
    @NotNull
    @Min(1)
    private Integer capacity;
    private String imageUrl;
    private String status;
    private String remark;
}
