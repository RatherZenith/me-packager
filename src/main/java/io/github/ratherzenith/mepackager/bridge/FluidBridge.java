package io.github.ratherzenith.mepackager.bridge;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.IdentityHashMap;
import java.util.Map;

import com.google.common.primitives.Ints;
import com.simibubi.create.content.logistics.packager.InventorySummary;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge.Endpoint;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** No hard links to Fluid Logistics. Only the optional fluid packager implements Marker. */
public final class FluidBridge {
    public interface Marker {}

    private static final Map<IGrid, InventorySummary> CACHE = new IdentityHashMap<>();

    private FluidBridge() {}

    static void invalidate(IGrid grid) { CACHE.remove(grid); }
    static void clear() { CACHE.clear(); }

    // Resolve the public 1.3.1+ API once, only on the first actual ME fluid operation.
    private static final class Api {
        static final MethodHandle KEY, FLUID, SNAPSHOT;
        static {
            try {
                var lookup = MethodHandles.publicLookup();
                String api = "com.yision.fluidlogistics.api.packager.";
                Class<?> types = Class.forName(api + "PackageResourceTypes");
                Class<?> snapshot = Class.forName(api + "ResourcePackager$Snapshot");
                KEY = lookup.findStatic(types, "createFluidKey", MethodType.methodType(ItemStack.class, FluidStack.class));
                FLUID = lookup.findStatic(types, "getFluid", MethodType.methodType(FluidStack.class, ItemStack.class));
                SNAPSHOT = lookup.findConstructor(snapshot,
                    MethodType.methodType(void.class, Object.class, InventorySummary.class))
                    .asType(MethodType.methodType(Object.class, Object.class, InventorySummary.class));
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }

    public static Object snapshot(IGrid grid) throws Throwable {
        InventorySummary result = CACHE.get(grid);
        if (result == null) {
            result = new InventorySummary();
            for (var entry : grid.getStorageService().getCachedInventory()) {
                if (!(entry.getKey() instanceof AEFluidKey key) || entry.getLongValue() <= 0)
                    continue;
                ItemStack carrier = (ItemStack) Api.KEY.invokeExact(key.toStack(1));
                if (!carrier.isEmpty())
                    result.add(carrier, Ints.saturatedCast(entry.getLongValue()));
            }
            CACHE.put(grid, result);
        }
        // Their Snapshot copies the summary and compares storage identities by reference.
        return Api.SNAPSHOT.invokeExact((Object) grid, result);
    }

    public static int extract(Endpoint endpoint, ItemStack carrier, int limit, boolean simulate) throws Throwable {
        if (limit <= 0 || carrier.isEmpty())
            return 0;
        FluidStack fluid = (FluidStack) Api.FLUID.invokeExact(carrier);
        if (fluid.isEmpty())
            return 0;
        // Both Forge AE2 and Fluid Logistics use mB; retain the complete fluid tag.
        long actual = endpoint.storage().extract(AEFluidKey.of(fluid), limit,
            Actionable.ofSimulate(simulate), IActionSource.empty());
        if (!simulate && actual > 0)
            MEInventoryView.withdrawn(endpoint);
        return Math.toIntExact(actual);
    }
}
