package dev.travelboy.firmapost.client.screen;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.mail.MailInfo;

/** Shows a letter on a sheet of paper: the message, then the sender's name at the foot. */
public class LetterScreen extends Screen {
    private static final ResourceLocation PAPER = FirmaPost.id("textures/gui/letter.png");
    private static final int WIDTH = 160;
    private static final int HEIGHT = 200;
    private static final int TEXT_WIDTH = 130;

    private final MailInfo info;
    private List<FormattedCharSequence> lines = List.of();

    public LetterScreen(MailInfo info) {
        super(Component.translatable(FirmaPost.key("gui", "letter")));
        this.info = info;
    }

    @Override
    protected void init() {
        this.lines = this.font.split(Component.literal(this.info.message().orElse("")), TEXT_WIDTH);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
            .pos((this.width - 98) / 2, this.top() + HEIGHT + 4).size(98, 20).build());
    }

    /** Top of the page; the page and the button under it are centred together so both fit on small screens. */
    private int top() {
        return Math.max(2, (this.height - HEIGHT - 24) / 2);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(PAPER, (this.width - WIDTH) / 2, this.top(), 0, 0, WIDTH, HEIGHT, 256, 256);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int x = (this.width - TEXT_WIDTH) / 2;
        int y = this.top() + 14;
        int bottom = this.top() + HEIGHT - 26;
        for (FormattedCharSequence line : this.lines) {
            if (y > bottom - 9) break;
            graphics.drawString(this.font, line, x, y, 0x3B2A1A, false);
            y += 10;
        }
        this.info.sender().ifPresent(s -> {
            Component from = Component.translatable(FirmaPost.key("gui", "signed"), s);
            graphics.drawString(this.font, from, x + TEXT_WIDTH - this.font.width(from), bottom + 4, 0x5A4632, false);
        });
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
