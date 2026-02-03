package org.jfokus.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
public class WebMvcController {
    private final WebMvcService webMvcService;
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    public WebMvcController(WebMvcService webMvcService) {
        this.webMvcService = webMvcService;
    }


    @GetMapping("/webmvc")
    public Presentation webMvcLoad() {
        String v = webMvcService.callExternalService();
        return new Presentation(v, 1.0);
    }

    public record Presentation(String name, double note){};
}

