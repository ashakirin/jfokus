package org.demo.concurrency.blocking;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BlockingServiceController {
    @GetMapping("/data")
    public String getBlockingData() throws InterruptedException {
        Thread.sleep(200);
        return "test data";
    }
}
