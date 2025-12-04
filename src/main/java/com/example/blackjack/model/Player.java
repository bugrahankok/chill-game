package com.example.blackjack.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Player {
    private String id;
    private String name;
    private String userId; // Link to User account
    private List<Card> hand;
    private boolean standing;
    private boolean busted;
    private Boolean winner; // null = not determined, true = won, false = lost, null can also mean push
    private int wins; // Number of wins
    private int losses; // Number of losses
    private int pushes; // Number of pushes (ties)
    private BigDecimal currentBet; // Current bet for this round
    private BigDecimal winnings; // Winnings for this round (can be negative)

    public Player(String name) {
        this(name, null);
    }
    
    public Player(String name, String userId) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.userId = userId;
        this.hand = new ArrayList<>();
        this.standing = false;
        this.busted = false;
        this.winner = null;
        this.wins = 0;
        this.losses = 0;
        this.pushes = 0;
        this.currentBet = BigDecimal.ZERO;
        this.winnings = BigDecimal.ZERO;
    }

    public void addCard(Card card) {
        hand.add(card);
        updateBustedStatus();
    }

    public int getHandValue() {
        int total = 0;
        int aceCount = 0;

        for (Card card : hand) {
            if (card.getRank() == Rank.ACE) {
                aceCount++;
                total += 11;
            } else {
                total += card.getValue();
            }
        }

        // Adjust for aces: if total > 21, convert aces from 11 to 1
        while (total > 21 && aceCount > 0) {
            total -= 10;
            aceCount--;
        }

        return total;
    }

    private void updateBustedStatus() {
        this.busted = getHandValue() > 21;
    }

    public void stand() {
        this.standing = true;
    }

    public void reset() {
        this.hand.clear();
        this.standing = false;
        this.busted = false;
        this.winner = null;
        this.currentBet = BigDecimal.ZERO;
        this.winnings = BigDecimal.ZERO;
    }
    
    public void setBet(BigDecimal bet) {
        this.currentBet = bet;
    }
    
    public BigDecimal getCurrentBet() {
        return currentBet;
    }
    
    public BigDecimal getWinnings() {
        return winnings;
    }
    
    public void setWinnings(BigDecimal winnings) {
        this.winnings = winnings;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public void updateScore() {
        if (this.winner == null) {
            // Push (tie)
            this.pushes++;
        } else if (this.winner) {
            // Win
            this.wins++;
        } else {
            // Loss
            this.losses++;
        }
    }
    
    public int getWins() {
        return wins;
    }
    
    public int getLosses() {
        return losses;
    }
    
    public int getPushes() {
        return pushes;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Card> getHand() {
        return new ArrayList<>(hand);
    }

    public boolean isStanding() {
        return standing;
    }

    public boolean isBusted() {
        return busted;
    }
    
    public boolean hasBlackjack() {
        return hand.size() == 2 && getHandValue() == 21;
    }

    public Boolean getWinner() {
        return winner;
    }

    public void setWinner(Boolean winner) {
        this.winner = winner;
    }
}

