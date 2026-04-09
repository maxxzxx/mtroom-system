package com.mtroom.system.reservation.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CheckinRequest {
    @NotBlank
    private String checkinCode;
}
