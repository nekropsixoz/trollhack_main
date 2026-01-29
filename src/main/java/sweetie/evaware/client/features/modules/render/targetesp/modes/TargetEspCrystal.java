package sweetie.evaware.client.features.modules.render.targetesp.modes;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector4i;
import sweetie.evaware.api.event.events.render.Render3DEvent;
import sweetie.evaware.api.system.files.FileUtil;
import sweetie.evaware.api.utils.color.ColorUtil;
import sweetie.evaware.api.utils.color.UIColors;
import sweetie.evaware.api.utils.math.MathUtil;
import sweetie.evaware.client.features.modules.render.targetesp.TargetEspMode;

public class TargetEspCrystal extends TargetEspMode {
    private float animationProgress = 0f;
    private Identifier glowTexture = FileUtil.getImage("particles/glow");

    @Override
    public void onUpdate() {
        updateTarget();
        animationProgress = (float) showAnimation.getValue();
    }

    @Override
    public void onRender3D(Render3DEvent.Render3DEventData event) {
        if (currentTarget == null || !canDraw()) return;
        
        renderCrystals(event);
    }

    private void renderCrystals(Render3DEvent.Render3DEventData event) {
        float alpha = this.animationProgress;
        if (alpha <= 0.0F) return;

        float easedAnim = easeOutCubic(alpha);
        float tickDelta = mc.getRenderTickCounter().getTickDelta(true);

        var camera = mc.getEntityRenderDispatcher().camera;
        double renderX = getTargetX() - camera.getPos().x;
        double renderY = getTargetY() - camera.getPos().y;
        double renderZ = getTargetZ() - camera.getPos().z;

        float time = (mc.player.age + tickDelta) * 6.0f;
        float entityHeight = currentTarget.getHeight();
        float entityWidth = currentTarget.getWidth();
        float halfWidth = entityWidth * 0.5f;

        MatrixStack matrices = event.matrixStack();
        matrices.push();
        matrices.translate(renderX, renderY, renderZ);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        int crystalCount = 14;
        for (int i = 0; i < crystalCount; i++) {
            float seed1 = (float) Math.sin(i * 1.7f + 0.3f) * 0.5f + 0.5f;
            float seed2 = (float) Math.cos(i * 2.3f + 0.7f) * 0.5f + 0.5f;
            float seed3 = (float) Math.sin(i * 3.1f + 1.1f) * 0.5f + 0.5f;
          
            float angleOffset = i * (360f / crystalCount) + seed1 * 12f;
            float angle = time + angleOffset;
            float radius = halfWidth + 0.25f + seed3 * 0.15f;
          
            float x = radius * (float) Math.cos(Math.toRadians(angle));
            float z = radius * (float) Math.sin(Math.toRadians(angle));
            float y = seed2 * entityHeight;

            float crystalScale = 0.18f * easedAnim;

            int color = getThemeColorAngle(i * 26);
          
            drawCrystalB(matrices, camera, x, y, z, crystalScale * 3.6f, color, alpha * 0.3f);
        }

        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        for (int i = 0; i < crystalCount; i++) {
            float seed1 = (float) Math.sin(i * 1.7f + 0.3f) * 0.5f + 0.5f;
            float seed2 = (float) Math.cos(i * 2.3f + 0.7f) * 0.5f + 0.5f;
            float seed3 = (float) Math.sin(i * 3.1f + 1.1f) * 0.5f + 0.5f;
          
            float angleOffset = i * (360f / crystalCount) + seed1 * 12f;
            float angle = time + angleOffset;
            float radius = halfWidth + 0.25f + seed3 * 0.15f;
          
            float x = radius * (float) Math.cos(Math.toRadians(angle));
            float z = radius * (float) Math.sin(Math.toRadians(angle));
            float y = seed2 * entityHeight;

            float crystalScale = 0.18f * easedAnim;
            float dirAngle = angle;

            int color = getThemeColorAngle(i * 26);
          
            drawCrystalH(buffer, matrices, x, y, z, crystalScale, dirAngle, color, alpha * 0.7f);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        matrices.pop();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void drawCrystalB(MatrixStack matrices, net.minecraft.client.render.Camera camera,
                                  float x, float y, float z, float size, int color, float alpha) {
        MatrixStack tempMatrix = new MatrixStack();
        tempMatrix.multiplyPositionMatrix(matrices.peek().getPositionMatrix());
        tempMatrix.translate(x, y, z);
        tempMatrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
        tempMatrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
      
        MatrixStack.Entry entry = tempMatrix.peek().copy();
      
        int alphaValue = (int) (alpha * 255);
        int finalColor = (color & 0x00FFFFFF) | (alphaValue << 24);
        Vector4i vColor = new Vector4i(finalColor, finalColor, finalColor, finalColor);
      
        // Draw glow effect similar to CubeFly
        float[] colorArray = {
            ((finalColor >> 16) & 0xFF) / 255.0f,
            ((finalColor >> 8) & 0xFF) / 255.0f,
            (finalColor & 0xFF) / 255.0f,
            (finalColor >>> 24) / 255.0f
        };
        drawGlowEffect(tempMatrix, size, colorArray);
    }

    private void drawGlowEffect(MatrixStack matrixStack, float size, float[] color) {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
            GlStateManager.SrcFactor.SRC_ALPHA, 
            GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SrcFactor.ONE, 
            GlStateManager.DstFactor.ZERO
        );
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, glowTexture);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        
        Matrix4f matrix = matrixStack.peek().getPositionMatrix();
        float half = size;
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        
        buffer.vertex(matrix, -half, -half, 0).texture(0, 0).color(color[0], color[1], color[2], color[3]);
        buffer.vertex(matrix, -half, half, 0).texture(0, 1).color(color[0], color[1], color[2], color[3]);
        buffer.vertex(matrix, half, half, 0).texture(1, 1).color(color[0], color[1], color[2], color[3]);
        buffer.vertex(matrix, half, -half, 0).texture(1, 0).color(color[0], color[1], color[2], color[3]);
        
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private void drawCrystalH(BufferBuilder buffer, MatrixStack matrices,
                                       float x, float y, float z, float scale,
                                       float yaw, int color, float alpha) {
        matrices.push();
        matrices.translate(x, y, z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw + 90f));
        matrices.scale(scale, scale, scale);

        MatrixStack.Entry entry = matrices.peek();

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = (int) (180 * alpha);

        int rL = Math.min(255, (int)(r * 1.3f));
        int gL = Math.min(255, (int)(g * 1.3f));
        int bL = Math.min(255, (int)(b * 1.3f));

        int rD = (int)(r * 0.6f);
        int gD = (int)(g * 0.6f);
        int bD = (int)(b * 0.6f);

        float w = 0.5f;
        float h = 1.0f;

        drawTriangle(buffer, entry, 0, 0, h, -w, 0, 0, 0, w, 0, rL, gL, bL, a);
        drawTriangle(buffer, entry, 0, 0, h, 0, w, 0, w, 0, 0, rL, gL, bL, a);
        drawTriangle(buffer, entry, 0, 0, h, w, 0, 0, 0, -w, 0, r, g, b, a);
        drawTriangle(buffer, entry, 0, 0, h, 0, -w, 0, -w, 0, 0, r, g, b, a);

        drawTriangle(buffer, entry, 0, 0, -h, 0, w, 0, -w, 0, 0, rD, gD, bD, a);
        drawTriangle(buffer, entry, 0, 0, -h, w, 0, 0, 0, w, 0, rD, gD, bD, a);
        drawTriangle(buffer, entry, 0, 0, -h, 0, -w, 0, w, 0, 0, rD, gD, bD, a);
        drawTriangle(buffer, entry, 0, 0, -h, -w, 0, 0, 0, -w, 0, rD, gD, bD, a);

        matrices.pop();
    }

    private void drawTriangle(BufferBuilder buffer, MatrixStack.Entry entry,
                              float x1, float y1, float z1,
                              float x2, float y2, float z2,
                              float x3, float y3, float z3,
                              int r, int g, int b, int a) {
        buffer.vertex(entry, x1, y1, z1).color(r, g, b, a);
        buffer.vertex(entry, x2, y2, z2).color(r, g, b, a);
        buffer.vertex(entry, x3, y3, z3).color(r, g, b, a);
    }

    private int getThemeColorAngle(int angle) {
        return UIColors.gradient(angle).getRGB();
    }

    private float easeOutCubic(float t) {
        return 1.0f - (float) Math.pow(1.0f - t, 3);
    }
}