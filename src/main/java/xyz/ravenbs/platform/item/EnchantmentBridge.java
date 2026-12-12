package xyz.ravenbs.platform.item;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;

/** Version-independent access to the enchantments used by combat HUD calculations. */
public final class EnchantmentBridge {
    public enum Kind {
        PROTECTION,
        BLAST_PROTECTION,
        PROJECTILE_PROTECTION,
        UNBREAKING,
        SHARPNESS,
        FIRE_ASPECT,
        KNOCKBACK
    }

    private EnchantmentBridge() {
    }

    public static int getLevel(ItemStack stack, Kind kind) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        //? if >=1.21.11 {
        /*net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment> key = switch (kind) {
            case PROTECTION -> Enchantments.PROTECTION;
            case BLAST_PROTECTION -> Enchantments.BLAST_PROTECTION;
            case PROJECTILE_PROTECTION -> Enchantments.PROJECTILE_PROTECTION;
            case UNBREAKING -> Enchantments.UNBREAKING;
            case SHARPNESS -> Enchantments.SHARPNESS;
            case FIRE_ASPECT -> Enchantments.FIRE_ASPECT;
            case KNOCKBACK -> Enchantments.KNOCKBACK;
        };
        for (it.unimi.dsi.fastutil.objects.Object2IntMap.Entry<net.minecraft.registry.entry.RegistryEntry<net.minecraft.enchantment.Enchantment>> entry
                : stack.getEnchantments().getEnchantmentEntries()) {
            if (entry.getKey().matchesKey(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
        *///?} else {
        return switch (kind) {
            case PROTECTION -> EnchantmentHelper.getLevel(Enchantments.PROTECTION, stack);
            case BLAST_PROTECTION -> EnchantmentHelper.getLevel(Enchantments.BLAST_PROTECTION, stack);
            case PROJECTILE_PROTECTION -> EnchantmentHelper.getLevel(Enchantments.PROJECTILE_PROTECTION, stack);
            case UNBREAKING -> EnchantmentHelper.getLevel(Enchantments.UNBREAKING, stack);
            case SHARPNESS -> EnchantmentHelper.getLevel(Enchantments.SHARPNESS, stack);
            case FIRE_ASPECT -> EnchantmentHelper.getLevel(Enchantments.FIRE_ASPECT, stack);
            case KNOCKBACK -> EnchantmentHelper.getLevel(Enchantments.KNOCKBACK, stack);
        };
        //?}
    }
}
