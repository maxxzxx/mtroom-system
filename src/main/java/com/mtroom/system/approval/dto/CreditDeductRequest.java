package com.mtroom.system.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreditDeductRequest {

    @NotNull
    private Long reservationId;

    @NotNull
    private Integer points;

    @NotBlank
    private String reasonType;

    private String reasonDetail;
}
