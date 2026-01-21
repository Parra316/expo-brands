package com.expobrands.service;

import com.expobrands.exception.StorageException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.UUID;

@Service
@Slf4j
public class ImageStorageService {

    @Value("${storage.local.path}")
    private String storagePath;

    /**
     * Guarda una imagen en base64 y retorna la URL de acceso
     */
    public String saveImage(String base64Image, String brandCode) {
        try {
            Path brandDir = Paths.get(storagePath, brandCode);
            Files.createDirectories(brandDir);

            String fileName = UUID.randomUUID() + ".png";
            Path filePath = brandDir.resolve(fileName);

            byte[] imageBytes = Base64.getDecoder().decode(base64Image);
            Files.write(filePath, imageBytes);

            log.info("Imagen guardada: {}", filePath);
            return "/api/images/" + brandCode + "/" + fileName;

        } catch (IOException e) {
            throw new StorageException("Error guardando imagen", e);
        }
    }

    /**
     * Obtiene una imagen por su path
     */
    public byte[] getImage(String brandCode, String fileName) {
        try {
            Path filePath = Paths.get(storagePath, brandCode, fileName);
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new StorageException("Imagen no encontrada", e);
        }
    }

    /**
     * Elimina imágenes antiguas (para limpieza programada)
     */
    public void cleanOldImages(int daysOld) {
        // Implementar limpieza de imágenes antiguas
        log.info("Limpiando imágenes con más de {} días", daysOld);
    }
}
