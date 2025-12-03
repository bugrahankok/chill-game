package com.example.blackjack.dto;

import com.example.blackjack.model.Card;
import com.example.blackjack.model.GameState;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GameStateMessage {
    private String roomId;
    private String status;
    private String hostPlayerId;
    private String currentPlayerId;
    private List<PlayerDTO> players;
    private List<CardDTO> dealerCards;
    private int dealerTotal;
    private boolean dealerHidden;
    private boolean dealerBlackjack;

    public GameStateMessage() {
    }

    public GameStateMessage(GameState gameState) {
        this.roomId = gameState.getRoomId();
        this.status = gameState.getStatus().name();
        this.hostPlayerId = gameState.getHostPlayerId();
        this.currentPlayerId = gameState.getCurrentPlayerId();
        this.players = gameState.getOrderedPlayers().stream()
                .map(player -> new PlayerDTO(player, gameState.getStatus()))
                .collect(Collectors.toList());
        
        // Get dealer hand - ensure it's not null
        List<Card> dealerHand = gameState.getDealerHand();
        if (dealerHand != null && !dealerHand.isEmpty()) {
            this.dealerCards = dealerHand.stream()
                    .map(CardDTO::new)
                    .collect(Collectors.toList());
        } else {
            this.dealerCards = new ArrayList<>();
        }
        
        // If dealer's card is hidden, don't show total
        if (gameState.isDealerHidden()) {
            this.dealerTotal = 0; // Don't show total when card is hidden
        } else {
            this.dealerTotal = gameState.getDealerTotal();
        }
        this.dealerHidden = gameState.isDealerHidden();
        this.dealerBlackjack = !gameState.isDealerHidden() && dealerHand != null && 
                                dealerHand.size() == 2 && gameState.getDealerTotal() == 21;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getHostPlayerId() {
        return hostPlayerId;
    }

    public void setHostPlayerId(String hostPlayerId) {
        this.hostPlayerId = hostPlayerId;
    }

    public String getCurrentPlayerId() {
        return currentPlayerId;
    }

    public void setCurrentPlayerId(String currentPlayerId) {
        this.currentPlayerId = currentPlayerId;
    }

    public List<PlayerDTO> getPlayers() {
        return players;
    }

    public void setPlayers(List<PlayerDTO> players) {
        this.players = players;
    }

    public List<CardDTO> getDealerCards() {
        return dealerCards;
    }

    public void setDealerCards(List<CardDTO> dealerCards) {
        this.dealerCards = dealerCards;
    }

    public int getDealerTotal() {
        return dealerTotal;
    }

    public void setDealerTotal(int dealerTotal) {
        this.dealerTotal = dealerTotal;
    }

    public boolean isDealerHidden() {
        return dealerHidden;
    }

    public void setDealerHidden(boolean dealerHidden) {
        this.dealerHidden = dealerHidden;
    }

    public boolean isDealerBlackjack() {
        return dealerBlackjack;
    }

    public void setDealerBlackjack(boolean dealerBlackjack) {
        this.dealerBlackjack = dealerBlackjack;
    }
}

