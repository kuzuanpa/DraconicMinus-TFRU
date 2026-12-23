package ru.nanolive.draconicplus.common.fusioncrafting.tiles;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import ru.nanolive.draconicplus.common.fusioncrafting.ICraftingInjector;
import ru.nanolive.draconicplus.common.fusioncrafting.ITransactionalFusionRecipe;
import ru.nanolive.draconicplus.common.fusioncrafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;

/** Server-side, one core, one run. Never serialize ownership or issue items from snapshots. */
final class FusionSession {
    private final TileFusionCraftingCore core;
    private final ITransactionalFusionRecipe recipe;
    private final ItemStack input;
    private final List<Seat> seats = new ArrayList<>();
    private final long cost;

    private static final class Seat {
        final TileCraftingInjector injector;
        final int x, y, z, tier;
        final ItemStack material;

        Seat(TileCraftingInjector injector) {
            this.injector = injector;
            x = injector.xCoord;
            y = injector.yCoord;
            z = injector.zCoord;
            tier = injector.getPedestalTier();
            material = injector.getStackInPedestal().copy();
        }

        boolean valid(World world, TileFusionCraftingCore owner) {
            return world.blockExists(x, y, z) && world.getTileEntity(x, y, z) == injector
                    && !injector.isInvalid() && injector.lockedBy(owner) && injector.getPedestalTier() == tier
                    && ItemStack.areItemStacksEqual(material, injector.getStackInPedestal());
        }
    }

    FusionSession(TileFusionCraftingCore core, ITransactionalFusionRecipe recipe) {
        this.core = core;
        this.recipe = recipe;
        input = core.getStackInCore(0).copy();
        cost = recipe.getIngredientEnergyCost();
    }

    boolean begin() {
        if (cost < 300 || cost > Integer.MAX_VALUE) return false;
        for (ICraftingInjector pedestal : core.getInjectors()) {
            if (!(pedestal instanceof TileCraftingInjector)) return false;
            TileCraftingInjector injector = (TileCraftingInjector) pedestal;
            if (injector.getStackInPedestal() == null) {
                injector.setCraftingInventory(null);
                continue;
            }
            if (injector.getPedestalTier() < recipe.getRecipeTier() || !injector.lock(core)) return false;
            seats.add(new Seat(injector));
        }
        if (seats.isEmpty() || seats.size() != recipe.getRecipeIngredients().size()) return false;
        core.pedestals.clear();
        for (Seat seat : seats) core.pedestals.add(seat.injector);
        return valid();
    }

    boolean valid() {
        World world = core.getWorldObj();
        if (core.activeRecipe != recipe || core.getEnergyCost() != cost || !RecipeManager.FUSION_REGISTRY.contains(recipe)
                || core.isInvalid() || !world.blockExists(core.xCoord, core.yCoord, core.zCoord)
                || world.getTileEntity(core.xCoord, core.yCoord, core.zCoord) != core
                || !ItemStack.areItemStacksEqual(input, core.getStackInCore(0))
                || core.getStackInCore(1) != null || core.pedestals.size() != seats.size()) return false;
        for (int i = 0; i < seats.size(); i++) {
            Seat seat = seats.get(i);
            if (core.pedestals.get(i) != seat.injector || !seat.valid(world, core)) return false;
        }
        return true;
    }

    int chargeProgress() {
        long lowest = cost;
        for (Seat seat : seats) lowest = Math.min(lowest, seat.injector.getInjectorCharge());
        return (int) (lowest * 1000 / cost);
    }

    boolean commit() {
        if (!valid() || chargeProgress() != 1000) return false;
        ITransactionalFusionRecipe.Result result = recipe.prepareCraft(core);
        if (result == null || result.output == null || result.output.stackSize != 1
                || result.remainders == null || result.remainders.length != seats.size()
                || !valid() || chargeProgress() != 1000) return false;
        for (ItemStack remainder : result.remainders) {
            if (remainder != null && (remainder.getItem() == null || remainder.stackSize < 1
                    || remainder.stackSize > Math.min(64, remainder.getMaxStackSize()))) return false;
        }
        // Publish all inventory changes before notifying any neighbours or automation.
        core.inventoryStacks[0] = null;
        core.inventoryStacks[1] = result.output;
        for (int i = 0; i < seats.size(); i++) seats.get(i).injector.inventoryStacks[0] = result.remainders[i];
        core.markDirty();
        return true;
    }

    void close() {
        for (Seat seat : seats) seat.injector.release(core);
    }
}
