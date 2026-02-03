package org.demo.concurrency.servicewebflux;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.random.RandomGenerator;

@Service
public class WebFluxService {
    private static long ITERATIONS = 500000L;
    private final WebClient webClient;

    public WebFluxService(@Value("${external.service.url:http://localhost:9080/data}") String externalServiceUrl) {
        this.webClient = WebClient.builder().baseUrl(externalServiceUrl).build();
    }

    public double cpuBurn() {
        double acc = 0;

        RandomGenerator rnd = RandomGenerator.getDefault();
        for (long i = 0; i < ITERATIONS; i++) {
            long arg = rnd.nextLong();
            acc += Math.sqrt(arg) * Math.log(arg + 1);
        }
        return (long) acc;
    }

    public Mono<String> callExternalService() {
        return webClient.get().retrieve().bodyToMono(String.class);
    }

    public Flux<User> getUsers() {
        return Flux.interval(Duration.ofMillis(500))
                .map(i -> new User(i % 3, "User-" + (i % 3)));
    }

    public Flux<Click> getClicks() {
        return Flux.interval(Duration.ofMillis(300))
                .map(i -> new Click(i % 3, "Button-" + i));
    }

    public record User(Long userId, String name){}
    public record Click(Long userId, String button){}
}
