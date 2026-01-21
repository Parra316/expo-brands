package com.expobrands.controller;

import com.expobrands.dto.image.ImageGenerationRequest;
import com.expobrands.dto.image.ImageGenerationResponse;
import com.expobrands.service.FluxImageService;
import com.expobrands.service.ImageStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
@Tag(name = "Images", description = "API de generación de imágenes con Flux (Together AI)")
public class ImageController {

    private final FluxImageService fluxService;
    private final ImageStorageService storageService;

    @PostMapping("/generate")
    @Operation(summary = "Genera una imagen usando Flux AI")
    public ResponseEntity<ImageGenerationResponse> generateImage(
            @Valid @RequestBody ImageGenerationRequest request) {

        ImageGenerationResponse response = fluxService.generateImage(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/generate/async")
    @Operation(summary = "Genera una imagen de forma asíncrona")
    public Mono<ResponseEntity<ImageGenerationResponse>> generateImageAsync(
            @Valid @RequestBody ImageGenerationRequest request) {

        return fluxService.generateImageAsync(request)
                .map(ResponseEntity::ok);
    }

    @GetMapping(value = "/{brandCode}/{fileName}", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Obtiene una imagen generada")
    public ResponseEntity<byte[]> getImage(
            @PathVariable String brandCode,
            @PathVariable String fileName) {

        byte[] image = storageService.getImage(brandCode, fileName);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(image);
    }
}
