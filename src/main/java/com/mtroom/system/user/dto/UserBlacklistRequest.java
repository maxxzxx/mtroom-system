package com.mtroom.system.user.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserBlacklistRequest {

    @NotNull(message = "blacklisted不能为空")
    private Boolean blacklisted;

    private String bannedUntil;
    
    private String reason;
}
