package dev.travelboy.firmapost.client.screen;

import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import dev.travelboy.firmapost.FirmaPost;

/** Small window with one text box, used to name a mailbox after placing it or to rename it. From Mighty Mail (MIT). */
public class TextInputScreen extends Screen {
    private static final ResourceLocation WINDOW_SPRITE = FirmaPost.id("window");
    private static final int WIDTH = 160;
    private static final int HEIGHT = 72;

    private final Component hint;
    private final int maxLength;
    private final Consumer<String> callback;
    private EditBox editBox;
    private Button acceptButton;
    private String input = "";

    public TextInputScreen(Component title, Component hint, int maxLength, Consumer<String> callback) {
        super(title);
        this.hint = hint;
        this.maxLength = maxLength;
        this.callback = callback;
    }

    /** Text the box starts with, such as the mailbox's current name. Call before the screen opens. */
    public void setInitialValue(String value) {
        this.input = value == null ? "" : value;
    }

    @Override
    protected void init() {
        int x = (this.width - WIDTH) / 2;
        int y = (this.height - HEIGHT) / 2;
        this.editBox = this.addRenderableWidget(new EditBox(this.font, x + 6, y + 20, WIDTH - 12, 20, this.hint));
        this.editBox.setMaxLength(this.maxLength);
        this.editBox.setHint(this.hint);
        this.editBox.setResponder(s -> {
            this.input = s;
            this.acceptButton.active = !s.isBlank();
        });
        int half = (WIDTH - 12) / 2 - 2;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).pos(x + 6, y + 45).size(half, 20).build());
        this.acceptButton = this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.accept()).pos(x + half + 10, y + 45).size(half, 20).build());
        this.editBox.setValue(this.input);
        this.editBox.setHighlightPos(0); // an existing name starts selected, so typing replaces it
        this.acceptButton.active = !this.input.isBlank();
        this.setInitialFocus(this.editBox);
    }

    private void accept() {
        if (!this.input.isBlank()) {
            this.callback.accept(this.input.strip());
            this.onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && this.acceptButton.active) {
            this.accept();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blitSprite(WINDOW_SPRITE, (this.width - WIDTH) / 2, (this.height - HEIGHT) / 2, WIDTH, HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, this.title, (this.width - WIDTH) / 2 + 6, (this.height - HEIGHT) / 2 + 7, 0x404040, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
