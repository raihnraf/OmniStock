package com.omnistock;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import static org.assertj.core.api.Assertions.assertThatCode;

class ModuleVerificationTest {

    @Test
    void moduleBoundariesAreValid() {
        assertThatCode(() -> ApplicationModules.of(OmniStockApplication.class).verify())
                .doesNotThrowAnyException();
    }
}
