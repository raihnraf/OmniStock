package com.omnistock.inventory.config;

import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.ApplicationModule.Type;

@ApplicationModule(type = Type.CLOSED, allowedDependencies = {"shared"})
public class InventoryModuleConfig {
}
