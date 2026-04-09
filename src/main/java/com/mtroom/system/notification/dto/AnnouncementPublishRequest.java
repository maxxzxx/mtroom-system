package com.mtroom.system.notification.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AnnouncementPublishRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;
}
