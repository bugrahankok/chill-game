package com.example.blackjack.controller;

import com.example.blackjack.dto.GameStateMessage;
import com.example.blackjack.dto.PlayerActionMessage;
import com.example.blackjack.service.CardDealingService;
import com.example.blackjack.service.DealerService;
import com.example.blackjack.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class GameWebSocketController {

    @Autowired
    private GameService gameService;

    @Autowired
    private DealerService dealerService;

    @Autowired
    private CardDealingService cardDealingService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/game/{roomId}/action")
    public void handleAction(@DestinationVariable String roomId, PlayerActionMessage message) {
        try {
            switch (message.getType()) {
                case JOIN:
                    // Player already joined via REST, just broadcast current state
                    // No state change needed, just broadcast
                    break;
                case START:
                    // Start async card dealing instead of instant dealing
                    cardDealingService.dealCardsAsync(roomId, message.getPlayerId());
                    return; // Return early, state will be broadcast by CardDealingService
                case HIT:
                    gameService.hit(roomId, message.getPlayerId());
                    break;
                case STAND:
                    gameService.stand(roomId, message.getPlayerId());
                    break;
                case NEW_ROUND:
                    gameService.startNewRound(roomId, message.getPlayerId());
                    break;
            }

            // Broadcast updated state to all subscribers
            GameStateMessage stateMessage = gameService.getGameStateMessage(roomId);
            messagingTemplate.convertAndSend("/topic/game/" + roomId, stateMessage);
            
            // If dealer just started playing, begin AI dealer turn
            if ("DEALER_PLAYING".equals(stateMessage.getStatus())) {
                try {
                    // Start AI dealer async play - dealer will automatically hit/stand
                    dealerService.playDealerAsync(roomId);
                    System.out.println("AI Dealer started for room: " + roomId);
                } catch (Exception e) {
                    System.err.println("Failed to start AI dealer: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        } catch (Exception e) {
            // On error, still send current state
            try {
                GameStateMessage stateMessage = gameService.getGameStateMessage(roomId);
                messagingTemplate.convertAndSend("/topic/game/" + roomId, stateMessage);
            } catch (Exception ex) {
                // Ignore
            }
        }
    }
}

