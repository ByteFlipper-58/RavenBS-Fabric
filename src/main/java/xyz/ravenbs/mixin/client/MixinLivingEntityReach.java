package xyz.ravenbs.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.ravenbs.module.ModuleManager;
import xyz.ravenbs.module.impl.combat.Reach;

/** 1.21+ reach hook; require=0 keeps the mixin inert on legacy targets. */
@Mixin(PlayerEntity.class)
public abstract class MixinLivingEntityReach {
    //? if >=1.21.11 {
    /*
    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true, require = 0)
    private void ravenbs$entityReach(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) {
            return;
        }
        Reach reach = ModuleManager.reach;
        if (reach == null || !reach.isEnabled()) {
            return;
        }
        if (reach.isWeaponOnly() && !xyz.ravenbs.utility.Utils.isHoldingWeapon()) {
            return;
        }
        cir.setReturnValue(Reach.getReach());
    }
    *///?}
}
