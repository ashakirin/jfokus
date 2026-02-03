package org.jfokus.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.random.RandomGenerator;

@Service
public class WebMvcService {
    private static long ITERATIONS = 500000L;
    private final RestClient restClient;

    public WebMvcService(@Value("${external.service.url:http://localhost:8081}") String externalServiceUrl) {
        this.restClient = RestClient.builder().baseUrl(externalServiceUrl).build();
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

    public String callExternalService() {
        return restClient.get().retrieve().body(String.class);
    }
}
