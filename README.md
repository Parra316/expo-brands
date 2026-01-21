# Expo Brands API

API para exposición de marcas con generación de imágenes AI y actividades didácticas.

## 🚀 Quick Start

### Requisitos
- Java 21+
- Maven 3.8+
- Redis (opcional, para caché)

### Ejecutar en desarrollo

```bash
# Clonar e ir al directorio
cd expo-brands

# Ejecutar
./mvnw spring-boot:run
```

La API estará disponible en `http://localhost:8080`

### Endpoints principales

| Endpoint | Descripción |
|----------|-------------|
| `POST /api/images/generate` | Genera imagen con Gemini AI |
| `GET /api/activities/brand/{code}` | Lista actividades de una marca |
| `POST /api/activities/score` | Envía puntaje |
| `GET /api/activities/leaderboard/{code}` | Obtiene ranking |

### Documentación API
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 Console: `http://localhost:8080/h2-console`

## 🔧 Configuración

### Variables de entorno

```bash
export GEMINI_API_KEY=tu-api-key-de-gemini
```

### application.yml para producción

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/expodb
    username: ${DB_USER}
    password: ${DB_PASS}
  jpa:
    hibernate:
      ddl-auto: validate
```

## 📁 Estructura del Proyecto

```
src/main/java/com/expobrands/
├── config/          # Configuraciones
├── controller/      # REST Controllers
├── domain/
│   ├── entity/      # Entidades JPA
│   └── enums/       # Enumeraciones
├── dto/             # Data Transfer Objects
├── exception/       # Excepciones custom
├── repository/      # Repositorios JPA
└── service/         # Lógica de negocio
```

## 🎮 Uso en el evento

1. Cada marca tiene un código único (ej: `TECH001`)
2. Generar QR con URL: `https://tuapp.com/brand/TECH001`
3. Los visitantes acceden, participan en actividades
4. El leaderboard se actualiza en tiempo real vía WebSocket

## 📝 TODO

- [ ] Implementar Rate Limiting con Bucket4j
- [ ] Agregar autenticación JWT para admin
- [ ] Migrar storage a S3
- [ ] Agregar métricas con Micrometer
# expo-brands
