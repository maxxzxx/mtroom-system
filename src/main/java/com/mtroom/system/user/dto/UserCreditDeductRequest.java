package com.mtroom.system.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserCreditDeductRequest {

    @NotNull
    private Integer points;

    @NotBlank
    private String reasonType;

    private String reasonDetail;
}
