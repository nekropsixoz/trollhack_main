package sweetie.evaware.client.features.modules.movement.noslow.modes;

import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import sweetie.evaware.client.features.modules.movement.noslow.NoSlowMode;

public class NoSlowPolar extends NoSlowMode {
    private int ticksExisted = 0;
    
    @Override
    public String getName() {
        return "Polar";
    }

    @Override
    public void onUpdate() {
        if (mc.player == null || !mc.player.isUsingItem()) return;
        
        ticksExisted = mc.player.age;
        
        if (ticksExisted % 4 == 0) {
            // Send release use item packet
            sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, Direction.DOWN));
            
            // Send interact block packet (equivalent to CPlayerTryUseItemOnBlockPacket)
            Vec3d blockPos = new Vec3d(0, 0, 0);
            BlockHitResult hitResult = new BlockHitResult(blockPos, Direction.DOWN, BlockPos.ORIGIN, false);
            sendPacket(new PlayerInteractBlockC2SPacket(mc.player.getActiveHand(), hitResult, 0));
            
            // Send position packet (equivalent to CPlayerPacket)
            sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(mc.player.isOnGround(), false));
            
            // Handle jump logic
            if (!mc.player.isUsingItem()) {
                if (mc.player.isOnGround()) {
                    mc.player.jump();
                }
                if (ticksExisted == 3) {
                    mc.player.setVelocity(mc.player.getVelocity().x, -0.0784000015258789, mc.player.getVelocity().z);
                }
            }
        }
    }

    @Override
    public void onTick() {
        // Tick counter is handled in onUpdate since we need player.age
    }

    @Override
    public boolean slowingCancel() {
        return true;
    }
}