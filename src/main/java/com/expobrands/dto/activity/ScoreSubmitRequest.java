package com.expobrands.dto.activity;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoreSubmitRequest {

    @NotNull(message = "El ID de actividad es requerido")
    private Long activityId;

    @NotBlank(message = "El ID del visitante es requerido")
    private String visitorId;

    private String visitorName; // Opcional

    @NotNull
    @Min(value = 0, message = "El puntaje no puede ser negativo")
    private Integer score;

    private Integer timeSpentSeconds;
}
