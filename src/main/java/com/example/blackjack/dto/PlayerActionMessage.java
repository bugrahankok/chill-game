package com.example.blackjack.dto;

public class PlayerActionMessage {
    private PlayerActionType type;
    private String playerId;
    private String playerName;
    private String roomId;

    public PlayerActionMessage() {
    }

    public PlayerActionMessage(PlayerActionType type, String playerId, String playerName, String roomId) {
        this.type = type;
        this.playerId = playerId;
        this.playerName = playerName;
        this.roomId = roomId;
    }

    public PlayerActionType getType() {
        return type;
    }

    public void setType(PlayerActionType type) {
        this.type = type;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }
}

