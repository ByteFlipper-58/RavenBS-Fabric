package xyz.ravenbs.module.impl.render;

import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import xyz.ravenbs.module.setting.impl.ButtonSetting;
import xyz.ravenbs.utility.RenderUtils;
import xyz.ravenbs.utility.Utils;
import xyz.ravenbs.platform.render.WorldRenderFrame;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;

public class Tracers extends Module {
    private ButtonSetting showInvis;
    private ButtonSetting showTeammates;
    
    public Tracers() {
        super("Tracers", ModuleCategory.render);
        this.registerSetting(showInvis = new ButtonSetting("Show invis", true));
        this.registerSetting(showTeammates = new ButtonSetting("Show teammates", true));
    }

    @Override
    public void onRenderWorld(WorldRenderFrame context) {
        if (mc.world == null || mc.player == null) return;

        for (Entity entity : mc.world.getEntities()) {
            if (entity instanceof PlayerEntity && entity != mc.player) {
                PlayerEntity player = (PlayerEntity) entity;
                
                if (!showInvis.isToggled() && player.isInvisible()) continue;
                if (!showTeammates.isToggled() && Utils.isTeamMate(player)) continue;
                
                Vec3d targetPos = player.getBoundingBox().getCenter();
                
                // Color logic
                Color color = Utils.isTeamMate(player) ? Color.GREEN : Color.RED;
                if (player.isInvisible()) color = Color.YELLOW;
                
                RenderUtils.drawTracerLine(context, targetPos, color);
            }
        }
    }
}
