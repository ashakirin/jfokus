package org.demo.concurrency.stucturedconcurrency;

import java.util.Map;
import java.util.concurrent.*;

/**
 * 6 Cases Where CompletableFuture is Preferred Over Structured Concurrency
 */
public class CompletableFutureCases {

    private final ExecutorService ioPool = Executors.newCachedThreadPool();
    private final ExecutorService cpuPool = Executors.newFixedThreadPool(4);
    private final Map<String, CompletableFuture<String>> cache = new ConcurrentHashMap<>();

    // ============================================================
    // Case 1: API Contracts & Interop
    // - Public APIs, libraries, caching, reactive integration
    // - SC is preview; CF is stable contract
    // ============================================================
    
    // Public API - returns CF for caller flexibility
    public CompletableFuture<String> fetchUserAsync(int userId) {
        return CompletableFuture.supplyAsync(() -> "User-" + userId, ioPool);
    }

    // Caching - store and share CF across callers
    public CompletableFuture<String> getCachedData(String key) {
        return cache.computeIfAbsent(key, k -> 
            CompletableFuture.supplyAsync(() -> loadFromDb(k), ioPool));
    }

    // Interop with reactive/async libraries (WebClient, etc.)
    public CompletableFuture<String> callExternalApi() {
        // Simulates: webClient.get().retrieve().toFuture()
        return CompletableFuture.supplyAsync(() -> "API response", ioPool);
    }

    // ============================================================
    // Case 2: Detached / Background Tasks
    // - Task outlives caller scope
    // - Optional completion tracking via callbacks
    // - SC scope must complete before returning
    // ============================================================
    public void startBackgroundTask() {
        CompletableFuture.runAsync(() -> {
            syncData(); // long-running or periodic work
        }, ioPool)
        .whenComplete((result, ex) -> {
            if (ex != null) logError(ex);
            else logSuccess();
        });
        // Returns immediately - task continues in background
    }

    // ============================================================
    // Case 3: Multi-Pool Workflows
    // - Different executors for different work types
    // - SC uses single executor for all subtasks
    // ============================================================
    public CompletableFuture<String> processWithMultiplePools(String input) {
        return CompletableFuture
            .supplyAsync(() -> fetchFromNetwork(input), ioPool)      // I/O bound
            .thenApplyAsync(this::transformData, cpuPool)            // CPU bound
            .thenApplyAsync(this::saveToDatabase, ioPool);           // I/O bound
    }

    // ============================================================
    // Case 4: Per-Stage Timeout in Pipelines
    // - Each stage has its own timeout
    // - SC timeout is scope-wide
    // ============================================================
    public CompletableFuture<String> pipelineWithTimeouts(int id) {
        return fetchUser(id)
            .orTimeout(100, TimeUnit.MILLISECONDS)
            .thenCompose(user -> fetchOrders(user)
                .orTimeout(200, TimeUnit.MILLISECONDS))
            .thenCompose(orders -> fetchRecommendations(orders)
                .orTimeout(300, TimeUnit.MILLISECONDS));
    }

    // ============================================================
    // Case 5: Conditional / Dynamic Branching
    // - Runtime decisions on next step
    // - SC is static fork structure
    // ============================================================
    public CompletableFuture<String> conditionalPipeline(int userId) {
        return fetchUser(userId)
            .thenCompose(user -> {
                if (user.contains("premium")) {
                    return fetchPremiumData(user);  // branch A
                } else {
                    return fetchBasicData(user);    // branch B
                }
            })
            .thenCompose(data -> data.length() > 100 
                ? compressData(data)                // conditional step
                : CompletableFuture.completedFuture(data));
    }

    // ============================================================
    // Case 6: Spring @Async Integration
    // - See AsyncService.java for full example
    // - Centralized error handling via AsyncUncaughtExceptionHandler
    // - AOP compatibility (@Retry, logging aspects)
    // - Declarative executor selection: @Async("customExecutor")
    // - Note: @Transactional does NOT propagate (different thread)
    // - Note: @Cacheable doesn't work well with CF (caches CF, not value)
    // ============================================================
    // @Async
    // public void fireAndForget() { /* errors go to AsyncUncaughtExceptionHandler */ }
    //
    // @Async
    // @Retryable(maxAttempts = 3)
    // public CompletableFuture<String> withRetry() { /* AOP works */ }

    // --- Helper methods ---
    
    private String loadFromDb(String key) { return "data-" + key; }
    private void syncData() { sleep(1000); }
    private String fetchFromNetwork(String s) { return "fetched-" + s; }
    private String transformData(String s) { return "transformed-" + s; }
    private String saveToDatabase(String s) { return "saved-" + s; }
    private void logError(Throwable ex) { /* log */ }
    private void logSuccess() { /* log */ }
    
    private CompletableFuture<String> fetchUser(int id) {
        return CompletableFuture.supplyAsync(() -> "User-" + id, ioPool);
    }
    private CompletableFuture<String> fetchOrders(String user) {
        return CompletableFuture.supplyAsync(() -> "Orders for " + user, ioPool);
    }
    private CompletableFuture<String> fetchRecommendations(String orders) {
        return CompletableFuture.supplyAsync(() -> "Recs based on " + orders, ioPool);
    }
    private CompletableFuture<String> fetchPremiumData(String user) {
        return CompletableFuture.supplyAsync(() -> "Premium data for " + user, ioPool);
    }
    private CompletableFuture<String> fetchBasicData(String user) {
        return CompletableFuture.supplyAsync(() -> "Basic data for " + user, ioPool);
    }
    private CompletableFuture<String> compressData(String data) {
        return CompletableFuture.supplyAsync(() -> "compressed:" + data, cpuPool);
    }
    
    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
