package org.demo.concurrency.stucturedconcurrency;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class UserRepository {

    public User findById(int userId) {
        simulateDbLatency(100);
        return new User(userId, "John Doe", "john@example.com");
    }

    public List<Order> findOrdersByUserId(int userId) {
        simulateDbLatency(150);
        return List.of(
                new Order(1001, userId, "Laptop", 999.99),
                new Order(1002, userId, "Mouse", 29.99),
                new Order(1003, userId, "Keyboard", 79.99)
        );
    }

    public List<String> findRecommendationsByUserId(int userId) {
        simulateDbLatency(200);
        return List.of("Monitor", "USB Hub", "Webcam", "Headphones");
    }

    private void simulateDbLatency(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    public record User(int id, String name, String email) {}
    public record Order(int orderId, int userId, String product, double amount) {}
}
