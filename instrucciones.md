## 1. Reemplazar archivos
Reemplaza estos archivos en tu proyecto:
Archivo                     Ubicación
FluxImageService.java       src/main/java/com/expobrands/service/
ImageController.java        src/main/java/com/expobrands/controller/
application.yml             src/main/resources/

## 2. Eliminar archivos de Gemini (ya no se usan)
Elimina estos archivos:

src/main/java/com/expobrands/service/GeminiImageService.java
src/main/java/com/expobrands/config/GeminiConfig.java

## codigo FluxImageService.java:

package com.expobrands.service;

import com.expobrands.dto.image.ImageGenerationRequest;
import com.expobrands.dto.image.ImageGenerationResponse;
import com.expobrands.exception.ImageGenerationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class FluxImageService {

    @Value("${together.api.key}")
    private String apiKey;

    @Value("${together.api.base-url}")
    private String baseUrl;

    @Value("${together.api.model}")
    private String model;

    @Value("${together.api.timeout}")
    private int timeout;

    private final ImageStorageService storageService;

    public FluxImageService(ImageStorageService storageService) {
        this.storageService = storageService;
    }

    /**
     * Genera una imagen usando Together AI con Flux
     */
    public ImageGenerationResponse generateImage(ImageGenerationRequest request) {
        log.info("API Key configurada: {}",
                apiKey != null ? "Sí (" + apiKey.substring(0, 10) + "...)" : "NO");
        log.info("Generando imagen con Flux para prompt: {}", request.getPrompt());

        try {
            Map<String, Object> response = callFluxApi(request.getPrompt())
                    .block(Duration.ofMillis(timeout));

            log.info("Respuesta recibida de Flux");
            String base64Image = extractImageFromResponse(response);
            String imageUrl = storageService.saveImage(base64Image, request.getBrandCode());

            return ImageGenerationResponse.builder()
                    .imageUrl(imageUrl)
                    .prompt(request.getPrompt())
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Error generando imagen: {}", e.getMessage(), e);
            throw new ImageGenerationException("No se pudo generar la imagen: " + e.getMessage(), e);
        }
    }

    /**
     * Genera imagen de forma asíncrona
     */
    public Mono<ImageGenerationResponse> generateImageAsync(ImageGenerationRequest request) {
        return callFluxApi(request.getPrompt())
                .map(response -> {
                    String base64Image = extractImageFromResponse(response);
                    String imageUrl = storageService.saveImage(base64Image, request.getBrandCode());
                    return ImageGenerationResponse.builder()
                            .imageUrl(imageUrl)
                            .prompt(request.getPrompt())
                            .success(true)
                            .build();
                })
                .onErrorResume(e -> {
                    log.error("Error async generando imagen: {}", e.getMessage());
                    return Mono.just(ImageGenerationResponse.builder()
                            .success(false)
                            .errorMessage(e.getMessage())
                            .build());
                });
    }

    private Mono<Map> callFluxApi(String prompt) {
        // Formato para Together AI - Flux
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "prompt", prompt,
                "width", 1024,
                "height", 1024,
                "steps", 4,  // Flux schnell es rápido con pocos steps
                "n", 1,
                "response_format", "b64_json"
        );

        log.info("Llamando a Together AI con modelo: {}", model);

        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build()
                .post()
                .uri("/v1/images/generations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .doOnNext(response -> log.info("Respuesta recibida correctamente"))
                .doOnError(WebClientResponseException.class, e ->
                        log.error("Error Flux [{}]: {}", e.getStatusCode(), e.getResponseBodyAsString()))
                .doOnError(e -> log.error("Error detallado: {}", e.getMessage()));
    }

    @SuppressWarnings("unchecked")
    private String extractImageFromResponse(Map<String, Object> response) {
        try {
            log.info("Procesando respuesta...");

            // Formato de respuesta Together AI: data[].b64_json
            if (response.containsKey("data")) {
                List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
                if (!data.isEmpty()) {
                    Map<String, Object> firstImage = data.get(0);
                    if (firstImage.containsKey("b64_json")) {
                        log.info("Imagen extraída correctamente");
                        return (String) firstImage.get("b64_json");
                    }
                }
            }

            log.error("Respuesta sin imagen: {}", response);
            throw new ImageGenerationException("No se encontró imagen en la respuesta");
        } catch (ClassCastException e) {
            log.error("Error de estructura en respuesta: {}", e.getMessage());
            throw new ImageGenerationException("Error procesando respuesta: " + e.getMessage(), e);
        }
    }
}


## codigo ImageController.java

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

## codigo application.yml 

server:
  port: 8080

spring:
  application:
    name: expo-brands-api
  
  # Base de datos - H2 para desarrollo
  datasource:
    url: jdbc:h2:mem:expodb
    driver-class-name: org.h2.Driver
    username: sa
    password: 
  
  h2:
    console:
      enabled: true
      path: /h2-console
  
  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: true
    properties:
      hibernate:
        format_sql: true

# Configuración de Together AI con Flux
together:
  api:
    key: TU_TOGETHER_API_KEY_AQUI
    base-url: https://api.together.xyz
    model: black-forest-labs/FLUX.1-schnell-Free
    timeout: 60000

# Configuración de almacenamiento de imágenes
storage:
  type: local
  local:
    path: ./uploads/images
  max-size-mb: 10

# Logging
logging:
  level:
    com.expobrands: DEBUG
    org.springframework.web: INFO

# OpenAPI/Swagger
springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
    enabled: true