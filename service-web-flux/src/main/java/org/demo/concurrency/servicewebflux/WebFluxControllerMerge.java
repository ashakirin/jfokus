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
public class WebFluxControllerMerge {
    private WebFluxService webFluxService;

    public WebFluxControllerMerge(WebFluxService webFluxService) {
        this.webFluxService = webFluxService;
    }

    // Stream merging: users + click events joined by userId
    @GetMapping(value = "/webflux/clicks", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<UserActivity> getUserActivity() {
        Flux<User> users = webFluxService.getUsers();
        Flux<Click> clicks = webFluxService.getClicks();

        return users.flatMap(user ->
                clicks.filter(click -> click.userId().equals(user.userId()))
                        .take(Duration.ofMillis(400))
                        .collectList()
                        .map(clickList -> new UserActivity(user.userId(), user.name(),
                                clickList.stream().map(Click::button).toList().toString(),
                                user.name() + " clicked " + clickList.size()))
        );
    }

    public record UserActivity(Long userId, String userName, String button, String description){}
}
