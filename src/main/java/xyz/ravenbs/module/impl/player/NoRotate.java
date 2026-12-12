package xyz.ravenbs.module.impl.player;

import xyz.ravenbs.event.ReceivePacketEvent;
import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;

public class NoRotate extends Module {
    public NoRotate() {
        super("NoRotate", ModuleCategory.player);
    }

    @Override
    public void onReceivePacket(ReceivePacketEvent e) {
        if (mc.player == null) {
            return;
        }

        if (e.getPacket() instanceof PlayerPositionLookS2CPacket packet) {
            xyz.ravenbs.platform.network.PacketBridge.preserveRotation(
                    packet, mc.player.getYaw(), mc.player.getPitch());
        }
    }
}
