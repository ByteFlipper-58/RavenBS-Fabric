package xyz.ravenbs.platform.inventory;

import net.minecraft.entity.player.PlayerInventory;

/** Compatibility access to the selected hotbar slot. */
public final class InventoryBridge {
    private InventoryBridge() {
    }

    public static int getSelectedSlot(PlayerInventory inventory) {
        //? if >=1.21.11 {
        /*return inventory.getSelectedSlot();
        *///?} else {
        return inventory.selectedSlot;
        //?}
    }

    public static void setSelectedSlot(PlayerInventory inventory, int slot) {
        //? if >=1.21.11 {
        /*inventory.setSelectedSlot(slot);
        *///?} else {
        inventory.selectedSlot = slot;
        //?}
    }
}
