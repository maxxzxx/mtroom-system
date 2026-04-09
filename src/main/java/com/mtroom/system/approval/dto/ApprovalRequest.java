package com.mtroom.system.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApprovalRequest {
    @NotNull
    private Long reservationId;
    @NotBlank
    private String decision;
    private String comment;
}
