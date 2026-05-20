package com.omnistock.shared.config;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

public class CurrentOutletContext {

    private static final ThreadLocal<Set<UUID>> outletIdsHolder = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> adminHolder = new ThreadLocal<>();

    private CurrentOutletContext() {
    }

    public static void setOutletIds(Set<UUID> outletIds) {
        outletIdsHolder.set(outletIds != null ? Set.copyOf(outletIds) : Collections.emptySet());
    }

    public static Set<UUID> getOutletIds() {
        return outletIdsHolder.get() != null ? outletIdsHolder.get() : Collections.emptySet();
    }

    public static void setAdmin(boolean isAdmin) {
        adminHolder.set(isAdmin);
    }

    public static boolean isAdmin() {
        return Boolean.TRUE.equals(adminHolder.get());
    }

    public static void clear() {
        outletIdsHolder.remove();
        adminHolder.remove();
    }
}
