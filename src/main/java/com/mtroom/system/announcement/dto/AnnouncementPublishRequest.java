package com.mtroom.system.announcement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AnnouncementPublishRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 80, message = "标题不能超过80字")
    private String title;

    @NotBlank(message = "简述不能为空")
    @Size(max = 200, message = "简述不能超过200字")
    private String summary;

    @NotBlank(message = "内容不能为空")
    @Size(max = 500, message = "内容不能超过500字")
    private String content;
}
