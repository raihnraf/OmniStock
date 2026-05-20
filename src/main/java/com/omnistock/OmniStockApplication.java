package com.omnistock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@org.springframework.modulith.EnableModulith
public class OmniStockApplication {

    public static void main(String[] args) {
        SpringApplication.run(OmniStockApplication.class, args);
    }
}
