package sweetie.evaware.client.features.modules.movement.speed.modes;

import net.minecraft.item.ItemStack;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import sweetie.evaware.api.utils.player.MoveUtil;
import sweetie.evaware.client.features.modules.movement.speed.SpeedMode;

import java.util.function.Supplier;

public class SpeedMetahvh extends SpeedMode {
    @Override
    public String getName() {
        return "Metahvh";
    }

    private float melonBallSpeed = 0.36F;

    public SpeedMetahvh(Supplier<Boolean> condition) {
        // No additional settings needed for this mode
    }

    @Override
    public void onUpdate() {
        if (mc.player == null) return;

        ItemStack offHandItem = mc.player.getOffHandStack();
        StatusEffectInstance speedEffect = mc.player.getStatusEffect(StatusEffects.SPEED);
        StatusEffectInstance slownessEffect = mc.player.getStatusEffect(StatusEffects.SLOWNESS);
        
        String itemName = offHandItem.getName().getString();

        float appliedSpeed = 0;

        if (speedEffect != null) {
            if (speedEffect.getAmplifier() == 2) {
                if (itemName.contains("Ломтик Дыни")) {
                    appliedSpeed = 0.41755F;
                } else {
                    appliedSpeed = melonBallSpeed * 1.155F;
                }
            } else if (speedEffect.getAmplifier() == 1) {
                appliedSpeed = melonBallSpeed;
            }
        } else {
            appliedSpeed = melonBallSpeed * 0.68F;
        }

        if (slownessEffect != null) {
            appliedSpeed *= 0.835f;
        }

        if (!mc.player.isOnGround()) {
            appliedSpeed *= 1.435F;
        }

        MoveUtil.setSpeed(appliedSpeed);
    }
}