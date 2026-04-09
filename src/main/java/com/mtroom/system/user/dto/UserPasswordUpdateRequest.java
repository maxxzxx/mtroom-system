package com.mtroom.system.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserPasswordUpdateRequest {
    @NotBlank
    private String oldPassword;
    @NotBlank
    private String newPassword;
}
