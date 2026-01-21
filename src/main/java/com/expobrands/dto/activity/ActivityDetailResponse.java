package com.expobrands.dto.activity;

import com.expobrands.domain.enums.ActivityType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityDetailResponse {
    private Long id;
    private String title;
    private String description;
    private ActivityType type;
    private String config; // JSON con configuración específica
    private Integer points;
    private Integer timeLimitSeconds;
}
