package com.mtroom.system.ai.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AiReservationConfirmRequest {
    @NotBlank
    private String topic;

    @NotBlank
    private String contactPhone;

    @NotNull
    private Long roomId;

    @NotNull
    private LocalDate bookingDate;

    @NotNull
    private LocalTime startTime;

    @NotNull
    private LocalTime endTime;

    @NotNull
    @Min(1)
    private Integer attendeeCount;

    private String description;
}
