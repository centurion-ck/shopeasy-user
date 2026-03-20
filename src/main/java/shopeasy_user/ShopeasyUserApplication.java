package com.shopeasy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@SpringBootApplication
@RestController
@RequestMapping("/users")
public class ShopEasyUserApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShopEasyUserApplication.class, args);
    }

    // Fake in-memory user data
    private List<Map<String, String>> getUsers() {
        List<Map<String, String>> users = new ArrayList<>();
        
        Map<String, String> user1 = new HashMap<>();
        user1.put("id", "1");
        user1.put("name", "Rahul Kumar");
        user1.put("email", "rahul@shopeasy.com");
        user1.put("role", "customer");
        users.add(user1);

        Map<String, String> user2 = new HashMap<>();
        user2.put("id", "2");
        user2.put("name", "Priya Sharma");
        user2.put("email", "priya@shopeasy.com");
        user2.put("role", "admin");
        users.add(user2);

        Map<String, String> user3 = new HashMap<>();
        user3.put("id", "3");
        user3.put("name", "Vijay Singh");
        user3.put("email", "vijay@shopeasy.com");
        user3.put("role", "customer");
        users.add(user3);

        return users;
    }

    @GetMapping("")
    public Map<String, Object> getAllUsers() {
        Map<String, Object> response = new HashMap<>();
        response.put("service", "ShopEasy User Service");
        response.put("version", "1.0.0");
        response.put("users", getUsers());
        response.put("total", getUsers().size());
        return response;
    }

    @GetMapping("/{id}")
    public Map<String, String> getUserById(@PathVariable String id) {
        return getUsers().stream()
            .filter(u -> u.get("id").equals(id))
            .findFirst()
            .orElse(Map.of("error", "User not found"));
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> response = new HashMap<>();
        response.put("service", "shopeasy-user");
        response.put("status", "UP");
        response.put("version", "1.0.0");
        return response;
    }
}