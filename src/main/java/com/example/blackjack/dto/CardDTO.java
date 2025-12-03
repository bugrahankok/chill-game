package com.example.blackjack.dto;

import com.example.blackjack.model.Card;

public class CardDTO {
    private String suit;
    private String rank;
    private int value;
    private String display;

    public CardDTO() {
    }

    public CardDTO(Card card) {
        this.suit = card.getSuit().name();
        this.rank = card.getRank().name();
        this.value = card.getValue();
        this.display = card.toString();
    }

    public String getSuit() {
        return suit;
    }

    public void setSuit(String suit) {
        this.suit = suit;
    }

    public String getRank() {
        return rank;
    }

    public void setRank(String rank) {
        this.rank = rank;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }

    public String getDisplay() {
        return display;
    }

    public void setDisplay(String display) {
        this.display = display;
    }
}

