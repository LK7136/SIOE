package com.hellmetz.festival.config;

import org.springframework.context.annotation.Bean;
import java.time.Clock;

public class HorlogeConfig {
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
