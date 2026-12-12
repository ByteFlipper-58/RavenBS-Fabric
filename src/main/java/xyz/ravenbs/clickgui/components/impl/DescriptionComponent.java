package xyz.ravenbs.clickgui.components.impl;

import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import xyz.ravenbs.clickgui.components.Component;
import xyz.ravenbs.module.setting.impl.DescriptionSetting;

public class DescriptionComponent extends Component {
    private final DescriptionSetting setting;
    private final ModuleComponent parent;
    private int offset;

    public DescriptionComponent(DescriptionSetting setting, ModuleComponent parent, int offset) {
        this.setting = setting;
        this.parent = parent;
        this.offset = offset;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        CategoryComponent category = parent.getParent();
        int x = category.getCurrentX();
        int y = category.getCurrentY() + category.height + parent.getOffset() + this.offset - category.getCurrentScrollY();
        int width = category.getCurrentWidth();
        int height = 12;

        if (!category.isRowVisible(y, height)) {
            return;
        }

        context.fill(x, y, x + width, y + height, new Color(0, 0, 0, 140).getRGB());
        context.drawText(MinecraftClient.getInstance().textRenderer, setting.getLocalizedName(), x + 4, y + 2, Color.GRAY.getRGB(), true);
    }

    @Override
    public int getHeight() {
        return 12;
    }

    @Override
    public void setOffset(int offset) {
        this.offset = offset;
    }
}
