package xyz.ravenbs.module.impl.player;

import xyz.ravenbs.event.PreMotionEvent;
import xyz.ravenbs.event.PostMotionEvent;
import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import xyz.ravenbs.module.setting.impl.ButtonSetting;
import xyz.ravenbs.module.setting.impl.SliderSetting;
import xyz.ravenbs.utility.RotationUtils;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;

public class WaterBucket extends Module {
    private ButtonSetting silentAim;
    private ButtonSetting switchToItem;
    private SliderSetting fallDistance;
    private boolean pendingUse;
    private boolean attemptedThisFall;

    public WaterBucket() {
        super("WaterBucket", ModuleCategory.player);
        this.registerSetting(silentAim = new ButtonSetting("Silent aim", true));
        this.registerSetting(switchToItem = new ButtonSetting("Switch to item", true));
        this.registerSetting(fallDistance = new SliderSetting("Fall distance", 3.0, 1.0, 10.0, 0.5));
    }

    @Override
    public void onPreMotion(PreMotionEvent e) {
        pendingUse = false;
        if (!inPosition()) return;
        if (attemptedThisFall) return;
        
        // Check if we have water bucket
        int slot = findWaterBucket();
        if (slot == -1) return;
        
        // Switch to water bucket
        if (switchToItem.isToggled() && xyz.ravenbs.platform.inventory.InventoryBridge.getSelectedSlot(mc.player.getInventory()) != slot) {
            xyz.ravenbs.platform.inventory.InventoryBridge.setSelectedSlot(mc.player.getInventory(), slot);
        }
        
        // Check if holding water bucket
        if (mc.player.getMainHandStack().getItem() != Items.WATER_BUCKET) return;
        
        // The rotation packet must reach the server before the use-item packet.
        e.setPitch(90.0f);
        pendingUse = true;
    }

    @Override
    public void onPostMotion(PostMotionEvent e) {
        if (!pendingUse) return;
        pendingUse = false;
        if (mc.player == null || mc.interactionManager == null
                || mc.player.getMainHandStack().getItem() != Items.WATER_BUCKET) {
            return;
        }

        float visualPitch = mc.player.getPitch();
        mc.player.setPitch(90.0f);
        HitResult downwardHit = mc.player.raycast(5.0, 1.0f, false);
        if (downwardHit.getType() == HitResult.Type.BLOCK) {
            mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            attemptedThisFall = true;
        }

        if (silentAim.isToggled()) {
            mc.player.setPitch(visualPitch);
        }
    }

    @Override
    public void onPreUpdate() {
        if (mc.player == null || mc.player.isOnGround() || mc.player.isTouchingWater()
                || mc.player.fallDistance < fallDistance.getInput()) {
            attemptedThisFall = false;
            pendingUse = false;
        }
    }

    @Override
    public void onDisable() {
        pendingUse = false;
        attemptedThisFall = false;
    }

    private boolean inPosition() {
        if (mc.player == null) return false;
        return !mc.player.getAbilities().flying &&
               !mc.player.isCreative() &&
               !mc.player.isOnGround() &&
               mc.player.getVelocity().y < -0.5 &&
               !mc.player.isTouchingWater() &&
               mc.player.fallDistance >= fallDistance.getInput();
    }

    private int findWaterBucket() {
        PlayerInventory inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getStack(i).getItem() == Items.WATER_BUCKET) {
                return i;
            }
        }
        return -1;
    }
}
