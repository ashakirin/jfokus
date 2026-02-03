package simulations;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;

import java.time.Duration;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class LoadSimulation extends Simulation {

    // Parameters - override via -Dname=... -Durl=... -Dusers=... -Dduration=... -DmaxRequests=...
    String simulationName = System.getProperty("name", "Load Test");
    String baseUrl = System.getProperty("url", "http://localhost:8080/webmvc");
    int users = Integer.getInteger("users", 10);
    int durationSeconds = Integer.getInteger("duration", 60);
    int maxRequests = Integer.getInteger("maxRequests", 0);

    HttpProtocolBuilder httpProtocol = http
        .baseUrl(baseUrl)
        .acceptHeader("application/json");

    ChainBuilder request = exec(http("GET Request").get(""));

    {
        ScenarioBuilder scn;
        
        if (maxRequests > 0) {
            int iterations = Math.max(1, maxRequests / users);
            scn = scenario(simulationName).repeat(iterations).on(request);
        } else {
            scn = scenario(simulationName).during(Duration.ofSeconds(durationSeconds)).on(request);
        }
        
        setUp(scn.injectOpen(atOnceUsers(users))).protocols(httpProtocol);
    }
}
