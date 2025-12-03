package com.example.blackjack.service;

import com.example.blackjack.dto.GameStateMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class DealerService {

    @Autowired
    private GameService gameService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Async
    public void playDealerAsync(String roomId) {
        try {
            // Initial delay before starting dealer turn (2.5 seconds for dramatic effect)
            Thread.sleep(2500);

            // AI Dealer: Keep drawing cards until dealer is done
            while (true) {
                // Get current state
                GameStateMessage currentState = gameService.getGameStateMessage(roomId);
                
                // Check if dealer is still playing
                if (!"DEALER_PLAYING".equals(currentState.getStatus())) {
                    break;
                }

                int currentTotal = currentState.getDealerTotal();
                
                // AI Dealer Logic: must hit on 16 or less, stand on 17 or more
                if (currentTotal < 17) {
                    // Dealer AI decides to HIT
                    gameService.dealerDrawCard(roomId);
                    
                    // Broadcast updated state immediately after drawing
                    GameStateMessage stateMessage = gameService.getGameStateMessage(roomId);
                    messagingTemplate.convertAndSend("/topic/game/" + roomId, stateMessage);

                    // Check if dealer is done (reached 17+ or busted)
                    if (!"DEALER_PLAYING".equals(stateMessage.getStatus())) {
                        // Dealer finished (busted or reached 17+)
                        break;
                    }

                    // Wait before drawing next card (2.5 seconds for better visibility and animation)
                    Thread.sleep(2500);
                } else {
                    // Dealer AI decides to STAND (17 or more)
                    gameService.dealerStand(roomId);
                    
                    // Broadcast final state (cards revealed, totals shown, results will be shown after delays)
                    GameStateMessage stateMessage = gameService.getGameStateMessage(roomId);
                    messagingTemplate.convertAndSend("/topic/game/" + roomId, stateMessage);
                    break;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // Log error and try to broadcast current state
            System.err.println("Error in AI dealer play: " + e.getMessage());
            e.printStackTrace();
            try {
                GameStateMessage stateMessage = gameService.getGameStateMessage(roomId);
                messagingTemplate.convertAndSend("/topic/game/" + roomId, stateMessage);
            } catch (Exception ex) {
                System.err.println("Failed to broadcast error state: " + ex.getMessage());
            }
        }
    }
}

