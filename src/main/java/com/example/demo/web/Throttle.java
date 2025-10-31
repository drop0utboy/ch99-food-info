// path: ./src/main/java/com/example/demo/web/Throttle.java
package com.example.demo.web;

import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class Throttle {
    private final AtomicLong last = new AtomicLong(0);
    public void sleepAtLeast(long millis) {
        long now = System.currentTimeMillis();
        long prev = last.getAndSet(now);
        long wait = millis - (now - prev);
        if (wait > 0) {
            try { Thread.sleep(wait); } catch (InterruptedException ignored) {}
        }
    }
}
