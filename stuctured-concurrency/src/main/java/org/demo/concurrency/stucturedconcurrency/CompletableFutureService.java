package org.demo.concurrency.stucturedconcurrency;

import java.util.List;
import java.util.concurrent.*;

public class CompletableFutureService {

    private final ExecutorService executor = Executors.newCachedThreadPool();

    // Simulated external calls
    private String fetchUserData(int userId) {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        return "User-" + userId;
    }

    private String fetchOrderData(int userId) throws InterruptedException {
        Thread.sleep(150);
        return "Orders for user " + userId;
    }

    private String fetchRecommendations(int userId) throws InterruptedException {
        Thread.sleep(200);
        return "Recommendations for user " + userId;
    }

    private int fetchPriceFromSupplier(String supplier) throws InterruptedException {
        Thread.sleep((long) (Math.random() * 300));
        if (supplier.equals("SupplierC")) throw new RuntimeException("Supplier unavailable");
        return (int) (Math.random() * 100) + 50;
    }

    // ============================================================
    // Strategy 1: All tasks must succeed
    // ⚠️ Problem: If one fails, others continue running (no automatic cancellation)
    // ============================================================
    public record UserDashboard(String user, String orders, String recommendations) {}

    public UserDashboard getAllDataOrFail(int userId) throws Exception {
        CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> fetchUserData(userId), executor);

