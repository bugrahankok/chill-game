package com.example.blackjack.service;

import com.example.blackjack.model.User;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService {
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, User> usersById = new ConcurrentHashMap<>();
    
    public User register(String username, String password) {
        if (usersByUsername.containsKey(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        
        User user = new User(username, password);
        usersByUsername.put(username, user);
        usersById.put(user.getId(), user);
        return user;
    }
    
    public User login(String username, String password) {
        User user = usersByUsername.get(username);
        if (user == null || !user.getPassword().equals(password)) {
            throw new IllegalArgumentException("Invalid username or password");
        }
        return user;
    }
    
    public User getUserById(String userId) {
        return usersById.get(userId);
    }
    
    public User getUserByUsername(String username) {
        return usersByUsername.get(username);
    }
    
    public void addBalance(String userId, BigDecimal amount) {
        User user = usersById.get(userId);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        user.addBalance(amount);
    }
}

