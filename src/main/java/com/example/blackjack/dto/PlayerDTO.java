package com.example.blackjack.dto;

import com.example.blackjack.model.GameStatus;
import com.example.blackjack.model.Player;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class PlayerDTO {
    private String id;
    private String name;
    private List<CardDTO> cards;
    private int total;
    private boolean standing;
    private boolean busted;
    private boolean blackjack;
    private String status; // "Playing", "Standing", "Busted", "Won", "Lost", "Push", "Blackjack"
    private int wins;
    private int losses;
    private int pushes;
    private BigDecimal currentBet;
    private BigDecimal winnings;

    public PlayerDTO() {
    }

    public PlayerDTO(Player player) {
        this(player, null);
    }

    public PlayerDTO(Player player, GameStatus gameStatus) {
        this.id = player.getId();
        this.name = player.getName();
        this.cards = player.getHand().stream()
                .map(CardDTO::new)
                .collect(Collectors.toList());
        this.total = player.getHandValue();
        this.standing = player.isStanding();
        this.busted = player.isBusted();
        this.blackjack = player.hasBlackjack();
        
        Boolean winner = player.getWinner();
        boolean isFinished = gameStatus == GameStatus.FINISHED;
        
        if (player.hasBlackjack()) {
            this.status = "Blackjack";
        } else if (player.isBusted()) {
            this.status = "Busted";
        } else if (isFinished && winner == null) {
            // Game finished and winner is null = Push (tie)
            this.status = "Push";
        } else if (isFinished && winner != null) {
            if (winner) {
                this.status = "Won";
            } else {
                this.status = "Lost";
            }
        } else if (player.isStanding()) {
            this.status = "Standing";
        } else {
            this.status = "Playing";
        }
        
        // Add score information
        this.wins = player.getWins();
        this.losses = player.getLosses();
        this.pushes = player.getPushes();
        
        // Add bet and winnings
        this.currentBet = player.getCurrentBet();
        this.winnings = player.getWinnings();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<CardDTO> getCards() {
        return cards;
    }

    public void setCards(List<CardDTO> cards) {
        this.cards = cards;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public boolean isStanding() {
        return standing;
    }

    public void setStanding(boolean standing) {
        this.standing = standing;
    }

    public boolean isBusted() {
        return busted;
    }

    public void setBusted(boolean busted) {
        this.busted = busted;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isBlackjack() {
        return blackjack;
    }

    public void setBlackjack(boolean blackjack) {
        this.blackjack = blackjack;
    }
    
    public int getWins() {
        return wins;
    }
    
    public void setWins(int wins) {
        this.wins = wins;
    }
    
    public int getLosses() {
        return losses;
    }
    
    public void setLosses(int losses) {
        this.losses = losses;
    }
    
    public int getPushes() {
        return pushes;
    }
    
    public void setPushes(int pushes) {
        this.pushes = pushes;
    }
    
    public BigDecimal getCurrentBet() {
        return currentBet;
    }
    
    public void setCurrentBet(BigDecimal currentBet) {
        this.currentBet = currentBet;
    }
    
    public BigDecimal getWinnings() {
        return winnings;
    }
    
    public void setWinnings(BigDecimal winnings) {
        this.winnings = winnings;
    }
}

