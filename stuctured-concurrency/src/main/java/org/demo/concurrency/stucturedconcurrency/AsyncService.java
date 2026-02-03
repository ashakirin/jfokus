package org.demo.concurrency.stucturedconcurrency;

import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Demonstrates @Async with Virtual Threads.
 * 
 * Enable virtual threads for @Async:
 * 
 * Option 1 - application.properties (Spring Boot 3.2+):
 *   spring.threads.virtual.enabled=true
 * 
 * Option 2 - Java config:
 *   @Bean
 *   public AsyncTaskExecutor applicationTaskExecutor() {
 *       return new TaskExecutorAdapter(Executors.newVirtualThreadPerTaskExecutor());
 *   }
 */
@Service
@EnableAsync
public class AsyncService {

    private final UserRepository userRepository;

    public AsyncService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // ============================================================
    // @Async with CompletableFuture - parallel repository calls
    // With VT: Each call runs on a virtual thread, scales to thousands
    // ============================================================
    @Async
    public CompletableFuture<UserRepository.User> fetchUserAsync(int userId) {
        return CompletableFuture.completedFuture(userRepository.findById(userId));
    }

    @Async
    public CompletableFuture<List<UserRepository.Order>> fetchOrdersAsync(int userId) {
        return CompletableFuture.completedFuture(userRepository.findOrdersByUserId(userId));
    }

    @Async
    public CompletableFuture<List<String>> fetchRecommendationsAsync(int userId) {
        return CompletableFuture.completedFuture(userRepository.findRecommendationsByUserId(userId));
    }

    // ============================================================
    // Usage: Parallel repository calls with @Async
    // All three methods execute in parallel
    // ============================================================
    public UserDashboard getDashboardWithAsync(int userId) {
        CompletableFuture<UserRepository.User> userFuture = fetchUserAsync(userId);
        CompletableFuture<List<UserRepository.Order>> ordersFuture = fetchOrdersAsync(userId);
        CompletableFuture<List<String>> recsFuture = fetchRecommendationsAsync(userId);

        sendNotificationAsync(1, "");
        return new UserDashboard(userFuture, ordersFuture, recsFuture);
    }

    // ============================================================
    // @Async void - fire and forget (no result)
    // ============================================================
    @Async("cpuExecutor")
    public void sendNotificationAsync(int userId, String message) {
        UserRepository.User user = userRepository.findById(userId);
        System.out.println("Notification sent to " + user.email() + ": " + message);
    }

    public record UserDashboard(
            CompletableFuture<UserRepository.User> user,
            CompletableFuture<List<UserRepository.Order>> orders,
            CompletableFuture<List<String>> recommendations
    ) {}
}
