package com.example.blackjack.service;

import com.example.blackjack.dto.GameStateMessage;
import com.example.blackjack.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {
    private final Map<String, GameState> rooms = new ConcurrentHashMap<>();
    private final Random random = new Random();
    
    @Autowired
    private UserService userService;
    
    private static final BigDecimal MIN_BET = new BigDecimal("10");
    private static final BigDecimal MAX_BET = new BigDecimal("5000");

    public GameState createRoom(String playerName, String userId) {
        String roomId = generateRoomId();
        Player host = new Player(playerName, userId);
        GameState gameState = new GameState(roomId, host.getId());
        gameState.addPlayer(host);
        rooms.put(roomId, gameState);
        return gameState;
    }

    public GameState joinRoom(String roomId, String playerName, String userId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (gameState.getStatus() != GameStatus.WAITING) {
            throw new IllegalStateException("Cannot join room in status: " + gameState.getStatus());
        }
        Player player = new Player(playerName, userId);
        gameState.addPlayer(player);
        return gameState;
    }
    
    public void placeBet(String roomId, String playerId, BigDecimal betAmount) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (gameState.getStatus() != GameStatus.WAITING) {
            throw new IllegalStateException("Can only place bet when game is waiting");
        }
        
        Player player = gameState.getPlayers().get(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Player not found");
        }
        
        if (betAmount.compareTo(MIN_BET) < 0 || betAmount.compareTo(MAX_BET) > 0) {
            throw new IllegalArgumentException("Bet must be between " + MIN_BET + " and " + MAX_BET);
        }
        
        // Check if user has enough balance
        if (player.getUserId() != null) {
            com.example.blackjack.model.User user = userService.getUserById(player.getUserId());
            if (user == null || !user.hasEnoughBalance(betAmount)) {
                throw new IllegalStateException("Insufficient balance");
            }
            // Deduct bet from balance
            user.subtractBalance(betAmount);
        }
        
        player.setBet(betAmount);
    }

    public GameState startGame(String roomId, String playerId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (!gameState.getHostPlayerId().equals(playerId)) {
            throw new IllegalStateException("Only host can start the game");
        }
        if (gameState.getStatus() != GameStatus.WAITING) {
            throw new IllegalStateException("Game already started");
        }

        // Initialize deck and shuffle
        Deck deck = new Deck();
        deck.shuffle();
        gameState.setDeck(deck);

        // Reset all players
        for (Player player : gameState.getPlayers().values()) {
            player.reset();
        }

        // Deal cards: first card to each player, then dealer, then second card to each player, then dealer
        // This follows standard blackjack dealing order
        List<Player> orderedPlayers = gameState.getOrderedPlayers();
        
        // First round: one card to each player, then dealer
        for (Player player : orderedPlayers) {
            player.addCard(deck.draw());
        }
        gameState.clearDealerHand();
        gameState.addDealerCard(deck.draw());
        
        // Second round: second card to each player, then dealer
        for (Player player : orderedPlayers) {
            player.addCard(deck.draw());
        }
        gameState.addDealerCard(deck.draw());
        
        // All cards are visible
        gameState.setDealerHidden(false);

        // Check for natural blackjacks (21 with 2 cards)
        checkNaturalBlackjacks(gameState);

        // Set game status and current player
        // Find first player who can play (not blackjack, not busted, not standing)
        gameState.setStatus(GameStatus.RUNNING);
        for (Player player : orderedPlayers) {
            if (!player.hasBlackjack() && !player.isBusted() && !player.isStanding()) {
                gameState.setCurrentPlayerId(player.getId());
                break;
            }
        }
        
        // If all players have blackjack or are done, move to dealer
        if (gameState.getCurrentPlayerId() == null) {
            startDealerPlaying(gameState);
        }

        return gameState;
    }

    public GameState hit(String roomId, String playerId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (gameState.getStatus() != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        if (!playerId.equals(gameState.getCurrentPlayerId())) {
            throw new IllegalStateException("Not your turn");
        }

        Player player = gameState.getPlayers().get(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Player not found");
        }
        if (player.isStanding() || player.isBusted() || player.hasBlackjack()) {
            throw new IllegalStateException("Player already finished or has blackjack");
        }

        // Draw card
        player.addCard(gameState.getDeck().draw());

        // Check if player reached 21 (automatic win)
        if (player.getHandValue() == 21) {
            // Player wins automatically with 21
            player.setWinner(true);
            player.stand();
            moveToNextPlayer(gameState);
        } else if (player.isBusted()) {
            // If busted, move to next player
            moveToNextPlayer(gameState);
        }

        return gameState;
    }

    public GameState stand(String roomId, String playerId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (gameState.getStatus() != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        if (!playerId.equals(gameState.getCurrentPlayerId())) {
            throw new IllegalStateException("Not your turn");
        }

        Player player = gameState.getPlayers().get(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Player not found");
        }
        if (player.hasBlackjack()) {
            throw new IllegalStateException("Player with blackjack cannot stand");
        }

        player.stand();
        moveToNextPlayer(gameState);

        return gameState;
    }

    private void moveToNextPlayer(GameState gameState) {
        List<Player> orderedPlayers = gameState.getOrderedPlayers();
        int currentIndex = -1;
        for (int i = 0; i < orderedPlayers.size(); i++) {
            if (orderedPlayers.get(i).getId().equals(gameState.getCurrentPlayerId())) {
                currentIndex = i;
                break;
            }
        }

        // Find next player who is not standing, not busted, and doesn't have blackjack
        int nextIndex = currentIndex + 1;
        while (nextIndex < orderedPlayers.size()) {
            Player nextPlayer = orderedPlayers.get(nextIndex);
            // Skip players who are standing, busted, or have blackjack (blackjack players auto-stand)
            if (!nextPlayer.isStanding() && !nextPlayer.isBusted() && !nextPlayer.hasBlackjack()) {
                gameState.setCurrentPlayerId(nextPlayer.getId());
                return;
            }
            nextIndex++;
        }

        // All players are done, dealer's turn - start AI dealer
        startDealerPlaying(gameState);
    }
    
    public boolean isDealerPlaying(String roomId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            return false;
        }
        return gameState.getStatus() == GameStatus.DEALER_PLAYING;
    }

    public void startDealerPlaying(GameState gameState) {
        // Reveal dealer's hidden card when dealer starts playing
        gameState.setDealerHidden(false);
        gameState.setStatus(GameStatus.DEALER_PLAYING);
        gameState.setCurrentPlayerId(null);
    }
    
    public GameState getGameState(String roomId) {
        return rooms.get(roomId);
    }
    
    public void checkNaturalBlackjacks(GameState gameState) {
        // Check if dealer has natural blackjack (21 with 2 cards)
        boolean dealerBlackjack = gameState.getDealerHand().size() == 2 && 
                                   gameState.getDealerTotal() == 21;
        
        // Check each player for natural blackjack
        for (Player player : gameState.getOrderedPlayers()) {
            boolean playerBlackjack = player.getHand().size() == 2 && 
                                      player.getHandValue() == 21;
            
            if (dealerBlackjack && playerBlackjack) {
                // Both have blackjack - push
                player.setWinner(null);
                player.stand();
            } else if (dealerBlackjack && !playerBlackjack) {
                // Dealer has blackjack, player doesn't - player loses
                player.setWinner(false);
                player.stand();
            } else if (!dealerBlackjack && playerBlackjack) {
                // Player has blackjack, dealer doesn't - player wins immediately
                player.setWinner(true);
                player.stand();
            }
        }
        
        // If dealer has blackjack, all players are done, move to dealer
        if (dealerBlackjack) {
            // Check if all players are done (either blackjack or not)
            boolean allPlayersDone = gameState.getOrderedPlayers().stream()
                .allMatch(p -> p.isStanding() || p.isBusted());
            
            if (allPlayersDone) {
                finishDealerTurn(gameState);
            }
        }
    }

    public GameState dealerDrawCard(String roomId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (gameState.getStatus() != GameStatus.DEALER_PLAYING) {
            throw new IllegalStateException("Dealer is not playing");
        }

        // Draw one card (card appears first)
        Card drawnCard = gameState.getDeck().draw();
        gameState.addDealerCard(drawnCard);
        
        // Note: Total and results will be shown sequentially on frontend
        // (1s after card, then 1s after total)

        // Check if dealer should continue (dealer must hit on 16 or less)
        int dealerTotal = gameState.getDealerTotal();
        if (dealerTotal > 21) {
            // Dealer busted, determine winners (results shown after delays on frontend)
            finishDealerTurn(gameState);
        } else if (dealerTotal >= 17) {
            // Dealer must stand on 17 or more, determine winners (results shown after delays on frontend)
            finishDealerTurn(gameState);
        }
        // If dealerTotal < 17, dealer will continue (handled in DealerService)

        return gameState;
    }
    
    public GameState dealerStand(String roomId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (gameState.getStatus() != GameStatus.DEALER_PLAYING) {
            throw new IllegalStateException("Dealer is not playing");
        }

        // Dealer stands, determine winners
        finishDealerTurn(gameState);
        return gameState;
    }

    private void finishDealerTurn(GameState gameState) {
        // Determine winners according to blackjack rules
        int dealerTotal = gameState.getDealerTotal();
        boolean dealerBusted = dealerTotal > 21;
        boolean dealerBlackjack = gameState.getDealerHand().size() == 2 && dealerTotal == 21;

        for (Player player : gameState.getOrderedPlayers()) {
            // Skip if winner already determined (e.g., natural blackjack at start)
            if (player.getWinner() != null) {
                continue;
            }
            
            int playerTotal = player.getHandValue();
            boolean playerBlackjack = player.hasBlackjack();
            boolean playerBusted = player.isBusted();
            
            // Blackjack rules for determining winner:
            // 1. If both player and dealer busted, push (tie)
            if (playerBusted && dealerBusted) {
                player.setWinner(null); // Push - both lost
            }
            // 2. If player busted but dealer didn't, player loses
            else if (playerBusted) {
                player.setWinner(false);
            }
            // 3. If dealer busted and player didn't, player wins
            else if (dealerBusted) {
                player.setWinner(true);
            }
            // 4. If both have blackjack, push (tie)
            else if (playerBlackjack && dealerBlackjack) {
                player.setWinner(null); // Push - both have blackjack
            }
            // 5. If player has blackjack and dealer doesn't, player wins
            else if (playerBlackjack && !dealerBlackjack) {
                player.setWinner(true);
            }
            // 6. If dealer has blackjack and player doesn't, player loses
            else if (dealerBlackjack && !playerBlackjack) {
                player.setWinner(false);
            }
            // 7. Compare totals: higher total wins
            else if (playerTotal > dealerTotal) {
                player.setWinner(true);
            }
            // 8. Same total = push (tie)
            else if (playerTotal == dealerTotal) {
                player.setWinner(null); // Push
            }
            // 9. Player total less than dealer = player loses
            else {
                player.setWinner(false);
            }
        }

        // Calculate winnings and update balances
        for (Player player : gameState.getOrderedPlayers()) {
            BigDecimal bet = player.getCurrentBet();
            if (bet == null || bet.compareTo(BigDecimal.ZERO) == 0) {
                // No bet placed, skip winnings calculation
            } else {
                BigDecimal winnings = calculateWinnings(player, bet);
                player.setWinnings(winnings);
                
                // Update user balance if player has userId
                if (player.getUserId() != null) {
                    com.example.blackjack.model.User user = userService.getUserById(player.getUserId());
                    if (user != null) {
                        user.addBalance(winnings);
                    }
                }
            }
        }

        // Update player scores
        for (Player player : gameState.getOrderedPlayers()) {
            player.updateScore();
        }
        
        gameState.setStatus(GameStatus.FINISHED);
        gameState.setCurrentPlayerId(null);
    }
    
    private BigDecimal calculateWinnings(Player player, BigDecimal bet) {
        Boolean winner = player.getWinner();
        boolean isBlackjack = player.hasBlackjack();
        
        if (winner == null) {
            // Push: return bet (no profit, no loss)
            return bet;
        } else if (winner) {
            if (isBlackjack) {
                // Blackjack win: 3:2 odds (2.5x bet)
                return bet.multiply(new BigDecimal("2.5")).setScale(2, RoundingMode.HALF_UP);
            } else {
                // Normal win: 1:1 odds (2x bet)
                return bet.multiply(new BigDecimal("2")).setScale(2, RoundingMode.HALF_UP);
            }
        } else {
            // Loss: return 0 (bet is lost)
            return BigDecimal.ZERO;
        }
    }
    
    public GameState startNewRound(String roomId, String playerId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        if (!gameState.getHostPlayerId().equals(playerId)) {
            throw new IllegalStateException("Only host can start new round");
        }
        if (gameState.getStatus() != GameStatus.FINISHED) {
            throw new IllegalStateException("Can only start new round when game is finished");
        }
        
        // Reset all players (but keep scores)
        for (Player player : gameState.getPlayers().values()) {
            player.reset(); // This resets bet and winnings too
        }
        
        // Clear dealer hand
        gameState.clearDealerHand();
        gameState.setDealerHidden(true);
        
        // Reset game status
        gameState.setStatus(GameStatus.WAITING);
        gameState.setCurrentPlayerId(null);
        
        return gameState;
    }

    public GameStateMessage getGameStateMessage(String roomId) {
        GameState gameState = rooms.get(roomId);
        if (gameState == null) {
            throw new IllegalArgumentException("Room not found: " + roomId);
        }
        return new GameStateMessage(gameState);
    }

    private String generateRoomId() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder roomId = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            roomId.append(chars.charAt(random.nextInt(chars.length())));
        }
        return roomId.toString();
    }
}

