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
