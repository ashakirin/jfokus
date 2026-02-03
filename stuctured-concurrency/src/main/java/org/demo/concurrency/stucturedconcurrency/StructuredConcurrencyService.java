package org.demo.concurrency.stucturedconcurrency;

import java.util.List;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.StructuredTaskScope.Subtask;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class StructuredConcurrencyService {

    // Simulated external calls
    private String fetchUserData(int userId) throws InterruptedException {
        Thread.sleep(100);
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
    // Strategy 1: ShutdownOnFailure - All tasks must succeed
    // Use when: You need ALL results, failure of any task fails the whole operation
    // ============================================================
    public record UserDashboard(String user, String orders, String recommendations) {}

    public UserDashboard getAllDataOrFail(int userId) throws InterruptedException {
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.awaitAllSuccessfulOrThrow())) {

            Subtask<String> userTask = scope.fork(() -> fetchUserData(userId));
            Subtask<String> ordersTask = scope.fork(() -> fetchOrderData(userId));
            Subtask<String> recsTask = scope.fork(() -> fetchRecommendations(userId));

            scope.join(); // Waits for all or throws if any fails

            return new UserDashboard(
                    userTask.get(),
                    ordersTask.get(),
                    recsTask.get()
            );
        }
    }

    // ============================================================
    // Strategy 2: ShutdownOnSuccess - First successful result wins
    // Use when: Multiple sources can provide same data, fastest wins
    // ============================================================
    public int getFirstPrice(String product) throws Exception {
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.<Integer>anySuccessfulResultOrThrow())) {

            scope.fork(() -> fetchPriceFromSupplier("SupplierA"));
            scope.fork(() -> fetchPriceFromSupplier("SupplierB"));
            scope.fork(() -> fetchPriceFromSupplier("SupplierC"));

            return scope.join(); // Returns first successful result, cancels others
        }
    }

    // ============================================================
    // Strategy 3: Collect all results (success or failure)
    // Use when: You want partial results even if some tasks fail
    // ============================================================
    public List<String> getAllPricesIgnoringFailures(String product) throws Exception {
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.awaitAll())) {

            Subtask<Integer> priceA = scope.fork(() -> fetchPriceFromSupplier("SupplierA"));
            Subtask<Integer> priceB = scope.fork(() -> fetchPriceFromSupplier("SupplierB"));
            Subtask<Integer> priceC = scope.fork(() -> fetchPriceFromSupplier("SupplierC")); // This one fails

            scope.join(); // Waits for all, does NOT throw on failure

            return Stream.of(priceA, priceB, priceC)
                    .filter(task -> task.state() == Subtask.State.SUCCESS)
                    .map(task -> product + ": $" + task.get())
                    .toList();
        }
    }

    // ============================================================
    // Strategy 4: Custom joiner - All tasks, collect results
    // Use when: Need all results with same return type as a collection
    // ============================================================
    public List<String> fetchAllUserNames(List<Integer> userIds) throws Exception {
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.<String>allSuccessfulOrThrow())) {

            for (int userId : userIds) {
                scope.fork(() -> fetchUserData(userId));
            }

            var result = scope.join();

            return result
                    .map(s -> s.get())
                    .toList();
        }
    }

    // ============================================================
    // Strategy 5: Timeout handling
    // Use when: Tasks must complete within a deadline
    // ============================================================
    public UserDashboard getDataWithTimeout(int userId) throws Exception {
        try (var scope = StructuredTaskScope.open(
                StructuredTaskScope.Joiner.awaitAllSuccessfulOrThrow(),
                cf -> cf.withTimeout(java.time.Duration.ofMillis(500)))) {

            var userTask = scope.fork(() -> fetchUserData(userId));
            var ordersTask = scope.fork(() -> fetchOrderData(userId));
            var recsTask = scope.fork(() -> fetchRecommendations(userId));

            scope.join();

            return new UserDashboard(
                    userTask.get(),
                    ordersTask.get(),
                    recsTask.get()
            );
        }
    }

    // ============================================================
    // Strategy 6: Timeout + partial results (tolerate failures)
    // Use when: Get whatever succeeds within deadline, ignore failures
    // ============================================================
    public List<String> getPricesWithTimeoutIgnoringFailures(String product) throws Exception {
        try (var scope = StructuredTaskScope.open(
                StructuredTaskScope.Joiner.awaitAll(),
                cf -> cf.withTimeout(java.time.Duration.ofMillis(250)))) {

            Subtask<Integer> priceA = scope.fork(() -> fetchPriceFromSupplier("SupplierA"));
            Subtask<Integer> priceB = scope.fork(() -> fetchPriceFromSupplier("SupplierB"));
            Subtask<Integer> priceC = scope.fork(() -> fetchPriceFromSupplier("SupplierC")); // May fail or timeout

            scope.join(); // Waits until timeout or all complete, does NOT throw

            return Stream.of(priceA, priceB, priceC)
                    .filter(task -> task.state() == Subtask.State.SUCCESS)
                    .map(task -> product + ": $" + task.get())
                    .toList();
        }
    }
}
