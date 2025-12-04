package com.example.blackjack.controller;

import com.example.blackjack.model.GameState;
import com.example.blackjack.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/room")
@CrossOrigin(origins = "*")
public class RoomRestController {

    @Autowired
    private GameService gameService;

    @PostMapping("/create")
    public ResponseEntity<Map<String, String>> createRoom(@RequestBody Map<String, String> request) {
        String playerName = request.get("playerName");
        String userId = request.get("userId"); // Optional: can be null for guest players
        
        if (playerName == null || playerName.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        GameState gameState = gameService.createRoom(playerName, userId);
        Map<String, String> response = new HashMap<>();
        response.put("roomId", gameState.getRoomId());
        response.put("playerId", gameState.getHostPlayerId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/join")
    public ResponseEntity<Map<String, String>> joinRoom(@RequestBody Map<String, String> request) {
        String roomId = request.get("roomId");
        String playerName = request.get("playerName");
        String userId = request.get("userId"); // Optional: can be null for guest players
        
        if (roomId == null || roomId.trim().isEmpty() || 
            playerName == null || playerName.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            GameState gameState = gameService.joinRoom(roomId, playerName, userId);
            Map<String, String> response = new HashMap<>();
            response.put("roomId", gameState.getRoomId());
            
            // Find the newly joined player
            String playerId = gameState.getOrderedPlayers().stream()
                    .filter(p -> p.getName().equals(playerName))
                    .map(p -> p.getId())
                    .reduce((first, second) -> second) // Get last match (newest)
                    .orElse(null);
            
            response.put("playerId", playerId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/bet")
    public ResponseEntity<Map<String, Object>> placeBet(@RequestBody Map<String, Object> request) {
        String roomId = (String) request.get("roomId");
        String playerId = (String) request.get("playerId");
        java.math.BigDecimal betAmount = new java.math.BigDecimal(request.get("betAmount").toString());
        
        if (roomId == null || playerId == null || betAmount == null) {
            return ResponseEntity.badRequest().build();
        }
        
        try {
            gameService.placeBet(roomId, playerId, betAmount);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            Map<String, Object> response = new HashMap<>();
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}

