package org.jfokus.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
public class WebMvcControllerAsync {
    private final WebMvcService webMvcService;
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    public WebMvcControllerAsync(WebMvcService webMvcService) {
        this.webMvcService = webMvcService;
    }

    // Asynchronous
    // a) CompletableFuture - reactive-style async
    @GetMapping("/webmvc/async/future")
    public CompletableFuture<Presentation> loadGetFuture() {
        return CompletableFuture.supplyAsync(() -> {
            String name = webMvcService.callExternalService();
            return new Presentation(name, 0);
        }, executor);
    }

    // b) Callable - Spring manages async execution
    @GetMapping("/webmvc/async/callable")
    public Callable<Presentation> loadGetCallable() {
        return () -> {
            String name = webMvcService.callExternalService();
            return new Presentation(name, 0);
        };
    }

    // c) DeferredResult - manual async handling, set result from any thread
    @GetMapping("/webmvc/async/deferred")
    public DeferredResult<Presentation> loadGetDeferred() {
        DeferredResult<Presentation> result = new DeferredResult<>();
        executor.execute(() -> {
            String name = webMvcService.callExternalService();
            result.setResult(new Presentation(name, 0));
        });
        return result;
    }

    public record Presentation(String name, double note){};
}

