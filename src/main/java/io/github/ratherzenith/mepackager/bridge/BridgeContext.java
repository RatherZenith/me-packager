package io.github.ratherzenith.mepackager.bridge;

import java.util.List;
import java.util.function.Supplier;

import com.simibubi.create.content.logistics.packager.PackagingRequest;

/**
 * Marks the call stack as a Create logistics-network operation, so that the
 * ME-backed inventory is only visible to the logistics network and never to
 * the packager's own (redstone / button / computer) behaviour.
 */
public final class BridgeContext {

    private static final ThreadLocal<Integer> LOGISTICS_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<List<PackagingRequest>> ACTIVE_REQUESTS = new ThreadLocal<>();

    private BridgeContext() {
    }

    public static <T> T inLogistics(Supplier<T> action) {
        LOGISTICS_DEPTH.set(LOGISTICS_DEPTH.get() + 1);
        try {
            return action.get();
        } finally {
            int depth = LOGISTICS_DEPTH.get() - 1;
            if (depth <= 0)
                LOGISTICS_DEPTH.remove();
            else
                LOGISTICS_DEPTH.set(depth);
        }
    }

    public static void runInLogistics(Runnable action) {
        inLogistics(() -> {
            action.run();
            return null;
        });
    }

    public static void inAttempt(List<PackagingRequest> requests, Runnable action) {
        ACTIVE_REQUESTS.set(requests);
        try {
            action.run();
        } finally {
            ACTIVE_REQUESTS.remove();
        }
    }

    public static boolean isLogistics() {
        return LOGISTICS_DEPTH.get() > 0;
    }

    public static List<PackagingRequest> activeRequests() {
        return ACTIVE_REQUESTS.get();
    }
}
