package com.example.blackjack.service;

import com.example.blackjack.dto.GameStateMessage;
import com.example.blackjack.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CardDealingService {

    @Autowired
    private GameService gameService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Async
    public void dealCardsAsync(String roomId, String playerId) {
        try {
            GameState gameState = gameService.getGameState(roomId);
            if (gameState == null) {
                return;
            }

            // Initialize deck and shuffle
            Deck deck = new Deck();
            deck.shuffle();
            gameState.setDeck(deck);

            // Reset all players
            for (Player player : gameState.getPlayers().values()) {
                player.reset();
            }

            gameState.clearDealerHand();
            // Dealer's first card will be hidden
            gameState.setDealerHidden(true);

            List<Player> orderedPlayers = gameState.getOrderedPlayers();

            // First round: one card to each player, then dealer
            for (Player player : orderedPlayers) {
                player.addCard(deck.draw());
                broadcastState(roomId);
                Thread.sleep(600); // 600ms delay between each card for smooth animation
            }
            
            // Dealer's first card (hidden)
            gameState.addDealerCard(deck.draw());
            broadcastState(roomId);
            Thread.sleep(600);

            // Second round: second card to each player, then dealer
            for (Player player : orderedPlayers) {
                player.addCard(deck.draw());
                broadcastState(roomId);
                Thread.sleep(600);
            }
            
            // Dealer's second card
            gameState.addDealerCard(deck.draw());
            broadcastState(roomId);
            Thread.sleep(800); // Slightly longer delay before checking blackjacks

            // Check for natural blackjacks (21 with 2 cards)
            gameService.checkNaturalBlackjacks(gameState);

            // Set game status and current player
            gameState.setStatus(GameStatus.RUNNING);
            for (Player player : orderedPlayers) {
                if (!player.hasBlackjack() && !player.isBusted() && !player.isStanding()) {
                    gameState.setCurrentPlayerId(player.getId());
                    break;
                }
            }
            
            // If all players have blackjack or are done, move to dealer
            if (gameState.getCurrentPlayerId() == null) {
                gameService.startDealerPlaying(gameState);
            }

            // Final broadcast
            broadcastState(roomId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.err.println("Error in card dealing: " + e.getMessage());
            e.printStackTrace();
            try {
                broadcastState(roomId);
            } catch (Exception ex) {
                // Ignore
            }
        }
    }

    private void broadcastState(String roomId) {
        try {
            GameStateMessage stateMessage = gameService.getGameStateMessage(roomId);
            messagingTemplate.convertAndSend("/topic/game/" + roomId, stateMessage);
        } catch (Exception e) {
            System.err.println("Error broadcasting state: " + e.getMessage());
        }
    }
}

