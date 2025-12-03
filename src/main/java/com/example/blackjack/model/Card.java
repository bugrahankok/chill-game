package com.example.blackjack.model;

public class Card {
    private Suit suit;
    private Rank rank;

    public Card(Suit suit, Rank rank) {
        this.suit = suit;
        this.rank = rank;
    }

    public Suit getSuit() {
        return suit;
    }

    public Rank getRank() {
        return rank;
    }

    public int getValue() {
        return rank.getValue();
    }

    @Override
    public String toString() {
        String rankStr = rank == Rank.ACE ? "A" :
                rank == Rank.JACK ? "J" :
                rank == Rank.QUEEN ? "Q" :
                rank == Rank.KING ? "K" :
                String.valueOf(rank.getValue());
        
        String suitStr = suit == Suit.HEARTS ? "♥" :
                suit == Suit.DIAMONDS ? "♦" :
                suit == Suit.CLUBS ? "♣" :
                "♠";
        
        return rankStr + suitStr;
    }
}