        CompletableFuture<String> ordersFuture = CompletableFuture.supplyAsync(() -> {
            try { return fetchOrderData(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        CompletableFuture<String> recsFuture = CompletableFuture.supplyAsync(() -> {
            try { return fetchRecommendations(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        // Wait for all - but NO automatic cancellation on failure
        CompletableFuture.allOf(userFuture, ordersFuture, recsFuture).join();

        return new UserDashboard(userFuture.get(), ordersFuture.get(), recsFuture.get());
    }

    // ============================================================
    // Strategy 2: First successful result wins
    // ⚠️ Problem: anyOf returns first completed (success OR failure), not first success
    // ⚠️ Problem: Other tasks keep running after first completes (resource waste)
    // ============================================================
    public int getFirstPrice(String product) throws Exception {
        CompletableFuture<Integer> priceA = CompletableFuture.supplyAsync(() -> {
            try { return fetchPriceFromSupplier("SupplierA"); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        CompletableFuture<Integer> priceB = CompletableFuture.supplyAsync(() -> {
            try { return fetchPriceFromSupplier("SupplierB"); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        CompletableFuture<Integer> priceC = CompletableFuture.supplyAsync(() -> {
            try { return fetchPriceFromSupplier("SupplierC"); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        // ⚠️ Returns first COMPLETED (could be a failure!)
        // ⚠️ Does NOT cancel other futures
        return (Integer) CompletableFuture.anyOf(priceA, priceB, priceC).get();
    }

    // ============================================================
    // Strategy 3: Collect all results, ignore failures
    // ✅ Possible but verbose - need manual exception handling per future
    // ============================================================
    public List<String> getAllPricesIgnoringFailures(String product) throws Exception {
        CompletableFuture<Integer> priceA = CompletableFuture.supplyAsync(() -> {
            try { return fetchPriceFromSupplier("SupplierA"); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        CompletableFuture<Integer> priceB = CompletableFuture.supplyAsync(() -> {
            try { return fetchPriceFromSupplier("SupplierB"); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        // Handle each individually, return null on failure
        CompletableFuture<Integer> safeA = priceA.exceptionally(ex -> null);
        CompletableFuture<Integer> safeB = priceB.exceptionally(ex -> null);

        CompletableFuture.allOf(safeA, safeB).join();

        return List.of(safeA.get(), safeB.get()).stream()
                .filter(p -> p != null)
                .map(p -> product + ": $" + p)
                .toList();
    }

    // ============================================================
    // Strategy 4: All tasks with same return type as collection
    // ✅ Possible but requires manual aggregation
    // ============================================================
    public List<String> fetchAllUserNames(List<Integer> userIds) throws Exception {
        List<CompletableFuture<String>> futures = userIds.stream()
                .map(id -> CompletableFuture.supplyAsync(() -> fetchUserData(id), executor))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return futures.stream().map(CompletableFuture::join).toList();
    }

    // ============================================================
    // Strategy 5: Timeout handling
    // ✅ Possible with orTimeout() (Java 9+)
    // ⚠️ Problem: Timeout doesn't cancel underlying work, just completes the future
    // ============================================================
    public UserDashboard getDataWithTimeout(int userId) throws Exception {
        CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> fetchUserData(userId), executor).orTimeout(500, TimeUnit.MILLISECONDS);

        CompletableFuture<String> ordersFuture = CompletableFuture.supplyAsync(() -> {
            try { return fetchOrderData(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor).orTimeout(500, TimeUnit.MILLISECONDS);

        CompletableFuture<String> recsFuture = CompletableFuture.supplyAsync(() -> {
            try { return fetchRecommendations(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor).orTimeout(500, TimeUnit.MILLISECONDS);

        CompletableFuture.allOf(userFuture, ordersFuture, recsFuture).join();

        return new UserDashboard(userFuture.get(), ordersFuture.get(), recsFuture.get());
    }

    public void shutdown() {
        executor.shutdown();
    }

    // ============================================================
    // thenCompose - Sequential chaining (flatMap style)
    // Fetch user, then fetch their orders based on user data
    // ============================================================
    public CompletableFuture<String> getUserWithOrders(int userId) {
        return CompletableFuture.supplyAsync(() -> fetchUserData(userId), executor)
        .thenCompose(user -> CompletableFuture.supplyAsync(() -> {
            try { return user + " -> " + fetchOrderData(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor));
    }

    // ============================================================
    // thenCombine - Parallel execution, combine results
    // Fetch user and orders in parallel, then merge
    // ============================================================
    public CompletableFuture<String> getUserAndOrdersCombined(int userId) {
        CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> fetchUserData(userId), executor);

        CompletableFuture<String> ordersFuture = CompletableFuture.supplyAsync(() -> {
            try { return fetchOrderData(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        return userFuture.thenCombine(ordersFuture, (user, orders) -> user + " | " + orders);
    }

    // ============================================================
    // thenApply vs thenApplyAsync - Executor control
    // ============================================================
    public CompletableFuture<String> withExecutorControl(int userId) {
        ExecutorService customExecutor = Executors.newFixedThreadPool(2);

        return CompletableFuture.supplyAsync(() -> fetchUserData(userId), executor)
        // thenApply - runs on same thread as previous stage
        .thenApply(user -> user.toUpperCase())
        // thenApplyAsync - runs on custom executor
        .thenApplyAsync(user -> user + " [processed]", customExecutor)
        // thenApplyAsync without executor - uses ForkJoinPool.commonPool()
        .thenApplyAsync(user -> user + " [final]");
    }

    // ============================================================
    // Full pipeline: compose + combine + error handling
    // ============================================================
    public CompletableFuture<UserDashboard> getFullDashboard(int userId) {
        CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> {
            return fetchUserData(userId);
        }, executor);

        // Compose: after user, fetch orders
        CompletableFuture<String> ordersFuture = userFuture.thenComposeAsync(user ->
            CompletableFuture.supplyAsync(() -> {
                try { return fetchOrderData(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
            }, executor)
        , executor);

        // Parallel: fetch recommendations independently
        CompletableFuture<String> recsFuture = CompletableFuture.supplyAsync(() -> {
            try { return fetchRecommendations(userId); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }, executor);

        // Combine all three
        return userFuture
            .thenCombine(ordersFuture, (user, orders) -> new String[]{user, orders})
            .thenCombine(recsFuture, (arr, recs) -> new UserDashboard(arr[0], arr[1], recs))
            .exceptionally(ex -> new UserDashboard("Error", ex.getMessage(), "N/A"));
    }

    // ============================================================
    // cfDemo: supplyAsync + combine + compose with parallel tasks
    // task1, task2, task3 run in parallel → task4 aggregates results
    // ============================================================
    public void cfDemo() throws ExecutionException, InterruptedException {
        // task1, task2, task3 run in parallel
        CompletableFuture<String> task1 = CompletableFuture.supplyAsync(() -> {
            sleep(100);
            return "Result1";
        }, executor);

        CompletableFuture<String> task2 = CompletableFuture.supplyAsync(() -> {
            sleep(150);
            return "Result2";
        }, executor);

        CompletableFuture<String> task3 = CompletableFuture.supplyAsync(() -> {
            sleep(200);
            // Uncomment to test error handling:
            // if (true) throw new RuntimeException("Task3 failed");
            return "Result3";
        }, executor);

        CompletableFuture<String> task4 = CompletableFuture.supplyAsync(() -> {
            sleep(200);
            // Uncomment to test error handling:
            // if (true) throw new RuntimeException("Task3 failed");
            return "Result3";
        }, executor);

        // Single chain: combine all parallel tasks, then compose task4
        task1
            .thenCombine(task2, (r1, r2) -> r1 + " + " + r2)
            .thenCombine(task3, (r12, r3) -> r12 + " + " + r3)
            .thenCompose(this::processTask)
            .exceptionally(ex -> "Error: " + ex.getCause().getMessage())
            .get();
    }

    public CompletableFuture<String> processTask(String test) {
        return CompletableFuture.completedFuture(test);
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
