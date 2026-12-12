package xyz.ravenbs.platform.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.entity.player.PlayerEntity;
import java.util.List;

/** Compatibility access to item categories and equipment attributes. */
public final class ItemBridge {
    private ItemBridge() {
    }

    public static boolean isMeleeWeapon(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES);
    }

    /** Returns the item's attack-damage modifier, excluding the player's base damage. */
    public static double getAttackDamageBonus(ItemStack stack) {
        final double[] damage = {0.0};
        //? if >=1.21.11 {
        /*stack.applyAttributeModifiers(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(EntityAttributes.ATTACK_DAMAGE)) {
                damage[0] += modifier.value();
            }
        });
        *///?} else {
        for (EntityAttributeModifier modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(EntityAttributes.GENERIC_ATTACK_DAMAGE)) {
            damage[0] += modifier.getValue();
        }
        //?}
        return damage[0];
    }

    public static boolean isArmor(ItemStack stack) {
        //? if >=1.21.11 {
        /*return stack.get(net.minecraft.component.DataComponentTypes.EQUIPPABLE) != null
                && getArmorSlot(stack) != null;
        *///?} else {
        return stack.getItem() instanceof net.minecraft.item.ArmorItem;
        //?}
    }

    public static EquipmentSlot getArmorSlot(ItemStack stack) {
        //? if >=1.21.11 {
        /*net.minecraft.component.type.EquippableComponent equippable =
                stack.get(net.minecraft.component.DataComponentTypes.EQUIPPABLE);
        if (equippable == null) {
            return null;
        }
        EquipmentSlot slot = equippable.slot();
        return slot.isArmorSlot() ? slot : null;
        *///?} else {
        if (stack.getItem() instanceof net.minecraft.item.ArmorItem) {
            return ((net.minecraft.item.ArmorItem) stack.getItem()).getSlotType();
        }
        return null;
        //?}
    }

    public static int getArmorProtection(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !isArmor(stack)) {
            return -1;
        }
        //? if >=1.21.11 {
        /*EquipmentSlot slot = getArmorSlot(stack);
        final double[] armor = {0.0};
        stack.applyAttributeModifiers(slot, (attribute, modifier) -> {
            if (attribute.equals(EntityAttributes.ARMOR)) {
                armor[0] += modifier.value();
            }
        });
        return (int) Math.round(armor[0]);
        *///?} else {
        return ((net.minecraft.item.ArmorItem) stack.getItem()).getProtection();
        //?}
    }

    public static List<ItemStack> getArmorItems(PlayerEntity player) {
        return List.of(
                player.getEquippedStack(EquipmentSlot.FEET),
                player.getEquippedStack(EquipmentSlot.LEGS),
                player.getEquippedStack(EquipmentSlot.CHEST),
                player.getEquippedStack(EquipmentSlot.HEAD)
        );
    }

    /** Armor inventory order: feet=0, legs=1, chest=2, head=3. */
    public static ItemStack getArmorStack(PlayerEntity player, int index) {
        return switch (index) {
            case 0 -> player.getEquippedStack(EquipmentSlot.FEET);
            case 1 -> player.getEquippedStack(EquipmentSlot.LEGS);
            case 2 -> player.getEquippedStack(EquipmentSlot.CHEST);
            case 3 -> player.getEquippedStack(EquipmentSlot.HEAD);
            default -> ItemStack.EMPTY;
        };
    }

    public static int getMaxUseTime(ItemStack stack, net.minecraft.entity.LivingEntity user) {
        //? if >=1.21.11 {
        /*return stack.getMaxUseTime(user);
        *///?} else {
        return stack.getMaxUseTime();
        //?}
    }
}
