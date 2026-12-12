package xyz.ravenbs.module.impl.combat;

import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import xyz.ravenbs.platform.item.ItemBridge;

public class AutoWeapon extends Module {
    public AutoWeapon() {
        super("AutoWeapon", ModuleCategory.combat);
    }
    
    // We hook into attack event.
    // Simplest way: check left click mouse button or attack packet.
    
    @Override
    public void onUpdate() {
        if (mc.options.attackKey.isPressed() && mc.targetedEntity instanceof LivingEntity) {
            // Swap to best weapon
            int bestSlot = -1;
            float bestDamage = -1;
            
            for (int i = 0; i < 9; i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isEmpty()) continue;
                
                if (!ItemBridge.isMeleeWeapon(stack)) continue;
                float damage = (float) ItemBridge.getAttackDamageBonus(stack) + 1; // +1 base
                
                // Add enchantments helper if needed, but for simplicity just base damage
                
                if (damage > bestDamage) {
                    bestDamage = damage;
                    bestSlot = i;
                }
            }
            
            if (bestSlot != -1) {
                xyz.ravenbs.platform.inventory.InventoryBridge.setSelectedSlot(mc.player.getInventory(), bestSlot);
            }
        }
    }
}
