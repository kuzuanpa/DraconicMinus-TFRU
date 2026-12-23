package ru.nanolive.draconicplus.common.fusioncrafting;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import ru.nanolive.draconicplus.common.fusioncrafting.tiles.TileFusionCraftingCore;

/** Opt-in: recipes prepare values only. The owning core is the sole writer of all slots. */
public interface ITransactionalFusionRecipe extends IFusionRecipe {
    static int apiVersion() { return 1; }

    /** Return null on failure. The remainders follow the occupied injectors in inventory order. */
    Result prepareCraft(IFusionCraftingInventory inventory);

    /** Optional client hints; these never participate in recipe lookup. */
    default String mismatch(IFusionCraftingInventory inventory) { return null; }
    default String description() { return ""; }

    @Override
    default void craft(IFusionCraftingInventory inventory, World world, BlockPos pos) {
        if (inventory instanceof TileFusionCraftingCore) {
            ((TileFusionCraftingCore) inventory).finishTransaction(this);
        }
    }

    final class Result {
        public final ItemStack output;
        public final ItemStack[] remainders;

        public Result(ItemStack output, ItemStack[] remainders) {
            this.output = output;
            this.remainders = remainders;
        }
    }
}
