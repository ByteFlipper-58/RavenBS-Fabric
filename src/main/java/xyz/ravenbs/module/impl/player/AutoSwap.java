package xyz.ravenbs.module.impl.player;

import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import xyz.ravenbs.platform.item.ItemBridge;

public class AutoSwap extends Module {
    public AutoSwap() {
        super("AutoSwap", ModuleCategory.player);
    }

    // Usually triggered on attack (Left click or Killaura).
    // Hook into attack or update loop?
    // If we are holding left click on an entity, swap to sword.
    
    @Override
    public void onUpdate() {
        if (mc.player == null || mc.options == null) {
            return;
        }

        if (mc.options.attackKey.isPressed() && mc.targetedEntity instanceof LivingEntity) {
            swapToWeapon();
        }
    }
    
    public void swapToWeapon() {
        int slot = -1;
        double bestDamage = getAttackDamage(mc.player.getMainHandStack());
        
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (!ItemBridge.isMeleeWeapon(stack)) {
                continue;
            }

            double damage = getAttackDamage(stack);
            if (damage > bestDamage) {
                bestDamage = damage;
                slot = i;
            }
        }
        
        if (slot != -1 && xyz.ravenbs.platform.inventory.InventoryBridge.getSelectedSlot(mc.player.getInventory()) != slot) {
            xyz.ravenbs.platform.inventory.InventoryBridge.setSelectedSlot(mc.player.getInventory(), slot);
        }
    }

    private double getAttackDamage(ItemStack stack) {
        return ItemBridge.getAttackDamageBonus(stack);
    }
}
