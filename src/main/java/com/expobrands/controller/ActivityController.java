package com.expobrands.controller;

import com.expobrands.dto.activity.*;
import com.expobrands.service.ActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
@Tag(name = "Activities", description = "API de actividades didácticas")
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping("/brand/{brandCode}")
    @Operation(summary = "Lista actividades de una marca")
    public ResponseEntity<List<ActivityResponse>> getActivitiesByBrand(
            @PathVariable String brandCode) {
        
        return ResponseEntity.ok(activityService.getActivitiesByBrand(brandCode));
    }

    @GetMapping("/{activityId}")
    @Operation(summary = "Obtiene detalle de una actividad")
    public ResponseEntity<ActivityDetailResponse> getActivity(
            @PathVariable Long activityId) {
        
        return ResponseEntity.ok(activityService.getActivity(activityId));
    }

    @PostMapping("/score")
    @Operation(summary = "Envía puntaje de una actividad completada")
    public ResponseEntity<ScoreResponse> submitScore(
            @Valid @RequestBody ScoreSubmitRequest request) {
        
        return ResponseEntity.ok(activityService.submitScore(request));
    }

    @GetMapping("/leaderboard/{brandCode}")
    @Operation(summary = "Obtiene el leaderboard de una marca")
    public ResponseEntity<LeaderboardResponse> getLeaderboard(
            @PathVariable String brandCode,
            @RequestParam(defaultValue = "10") int limit) {
        
        return ResponseEntity.ok(activityService.getLeaderboard(brandCode, limit));
    }
}
