package com.expobrands.service;

import com.expobrands.domain.entity.Activity;
import com.expobrands.domain.entity.Brand;
import com.expobrands.domain.entity.UserScore;
import com.expobrands.dto.activity.*;
import com.expobrands.exception.ResourceNotFoundException;
import com.expobrands.repository.ActivityRepository;
import com.expobrands.repository.BrandRepository;
import com.expobrands.repository.UserScoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final BrandRepository brandRepository;
    private final UserScoreRepository userScoreRepository;
    private final LeaderboardWebSocketService leaderboardService;

    /**
     * Obtiene todas las actividades activas de una marca
     */
    public List<ActivityResponse> getActivitiesByBrand(String brandCode) {
        Brand brand = brandRepository.findByCode(brandCode)
                .orElseThrow(() -> new ResourceNotFoundException("Marca no encontrada: " + brandCode));

        return activityRepository.findByBrandAndActiveTrue(brand)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Obtiene una actividad específica con su configuración
     */
    public ActivityDetailResponse getActivity(Long activityId) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada"));

        return ActivityDetailResponse.builder()
                .id(activity.getId())
                .title(activity.getTitle())
                .description(activity.getDescription())
                .type(activity.getType())
                .config(activity.getConfigJson())
                .points(activity.getPoints())
                .timeLimitSeconds(activity.getTimeLimitSeconds())
                .build();
    }

    /**
     * Registra el puntaje de un visitante y actualiza el leaderboard
     */
    @Transactional
    public ScoreResponse submitScore(ScoreSubmitRequest request) {
        Activity activity = activityRepository.findById(request.getActivityId())
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada"));

        UserScore score = UserScore.builder()
                .visitorId(request.getVisitorId())
                .visitorName(request.getVisitorName())
                .score(request.getScore())
                .timeSpentSeconds(request.getTimeSpentSeconds())
                .activity(activity)
                .build();

        userScoreRepository.save(score);

        // Notificar actualización del leaderboard vía WebSocket
        leaderboardService.broadcastLeaderboardUpdate(activity.getBrand().getCode());

        // Calcular posición en ranking
        int position = userScoreRepository.countByActivityAndScoreGreaterThan(
                activity, request.getScore()) + 1;

        return ScoreResponse.builder()
                .success(true)
                .score(request.getScore())
                .position(position)
                .message(getPositionMessage(position))
                .build();
    }

    /**
     * Obtiene el leaderboard de una marca
     */
    public LeaderboardResponse getLeaderboard(String brandCode, int limit) {
        Brand brand = brandRepository.findByCode(brandCode)
                .orElseThrow(() -> new ResourceNotFoundException("Marca no encontrada"));

        List<LeaderboardEntry> entries = userScoreRepository
                .findTopScoresByBrand(brand.getId(), PageRequest.of(0, limit))
                .stream()
                .map(score -> LeaderboardEntry.builder()
                        .visitorName(score.getVisitorName() != null ? 
                                score.getVisitorName() : "Anónimo")
                        .score(score.getScore())
                        .activityTitle(score.getActivity().getTitle())
                        .build())
                .collect(Collectors.toList());

        return LeaderboardResponse.builder()
                .brandName(brand.getName())
                .entries(entries)
                .build();
    }

    private ActivityResponse toResponse(Activity activity) {
        return ActivityResponse.builder()
                .id(activity.getId())
                .title(activity.getTitle())
                .description(activity.getDescription())
                .type(activity.getType())
                .points(activity.getPoints())
                .build();
    }

    private String getPositionMessage(int position) {
        return switch (position) {
            case 1 -> "¡Excelente! Eres el #1 🏆";
            case 2 -> "¡Increíble! Segundo lugar 🥈";
            case 3 -> "¡Muy bien! Tercer lugar 🥉";
            default -> "Tu posición: #" + position;
        };
    }
}
