package sweetie.evaware.client.ui.widget.overlay;

import net.minecraft.client.util.math.MatrixStack;
import sweetie.evaware.api.utils.color.UIColors;
import sweetie.evaware.api.utils.render.RenderUtil;
import sweetie.evaware.client.ui.widget.Widget;

import java.awt.Color;

public class XYZWidget extends Widget {
    public XYZWidget() {
        super(10f, 10f);
    }

    @Override
    public String getName() {
        return "Coords";
    }

    @Override
    public void render(MatrixStack ms) {
        float x = getDraggable().getX();
        float y = getDraggable().getY();
        float p = scaled(3f);
        float fS = scaled(6f);
        float gap = scaled(2f);

        String title = "coords";
        String xStr = "x: " + (int) mc.player.getX();
        String yStr = "y: " + (int) mc.player.getY();
        String zStr = "z: " + (int) mc.player.getZ();

        float titleW = getSemiBoldFont().getWidth(title, fS);
        float xW = getMediumFont().getWidth(xStr, fS);
        float yW = getMediumFont().getWidth(yStr, fS);
        float zW = getMediumFont().getWidth(zStr, fS);
        float maxW = Math.max(titleW, Math.max(xW, Math.max(yW, zW))) + p * 2;

        float h = fS * 4 + gap * 3 + p * 2;

        RenderUtil.RECT.draw(ms, x, y, maxW, h, 2f, new Color(0, 0, 0, 120));
        RenderUtil.RECT.draw(ms, x, y, maxW, fS + p * 2, 2f, new Color(0, 0, 0, 120));
        RenderUtil.RECT.draw(ms, x, y, maxW, scaled(1f), 0, UIColors.primary());

        getSemiBoldFont().drawText(ms, title, x + p, y + p, fS, Color.WHITE);

        float contentY = y + fS + p * 2 + gap;
        getMediumFont().drawText(ms, xStr, x + p, contentY, fS, Color.WHITE);
        contentY += fS + gap;
        getMediumFont().drawText(ms, yStr, x + p, contentY, fS, Color.WHITE);
        contentY += fS + gap;
        getMediumFont().drawText(ms, zStr, x + p, contentY, fS, Color.WHITE);

        getDraggable().setWidth(maxW);
        getDraggable().setHeight(h);
    }

    @Override
    public void render(sweetie.evaware.api.event.events.render.Render2DEvent.Render2DEventData event) {

    }
}
