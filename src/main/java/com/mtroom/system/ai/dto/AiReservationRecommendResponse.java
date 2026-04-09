package com.mtroom.system.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiReservationRecommendResponse {
    private String message;
    private List<OptionItem> options;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OptionItem {
        private Long roomId;
        private String roomCode;
        private String roomName;
        private String building;
        private String roomNo;
        private Integer capacity;
        private String imageUrl;
    }
}
