package com.expobrands.dto.image;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageGenerationResponse {

    private String imageUrl;
    private String prompt;
    private boolean success;
    private String errorMessage;
}
