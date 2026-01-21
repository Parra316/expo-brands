package com.expobrands.config;

import com.expobrands.domain.entity.Activity;
import com.expobrands.domain.entity.Brand;
import com.expobrands.domain.enums.ActivityType;
import com.expobrands.repository.ActivityRepository;
import com.expobrands.repository.BrandRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!prod") // Solo en desarrollo
@RequiredArgsConstructor
@Slf4j
public class DataLoader implements CommandLineRunner {

    private final BrandRepository brandRepository;
    private final ActivityRepository activityRepository;

    @Override
    public void run(String... args) {
        log.info("Cargando datos de prueba...");

        // Crear marcas de ejemplo
        Brand techBrand = brandRepository.save(Brand.builder()
                .code("TECH001")
                .name("TechCorp")
                .description("Innovación tecnológica")
                .active(true)
                .build());

        Brand ecoBrand = brandRepository.save(Brand.builder()
                .code("ECO002")
                .name("EcoVerde")
                .description("Productos sustentables")
                .active(true)
                .build());

        // Crear actividades para TechCorp
        activityRepository.save(Activity.builder()
                .title("Quiz de Tecnología")
                .description("¿Cuánto sabes de tech?")
                .type(ActivityType.QUIZ)
                .points(100)
                .timeLimitSeconds(60)
                .active(true)
                .brand(techBrand)
                .configJson("""
                    {
                      "questions": [
                        {
                          "question": "¿Qué significa CPU?",
                          "options": ["Central Processing Unit", "Computer Power Unit", "Central Power Unit"],
                          "correct": 0
                        },
                        {
                          "question": "¿Quién fundó Microsoft?",
                          "options": ["Steve Jobs", "Bill Gates", "Elon Musk"],
                          "correct": 1
                        }
                      ]
                    }
                    """)
                .build());

        activityRepository.save(Activity.builder()
                .title("Adivina la Imagen")
                .description("¿Qué tecnología es?")
                .type(ActivityType.IMAGE_GUESS)
                .points(150)
                .timeLimitSeconds(30)
                .active(true)
                .brand(techBrand)
                .configJson("""
                    {
                      "prompts": [
                        "Un robot futurista amigable",
                        "Una ciudad inteligente del futuro"
                      ]
                    }
                    """)
                .build());

        // Crear actividades para EcoVerde
        activityRepository.save(Activity.builder()
                .title("Memoria Ecológica")
                .description("Encuentra las parejas")
                .type(ActivityType.MEMORY)
                .points(120)
                .timeLimitSeconds(90)
                .active(true)
                .brand(ecoBrand)
                .configJson("""
                    {
                      "pairs": 6,
                      "theme": "nature"
                    }
                    """)
                .build());

        log.info("Datos de prueba cargados: {} marcas, {} actividades",
                brandRepository.count(),
                activityRepository.count());
    }
}
