package com.bancoandinodefomento.transferencias.config;

import com.bancoandinodefomento.transferencias.model.gateways.TransferRepository;
import com.bancoandinodefomento.transferencias.transferstore.InMemoryTransferRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ApplicationBeans {
    @Bean
    Clock applicationClock() {
        return Clock.systemUTC();
    }

    @Bean
    TransferRepository transferRepository(Clock applicationClock) {
        return new InMemoryTransferRepository(applicationClock);
    }
}
