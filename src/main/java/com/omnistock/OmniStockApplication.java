package com.omnistock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@Modulithic
public class OmniStockApplication {

    public static void main(String[] args) {
        SpringApplication.run(OmniStockApplication.class, args);
    }
}
