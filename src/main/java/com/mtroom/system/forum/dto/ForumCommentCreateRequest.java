package com.mtroom.system.forum.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForumCommentCreateRequest {

    private Long parentCommentId;

    @NotBlank
    private String content;
}
