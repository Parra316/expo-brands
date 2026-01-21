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
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class GeminiImageService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.base-url}")
    private String baseUrl;

    @Value("${gemini.api.model}")
    private String model;

    @Value("${gemini.api.timeout}")
    private int timeout;

    private final ImageStorageService storageService;

    public GeminiImageService(ImageStorageService storageService) {
        this.storageService = storageService;
    }

    /**
     * Genera una imagen usando Google Gemini (Imagen)
     */
    public ImageGenerationResponse generateImage(ImageGenerationRequest request) {
        log.info("API Key configurada: {}",
                apiKey != null ? "Sí (" + apiKey.substring(0, Math.min(10, apiKey.length())) + "...)" : "NO");
        log.info("Generando imagen con Gemini para prompt: {}", request.getPrompt());

        try {
            Map<String, Object> response = callGeminiApi(request.getPrompt())
                    .block(Duration.ofMillis(timeout));

            log.info("Respuesta recibida de Gemini");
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
        return callGeminiApi(request.getPrompt())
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

    private Mono<Map> callGeminiApi(String prompt) {
        // Formato para Gemini generateContent API (modelos con capacidad de imagen)
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                ),
                "generationConfig", Map.of(
                        "responseModalities", List.of("TEXT", "IMAGE")
                )
        );

        String uri = "/v1beta/models/" + model + ":generateContent";

        log.info("Llamando a Gemini API con modelo: {}", model);

        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("x-goog-api-key", apiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build()
                .post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .doOnNext(response -> log.info("Respuesta recibida correctamente de Gemini"))
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(10))
                        .maxBackoff(Duration.ofSeconds(60))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(signal -> log.warn("Reintentando llamada a Gemini (intento {}), error: {}",
                                signal.totalRetries() + 1, signal.failure().getMessage())))
                .doOnError(WebClientResponseException.class, e ->
                        log.error("Error Gemini [{}]: {}", e.getStatusCode(), e.getResponseBodyAsString()))
                .doOnError(e -> log.error("Error detallado: {}", e.getMessage()));
    }

    private boolean isRetryableError(Throwable throwable) {
        if (throwable instanceof WebClientResponseException e) {
            int status = e.getStatusCode().value();
            // Reintentar en 429 (rate limit) y 5xx (errores de servidor)
            return status == 429 || status >= 500;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private String extractImageFromResponse(Map<String, Object> response) {
        try {
            log.info("Procesando respuesta de Gemini...");

            // Formato de respuesta Gemini generateContent: candidates[].content.parts[].inline_data.data
            if (response.containsKey("candidates")) {
                List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
                if (!candidates.isEmpty()) {
                    Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
                    if (content != null && content.containsKey("parts")) {
                        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                        for (Map<String, Object> part : parts) {
                            if (part.containsKey("inlineData")) {
                                Map<String, Object> inlineData = (Map<String, Object>) part.get("inlineData");
                                if (inlineData.containsKey("data")) {
                                    log.info("Imagen extraída correctamente de Gemini");
                                    return (String) inlineData.get("data");
                                }
                            }
                        }
                    }
                }
            }

            log.error("Respuesta sin imagen: {}", response);
            throw new ImageGenerationException("No se encontró imagen en la respuesta de Gemini");
        } catch (ClassCastException e) {
            log.error("Error de estructura en respuesta: {}", e.getMessage());
            throw new ImageGenerationException("Error procesando respuesta de Gemini: " + e.getMessage(), e);
        }
    }
}
