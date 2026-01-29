package sweetie.evaware.client.features.modules.movement;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import sweetie.evaware.api.event.EventListener;
import sweetie.evaware.api.event.Listener;
import sweetie.evaware.api.event.events.client.TickEvent;
import sweetie.evaware.api.module.Category;
import sweetie.evaware.api.module.Module;
import sweetie.evaware.api.module.ModuleRegister;
import sweetie.evaware.api.module.setting.SliderSetting;
import sweetie.evaware.api.module.setting.BooleanSetting;
import sweetie.evaware.api.system.interfaces.QuickImports;

@ModuleRegister(name = "BoatNoClip", category = Category.MOVEMENT)
public class BoatNoClipModule extends Module implements QuickImports {

    private final SliderSetting boatUpSpeed = new SliderSetting("Up Speed").value(0.4f).range(0.05f, 5.0f).step(0.05f);
    private final SliderSetting boatDownSpeed = new SliderSetting("Down Speed").value(0.4f).range(0.05f, 5.0f).step(0.05f);
    private final SliderSetting boatHorizontalSpeed = new SliderSetting("Horizontal Speed").value(0.6f).range(0.05f, 5.0f).step(0.05f);
    private final BooleanSetting autoMount = new BooleanSetting("Auto Mount").value(true);
    private final BooleanSetting antiStuck = new BooleanSetting("Anti Stuck").value(true);
    private final SliderSetting phaseMultiplier = new SliderSetting("Phase Multiplier").value(0.25f).range(0.1f, 1.0f).step(0.05f);

    public BoatNoClipModule() {
        addSettings(boatUpSpeed, boatDownSpeed, boatHorizontalSpeed, autoMount, antiStuck, phaseMultiplier);
    }

    @Override
    public void onEnable() {
        print("§a[§dTROLLHACK§a] §7BoatNoClip §aactivated");
    }

    @Override
    public void onDisable() {
        if (mc.player != null && mc.player.getVehicle() instanceof BoatEntity boat) {
            boat.noClip = false;
            boat.setNoGravity(false);
        }
        print("§c[§dTROLLHACK§c] §7BoatNoClip §cdeactivated");
    }

    @Override
    public void onEvent() {
        EventListener tickEvent = TickEvent.getInstance().subscribe(new Listener<>(event -> {
            handleTick();
        }));
        
        addEvents(tickEvent);
    }
    
    private void handleTick() {
        if (mc.player == null || mc.world == null) return;

        Entity entity = mc.player.getVehicle();
        if (!(entity instanceof BoatEntity boat)) {
            if (autoMount.getValue()) {
                findAndMountBoat();
            }
            return;
        }

        // Enable noclip and disable gravity
        boat.noClip = true;
        boat.setNoGravity(true);
        
        // Disable sneak key press
        mc.options.sneakKey.setPressed(false);

        // Calculate movement speeds
        boolean insideBlock = isInsideSolidBlock();
        double horizontalSpeed = insideBlock ? boatHorizontalSpeed.getValue() * phaseMultiplier.getValue() : boatHorizontalSpeed.getValue();
        
        // Sync boat rotation with player
        boat.setYaw(mc.player.getYaw());
        boat.prevYaw = boat.getYaw();

        // Calculate movement vectors
        double motionX = 0;
        double motionY = 0;
        double motionZ = 0;

        float yaw = boat.getYaw();
        double rad = Math.toRadians(yaw);

        // Vertical movement
        if (mc.options.jumpKey.isPressed()) {
            motionY += boatUpSpeed.getValue();
        }
        if (mc.options.backKey.isPressed()) {
            motionY -= boatDownSpeed.getValue();
        }

        // Horizontal movement
        if (mc.options.forwardKey.isPressed()) {
            motionX -= MathHelper.sin((float) rad) * horizontalSpeed;
            motionZ += MathHelper.cos((float) rad) * horizontalSpeed;
        }
        if (mc.options.leftKey.isPressed()) {
            motionX -= MathHelper.cos((float) rad) * horizontalSpeed;
            motionZ -= MathHelper.sin((float) rad) * horizontalSpeed;
        }
        if (mc.options.rightKey.isPressed()) {
            motionX += MathHelper.cos((float) rad) * horizontalSpeed;
            motionZ += MathHelper.sin((float) rad) * horizontalSpeed;
        }

        // Apply velocity
        Vec3d velocity = new Vec3d(motionX, motionY, motionZ);
        boat.setVelocity(velocity);

        // Anti-stuck mechanism
        if (antiStuck.getValue() && isStuckInBlocks(boat)) {
            boat.setPosition(boat.getX(), boat.getY() + 0.1, boat.getZ());
        }
    }

    private void findAndMountBoat() {
        if (mc.world == null || mc.player == null) return;
        
        mc.world.getEntities().forEach(entity -> {
            if (entity instanceof BoatEntity boat && !boat.hasPassengers() && 
                boat.distanceTo(mc.player) < 5.0f) {
                mc.player.startRiding(boat, true);
            }
        });
    }

    private boolean isInsideSolidBlock() {
        if (mc.player == null || mc.world == null) return false;

        Box box = mc.player.getBoundingBox().expand(0.001D);
        BlockPos.Mutable mutablePos = new BlockPos.Mutable();

        for (double x = box.minX; x <= box.maxX; x += 0.5) {
            for (double y = box.minY; y <= box.maxY; y += 0.5) {
                for (double z = box.minZ; z <= box.maxZ; z += 0.5) {
                    mutablePos.set(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z));
                    BlockState state = mc.world.getBlockState(mutablePos);
                    
                    if (state.isSolid() && state.getCollisionShape(mc.world, mutablePos).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isStuckInBlocks(Entity entity) {
        if (entity == null || mc.world == null) return false;
        
        Box box = entity.getBoundingBox().contract(0.1D);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        
        for (double x = box.minX; x <= box.maxX; x += 0.3) {
            for (double y = box.minY; y <= box.maxY; y += 0.3) {
                for (double z = box.minZ; z <= box.maxZ; z += 0.3) {
                    pos.set(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z));
                    BlockState state = mc.world.getBlockState(pos);
                    
                    if (state.isSolid() && !state.getCollisionShape(mc.world, pos).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}