package com.expobrands.dto.image;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageGenerationRequest {

    @NotBlank(message = "El prompt es requerido")
    @Size(min = 10, max = 500, message = "El prompt debe tener entre 10 y 500 caracteres")
    private String prompt;

    @NotBlank(message = "El código de marca es requerido")
    private String brandCode;

    private String style; // optional: realistic, cartoon, artistic
}
