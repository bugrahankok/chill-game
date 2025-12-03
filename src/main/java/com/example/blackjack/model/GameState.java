package com.example.blackjack.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GameState {
    private String roomId;
    private Map<String, Player> players;
    private String hostPlayerId;
    private List<Card> dealerHand;
    private boolean dealerHidden;
    private GameStatus status;
    private Deck deck;
    private String currentPlayerId;

    public GameState(String roomId, String hostPlayerId) {
        this.roomId = roomId;
        this.players = new LinkedHashMap<>();
        this.hostPlayerId = hostPlayerId;
        this.dealerHand = new ArrayList<>();
        this.dealerHidden = true;
        this.status = GameStatus.WAITING;
        this.deck = new Deck();
        this.currentPlayerId = null;
    }

    public void addPlayer(Player player) {
        players.put(player.getId(), player);
    }

    public List<Player> getOrderedPlayers() {
        return new ArrayList<>(players.values());
    }

    public int getDealerTotal() {
        int total = 0;
        int aceCount = 0;

        for (Card card : dealerHand) {
            if (card.getRank() == Rank.ACE) {
                aceCount++;
                total += 11;
            } else {
                total += card.getValue();
            }
        }

        while (total > 21 && aceCount > 0) {
            total -= 10;
            aceCount--;
        }

        return total;
    }

    public String getRoomId() {
        return roomId;
    }

    public Map<String, Player> getPlayers() {
        return players;
    }

    public String getHostPlayerId() {
        return hostPlayerId;
    }

    public List<Card> getDealerHand() {
        return new ArrayList<>(dealerHand); // Return copy for safety
    }
    
    public void addDealerCard(Card card) {
        dealerHand.add(card);
    }
    
    public void clearDealerHand() {
        dealerHand.clear();
    }

    public boolean isDealerHidden() {
        return dealerHidden;
    }

    public void setDealerHidden(boolean dealerHidden) {
        this.dealerHidden = dealerHidden;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public Deck getDeck() {
        return deck;
    }

    public void setDeck(Deck deck) {
        this.deck = deck;
    }

    public String getCurrentPlayerId() {
        return currentPlayerId;
    }

    public void setCurrentPlayerId(String currentPlayerId) {
        this.currentPlayerId = currentPlayerId;
    }
}

