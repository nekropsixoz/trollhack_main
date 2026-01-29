package sweetie.evaware.client.ui.widget.overlay;

import net.minecraft.client.util.math.MatrixStack;
import sweetie.evaware.api.utils.color.UIColors;
import sweetie.evaware.api.utils.render.RenderUtil;
import sweetie.evaware.client.ui.widget.Widget;

import java.awt.*;
import java.util.Collections;
import java.util.Map;
import java.util.StringJoiner;

public class Watermark2Widget extends Widget {

    public Watermark2Widget() {
        super(5, 5);
    }

    @Override
    public String getName() {
        return "Watermark2";
    }

    @Override
    public void render(MatrixStack ms) {
        String fps = mc.getCurrentFps() + " fps";
        int latency = 0;
        if (mc.getNetworkHandler() != null && mc.player != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) latency = entry.getLatency();
        }
        String server = (mc.getCurrentServerEntry() != null) ? mc.getCurrentServerEntry().address : "singleplayer";

        String content = new StringJoiner("  |  ")
                .add("TROLLHACK")
                .add("github.com/trollhack-dev")
                .add(fps)
                .add(latency + " ms")
                .add("server: " + server)
                .toString();

        float hPadding = 3f;
        float vPadding = 2.5f;
        float fS = scaled(6);
        float textWidth = getMediumFont().getWidth(content, fS);

        float width = textWidth + (hPadding * 2);
        float height = fS + (vPadding * 2);

        float x = getDraggable().getX();
        float y = getDraggable().getY();
        float borderRadius = 4f; // Rounded corners as per memory requirement

        // Background with rounded corners and layered effect
        RenderUtil.BLUR_RECT.draw(ms, x - 2.5f, y - 2.5f, width + 5f, height + 5f, borderRadius, new Color(50, 50, 50, 180));
        RenderUtil.BLUR_RECT.draw(ms, x - 1.5f, y - 1.5f, width + 3f, height + 3f, borderRadius, new Color(50, 50, 50, 255));
        RenderUtil.BLUR_RECT.draw(ms, x - 0.5f, y - 0.5f, width + 1f, height + 1f, borderRadius, new Color(70, 70, 70, 255));
        RenderUtil.BLUR_RECT.draw(ms, x, y, width, height, borderRadius, new Color(12, 12, 12, 255));
        
        // Gradient top border for visual enhancement
        RenderUtil.GRADIENT_RECT.draw(ms,
                x, y, width, 1.2f, borderRadius,
                UIColors.primary(), UIColors.primary(),
                UIColors.secondary(), UIColors.secondary()
        );
        
        // Render text
        getMediumFont().drawText(ms, content, x + hPadding, y + (height / 2f) - (fS / 2f) + 0.5f, fS, Color.WHITE, 0f);
        
        getDraggable().setWidth(width);
        getDraggable().setHeight(height);
    }
}