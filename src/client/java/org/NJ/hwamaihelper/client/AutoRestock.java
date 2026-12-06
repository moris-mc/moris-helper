package org.NJ.hwamaihelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.NJ.hwamaihelper.config.HwamaiMalilibConfig;

import java.util.List;

/** General-use restock, independent of Litematica blueprints. */
public final class AutoRestock {
    private static ItemStack previous = ItemStack.EMPTY;
    private static int previousSlot = -1;

    public static void initialize() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !HwamaiMalilibConfig.HELPER_ENABLED.getBooleanValue()
                || !HwamaiMalilibConfig.AUTO_RESTOCK.getBooleanValue()
                || mc.gui.screen() != null || mc.player.containerMenu != mc.player.inventoryMenu) {
            previous = ItemStack.EMPTY;
            previousSlot = -1;
            return;
        }
        int selected = mc.player.getInventory().getSelectedSlot();
        ItemStack held = mc.player.getMainHandItem();
        if (!held.isEmpty()) {
            previous = held.copy();
            previousSlot = selected;
            return;
        }
        if (previous.isEmpty() || previousSlot != selected) return;
        ItemStack needed = previous.copy();
        previous = ItemStack.EMPTY;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack candidate = mc.player.getInventory().getItem(slot);
            if (candidate.isEmpty() || !ItemStack.isSameItemSameComponents(candidate, needed)) continue;
            if (slot == selected) return;
            // Vanilla inventory click: server validates and performs the swap.
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot,
                    selected, ContainerInput.SWAP, mc.player);
            return;
        }
        // A separate request source keeps this feature independent from blueprint hooks.
        LitematicaRestock.requestMissing(List.of(needed), null, "auto_restock");
    }

    private AutoRestock() {}
}
