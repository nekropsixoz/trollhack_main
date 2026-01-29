package sweetie.evaware.client.features.modules.movement.speed.modes;

import lombok.Getter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import sweetie.evaware.api.module.setting.BooleanSetting;
import sweetie.evaware.api.module.setting.SliderSetting;
import sweetie.evaware.api.utils.player.MoveUtil;
import sweetie.evaware.api.utils.player.PlayerUtil;
import sweetie.evaware.client.features.modules.movement.speed.SpeedMode;

import java.util.function.Supplier;

public class SpeedAresMine extends SpeedMode {
    @Override
    public String getName() {
        return "AresMine";
    }

    // Settings for the AresMine mode
    @Getter private final SliderSetting boxExpand = new SliderSetting("Box Expand").value(0.5f).range(0.1f, 2.0f).step(0.1f);
    @Getter private final SliderSetting elytraBoxExpand = new SliderSetting("Elytra Box Expand").value(1.0f).range(0.1f, 3.0f).step(0.1f);
    @Getter private final BooleanSetting armorStands = new BooleanSetting("Armor Stands").value(true);
    @Getter private final SliderSetting setbackThreshold = new SliderSetting("Setback Threshold").value(1000f).range(500f, 5000f).step(100f);

    private long lastSetbackTime = 0;
    private boolean isPostPhase = false;

    public SpeedAresMine(Supplier<Boolean> condition) {
        boxExpand.setVisible(condition);
        elytraBoxExpand.setVisible(condition);
        armorStands.setVisible(condition);
        setbackThreshold.setVisible(condition);
        
        addSettings(boxExpand, elytraBoxExpand, armorStands, setbackThreshold);
    }

    @Override
    public void onUpdate() {
        // Simulate the post-phase detection
        isPostPhase = !isPostPhase;
        
        // Update setback time simulation (in a real implementation, this would come from anticheat detection)
        if (Math.random() < 0.01) { // 1% chance per tick to simulate a setback
            lastSetbackTime = System.currentTimeMillis();
        }
    }

    @Override
    public void onTravel() {
        // Check if it's post-phase and enough time has passed since last setback
        if (isPostPhase && (System.currentTimeMillis() - lastSetbackTime) > setbackThreshold.getValue() && MoveUtil.isMoving()) {
            int collisions = 0;
            float currentBoxExpand = mc.player.isGliding() ? elytraBoxExpand.getValue() : boxExpand.getValue();

            // Count entity collisions
            for (Entity entity : mc.world.getEntities()) {
                if (entity != mc.player) {
                    // Check if it's an armor stand and if we should include them
                    if (entity instanceof ArmorStandEntity && !armorStands.getValue()) {
                        continue;
                    }
                    
                    // Check if it's a valid entity type (living entity or boat)
                    if (entity instanceof LivingEntity || entity instanceof BoatEntity) {
                        // Check bounding box intersection
                        if (mc.player.getBoundingBox().expand(currentBoxExpand).intersects(entity.getBoundingBox())) {
                            collisions++;
                        }
                    }
                }
            }

            // Apply motion based on collisions
            if (collisions > 0) {
                double[] motion = MoveUtil.forward(0.08 * collisions);
                mc.player.addVelocity(motion[0], 0.0, motion[1]);
            }
        }
        
        // Apply target suction (this would be implemented based on the specific requirement)
        applyTargetSuction();
    }

    private void applyTargetSuction() {
        // Placeholder for target suction logic
        // This would typically pull the player towards nearby targets
        // Implementation would depend on the specific requirements
    }
}