package com.mtroom.system.forum.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForumPostCreateRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;
}
