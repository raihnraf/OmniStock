package com.omnistock.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = {
    "com.omnistock.shared.repository",
    "com.omnistock.inventory.repository",
    "com.omnistock.costcontrol.repository",
    "com.omnistock.procurement.repository"
})
public class JpaConfig {
}
