package sweetie.evaware.client.ui.widget.overlay;

import net.minecraft.client.util.math.MatrixStack;
import sweetie.evaware.api.utils.color.UIColors;
import sweetie.evaware.api.utils.render.RenderUtil;
import sweetie.evaware.client.ui.widget.Widget;
import java.awt.*;

public class WatermarkWidget extends Widget {
    public WatermarkWidget() {
        super(3f, 3f);
    }

    @Override
    public String getName() {
        return "Watermark";
    }

    @Override
    public void render(MatrixStack ms) {
        float x = getDraggable().getX();
        float y = getDraggable().getY();
        float p = scaled(2f);
        float fS = scaled(5.5f);
        float lineH = scaled(1f);
        float gap = scaled(2f);

        String text = "TROLLHACK";
        int fps = mc.getCurrentFps();
        int ping = 0;
        if (mc.player != null && mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) != null) {
            ping = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()).getLatency();
        }

        String fpsText = fps + " fps";
        String pingText = ping + " ms";

        float textW = getSemiBoldFont().getWidth(text, fS);
        float fpsW = getMediumFont().getWidth(fpsText, fS);
        float pingW = getMediumFont().getWidth(pingText, fS);
        float totalW = textW + gap + fpsW + gap + pingW + p * 2;
        float bgH = fS + p * 2;
        float totalH = lineH + bgH;

        float bgY = y;
        RenderUtil.BLUR_RECT.draw(ms, x, bgY, totalW, bgH + lineH, 0, new Color(12, 12, 18, 240));

        RenderUtil.GRADIENT_RECT.draw(ms, x, y, totalW, lineH, 0, UIColors.primary(), UIColors.secondary(), UIColors.primary(), UIColors.secondary());

        float textX = x + p;
        float textY = bgY + lineH + p;
        getSemiBoldFont().drawGradientText(ms, text, textX, textY, fS, UIColors.primary(), UIColors.secondary(), textW);

        float fpsX = textX + textW + gap;
        getMediumFont().drawText(ms, fpsText, fpsX, textY, fS, Color.WHITE);

        float pingX = fpsX + fpsW + gap;
        getMediumFont().drawText(ms, pingText, pingX, textY, fS, Color.WHITE);

        getDraggable().setWidth(totalW);
        getDraggable().setHeight(totalH);
    }
}