package org.demo.concurrency.servicewebflux;

import org.demo.concurrency.servicewebflux.WebFluxService.Click;
import org.demo.concurrency.servicewebflux.WebFluxService.User;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RestController
public class WebFluxController {
    private WebFluxService webFluxService;

    public WebFluxController(WebFluxService webFluxService) {
        this.webFluxService = webFluxService;
    }

    public record Presentation(String name, double note){}

    @GetMapping("/webflux")
    public Mono<Presentation> mebFlux() {
        //return Mono.fromCallable(() -> new Presentation("test", webFluxService.cpuBurn()));
        return webFluxService.callExternalService()
                .map(s -> new Presentation(s, 1.0));
    }
}
