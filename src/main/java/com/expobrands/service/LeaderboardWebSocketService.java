package com.expobrands.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaderboardWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Envía actualización del leaderboard a todos los suscriptores
     */
    public void broadcastLeaderboardUpdate(String brandCode) {
        log.debug("Broadcasting leaderboard update para marca: {}", brandCode);
        messagingTemplate.convertAndSend(
                "/topic/leaderboard/" + brandCode,
                new LeaderboardUpdateEvent(brandCode, "UPDATE")
        );
    }

    public record LeaderboardUpdateEvent(String brandCode, String action) {}
}
