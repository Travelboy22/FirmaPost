package dev.travelboy.firmapost.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import dev.travelboy.firmapost.FPConfig;
import dev.travelboy.firmapost.FPTags;
import dev.travelboy.firmapost.api.FPSettings;
import net.minecraft.world.item.ItemStack;
import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;
import dev.travelboy.firmapost.inventory.PostBoxMenu;
import dev.travelboy.firmapost.mail.DeliveryResult;
import dev.travelboy.firmapost.mail.IMailbox;
import dev.travelboy.firmapost.network.FPNetwork;

/**
 * The post box screen. Left: the mailbox list with a search box ("@name" searches owners). Right: the message
 * box, the six parcel slots, the stationery slot on the side tab and the send button. A toast above the window
 * shows the server's answer. From Mighty Mail by MrCrayfish (MIT), with the letter or parcel choice added.
 */
public class PostBoxScreen extends AbstractContainerScreen<PostBoxMenu> {
    private static final ResourceLocation TEXTURE = FirmaPost.id("textures/gui/container/post_box.png");
    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/villager/scroller");
    private static final ResourceLocation SCROLLER_DISABLED = ResourceLocation.withDefaultNamespace("container/villager/scroller_disabled");
    private static final Map<UUID, PlayerInfo> PLAYER_INFO_CACHE = new HashMap<>();

    private static final int SCROLL_SPEED = 5;
    private static final int SCROLL_BAR_WIDTH = 6;
    private static final int SCROLL_BAR_HEIGHT = 27;
    private static final int ENTRY_WIDTH = 85;
    private static final int ENTRY_HEIGHT = 14;
    private static final int LIST_LEFT = 8;
    private static final int LIST_TOP = 34;
    private static final int LIST_HEIGHT = 130;
    private static final int LIST_WIDTH = 85;
    private static final int MAX_VISIBLE = Mth.ceil((double) LIST_HEIGHT / ENTRY_HEIGHT) + 1;
    private static final int RESPONSE_TIME = 100;

    private final List<IMailbox> mailboxes = new ArrayList<>();
    private @Nullable IMailbox selected;
    private EditBox searchBox;
    private String query = "";
    private MultiLineEditBox messageBox;
    private Button sendButton;
    private String message = "";
    private int scroll;
    private int clickedY = -1;
    private @Nullable String responseKey;
    private boolean responseSuccess;
    private int responseTimer;

    public PostBoxScreen(PostBoxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.empty());
        this.imageWidth = 283;
        this.imageHeight = 172;
        this.inventoryLabelX = 113;
        this.inventoryLabelY = this.imageHeight - 93;
        this.updateSearchFilter();
    }

    @Override
    protected void init() {
        super.init();
        this.searchBox = this.addRenderableWidget(new EditBox(this.font, this.leftPos + 8, this.topPos + 18, 92, 12, Component.translatable(FirmaPost.key("gui", "search_mailboxes"))));
        this.searchBox.setHint(Component.translatable(FirmaPost.key("gui", "search")));
        this.searchBox.setResponder(s -> {
            this.query = s;
            this.updateSearchFilter();
            this.scroll(0);
        });
        if (!this.query.isBlank()) this.searchBox.setValue(this.query);

        this.messageBox = this.addRenderableWidget(new MultiLineEditBox(this.font, this.leftPos + 118, this.topPos + 13, 116, 54,
            Component.translatable(FirmaPost.key("gui", "enter_message")), Component.translatable(FirmaPost.key("gui", "message"))) {
            @Override
            protected void renderBorder(GuiGraphics graphics, int x, int y, int width, int height) {}

            @Override
            protected boolean scrollbarVisible() {
                return false;
            }

            /** No "0/300" counter: it would draw over the panel below the message box. */
            @Override
            protected void renderDecorations(GuiGraphics graphics) {}
        });
        this.messageBox.setCharacterLimit(Math.max(1, FPConfig.MAX_MESSAGE_LENGTH.get()));
        this.messageBox.setValueListener(s -> this.message = s);
        if (!this.message.isBlank()) this.messageBox.setValue(this.message);

        this.sendButton = this.addRenderableWidget(new IconButton(this.leftPos + 284, this.topPos + 22, 101, 172, 10, 10, btn -> {
            if (this.selected != null) {
                PacketDistributor.sendToServer(new FPNetwork.SendMail(this.selected.getId(), this.message));
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
            }
        }));
    }

    @Override
    protected void containerTick() {
        if (this.responseKey != null && ++this.responseTimer >= RESPONSE_TIME) this.responseKey = null;
    }

    private boolean isParcel() {
        return this.menu.hasMailItems();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean parcel = this.isParcel();
        // The button says what is still missing, so a greyed-out button never leaves the player guessing.
        String reason = null;
        if (this.selected == null) reason = "hint.pick_mailbox";
        else if (!parcel && this.message.isBlank()) reason = "hint.write_or_add";
        else if (FPSettings.requireStationery()) {
            ItemStack stationery = this.menu.getContainer().getItem(PostBoxBlockEntity.STATIONERY_SLOT);
            if (!stationery.is(parcel ? FPTags.PARCEL_WRAPPING : FPTags.LETTER_PAPER)) reason = parcel ? "hint.needs_wrapping" : "hint.needs_paper";
        }
        this.sendButton.active = reason == null;
        this.sendButton.setTooltip(Tooltip.create(Component.translatable(FirmaPost.key("gui", reason != null ? reason : parcel ? "send_parcel" : "send_letter"))));
        this.searchBox.setTextColor(this.searchBox.getValue().isEmpty() && !this.searchBox.isFocused() ? 0x707070 : 0xE0E0E0);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font, Component.translatable(FirmaPost.key("gui", "mailboxes")), this.titleLabelX, this.titleLabelY, 0xFFE0E0E0, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth + 25, this.imageHeight, 512, 256);

        // Mailbox list
        graphics.enableScissor(this.leftPos + LIST_LEFT, this.topPos + LIST_TOP, this.leftPos + LIST_LEFT + LIST_WIDTH, this.topPos + LIST_TOP + LIST_HEIGHT);
        int scroll = this.clampScroll(this.scroll + this.getDeltaScroll(mouseY));
        int start = Mth.clamp(scroll / ENTRY_HEIGHT, 0, Math.max(0, this.mailboxes.size() - 1));
        int end = Math.min(this.mailboxes.size(), start + MAX_VISIBLE);
        for (int index = start; index < end; index++) {
            int x = this.leftPos + LIST_LEFT;
            int y = this.topPos + LIST_TOP + index * ENTRY_HEIGHT - scroll;
            IMailbox mailbox = this.mailboxes.get(index);
            boolean isSelected = this.selected == mailbox;
            graphics.blit(TEXTURE, x, y, 0, isSelected ? 172 : 186, ENTRY_WIDTH, ENTRY_HEIGHT, 512, 256);
            mailbox.getOwner().ifPresent(profile -> PlayerFaceRenderer.draw(graphics, this.getPlayerInfo(profile).getSkin(), x + 3, y + 3, 8));
            Component name = mailbox.getCustomName().filter(s -> !s.isBlank()).<Component>map(Component::literal)
                .orElse(Component.translatable(FirmaPost.key("gui", "default_mailbox_name")));
            String label = this.font.plainSubstrByWidth(name.getString(), ENTRY_WIDTH - 18);
            if (isSelected) graphics.drawString(this.font, label, x + 15, y + 3, 0xFF3B2A1A, false); // dark on the light row
            else graphics.drawString(this.font, label, x + 15, y + 3, 0xFFFFFFFF);
            if (this.isHovering(x - this.leftPos + 3, y - this.topPos + 3, 8, 8, mouseX, mouseY)) {
                this.setTooltipForNextRenderPass(mailbox.getOwner().map(GameProfile::getName).<Component>map(Component::literal)
                    .orElse(Component.translatable(FirmaPost.key("gui", "unknown_owner"))));
            }
        }
        graphics.disableScissor();

        graphics.blitSprite(this.canScroll() ? SCROLLER : SCROLLER_DISABLED, this.leftPos + LIST_LEFT + LIST_WIDTH + 1,
            this.topPos + LIST_TOP + this.getScrollBarOffset(mouseY), SCROLL_BAR_WIDTH, SCROLL_BAR_HEIGHT);

        // Faint parcel icon in empty mail slots, and paper/burlap hint in the empty stationery slot
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 2; i++) {
                if (this.menu.getContainer().getItem(j * 2 + i).isEmpty()) {
                    graphics.blit(TEXTURE, this.leftPos + 235 + i * 18, this.topPos + 14 + j * 18, 85, 172, 16, 16, 512, 256);
                }
            }
        }
        if (this.menu.getContainer().getItem(PostBoxBlockEntity.STATIONERY_SLOT).isEmpty()) {
            graphics.blit(TEXTURE, this.leftPos + PostBoxMenu.STATIONERY_X, this.topPos + PostBoxMenu.STATIONERY_Y, 112, 172, 16, 16, 512, 256);
            if (this.isHovering(PostBoxMenu.STATIONERY_X, PostBoxMenu.STATIONERY_Y, 16, 16, mouseX, mouseY) && this.menu.getCarried().isEmpty()) {
                this.setTooltipForNextRenderPass(this.split(Component.translatable(FirmaPost.key("gui", "stationery_slot"))));
            }
        }

        this.renderResponse(graphics);

        if (this.isHovering(91, 5, 10, 10, mouseX, mouseY)) {
            List<FormattedCharSequence> help = new ArrayList<>();
            help.add(Component.translatable(FirmaPost.key("gui", "how_to")).withStyle(ChatFormatting.GOLD).getVisualOrderText());
            help.addAll(this.split(Component.translatable(FirmaPost.key("gui", "post_box_info"))));
            this.setTooltipForNextRenderPass(help);
        }
    }

    private List<FormattedCharSequence> split(Component text) {
        return this.font.split(text, 170);
    }

    private void renderResponse(GuiGraphics graphics) {
        if (this.responseKey == null) return;
        Component text = Component.translatable(this.responseKey);
        int contentWidth = this.font.width(text) + 4;
        int toastWidth = 4 + contentWidth + 3;
        int left = this.leftPos + this.imageWidth / 2 - toastWidth / 2;
        int top = this.topPos - 22;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        float frame = this.minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        if (this.responseTimer < 5) {
            pose.translate(0, (5 - (this.responseTimer + frame)) * 5, 0);
        } else if (RESPONSE_TIME - this.responseTimer < 5) {
            pose.translate(0, (5 - (RESPONSE_TIME - (this.responseTimer + frame))) * 5, 0);
        }
        graphics.enableScissor(left, this.topPos - 22, left + toastWidth, this.topPos);
        int u = this.responseSuccess ? 8 : 0;
        graphics.blit(TEXTURE, left, top, u, 200, 4, 18, 512, 256);
        graphics.blit(TEXTURE, left + 4, top, contentWidth, 18, u + 4, 200, 1, 18, 512, 256);
        graphics.blit(TEXTURE, left + 4 + contentWidth, top, u + 5, 200, 3, 18, 512, 256);
        graphics.drawString(this.font, text, left + 6, top + 5, 0xFFFFFFFF, false);
        graphics.disableScissor();
        pose.popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_1) {
            this.setFocused(null);
            if (this.isHovering(LIST_LEFT, LIST_TOP, LIST_WIDTH, LIST_HEIGHT, mouseX, mouseY)) {
                int index = (this.scroll + (int) (mouseY - this.topPos - LIST_TOP)) / ENTRY_HEIGHT;
                if (index >= 0 && index < this.mailboxes.size()) {
                    IMailbox mailbox = this.mailboxes.get(index);
                    this.selected = this.selected != mailbox ? mailbox : null;
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PUT, 1.0F, 1.0F));
                    return true;
                }
            }
            if (this.isHovering(LIST_LEFT + LIST_WIDTH + 1, LIST_TOP + this.getScrollBarOffset((int) mouseY), SCROLL_BAR_WIDTH, SCROLL_BAR_HEIGHT, mouseX, mouseY)) {
                this.clickedY = (int) mouseY;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_1 && this.clickedY >= 0) {
            this.scroll(this.getDeltaScroll((int) mouseY));
            this.clickedY = -1;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** Typed keys go to whichever text box has focus, so E or a number key does not close the screen or swap slots. */
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(key, scan, mods);
        if (this.searchBox.isFocused()) return this.searchBox.keyPressed(key, scan, mods);
        if (this.messageBox.isFocused()) return this.messageBox.keyPressed(key, scan, mods);
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        if (this.isHovering(LIST_LEFT, LIST_TOP, LIST_WIDTH, LIST_HEIGHT, mouseX, mouseY)) {
            this.scroll((int) (-SCROLL_SPEED * dy));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, dx, dy);
    }

    private void scroll(int amount) {
        this.scroll = this.clampScroll(this.scroll + amount);
    }

    private int clampScroll(int value) {
        return Mth.clamp(value, 0, this.getMaxScroll());
    }

    private int getMaxScroll() {
        return Math.max(this.mailboxes.size() * ENTRY_HEIGHT - LIST_HEIGHT, 0);
    }

    private boolean canScroll() {
        return this.getMaxScroll() > 0;
    }

    private int getScrollBarOffset(int mouseY) {
        if (!this.canScroll()) return 0;
        int value = this.clampScroll(this.scroll + this.getDeltaScroll(mouseY));
        return (int) ((LIST_HEIGHT - SCROLL_BAR_HEIGHT) * (value / (double) this.getMaxScroll()));
    }

    private int getDeltaScroll(int mouseY) {
        if (this.clickedY == -1 || !this.canScroll()) return 0;
        double pixelsPerScroll = (double) (LIST_HEIGHT - SCROLL_BAR_HEIGHT) / this.getMaxScroll();
        return (int) ((mouseY - this.clickedY) / pixelsPerScroll);
    }

    private static String nameOf(IMailbox mailbox) {
        return mailbox.getCustomName().filter(s -> !s.isBlank()).orElse("");
    }

    /**
     * Filters by mailbox name, or by owner name when the query starts with "@". Sorted by owner, then named boxes
     * before unnamed ones, then by name.
     */
    private void updateSearchFilter() {
        List<IMailbox> filtered = this.menu.getMailboxes().stream().filter(mailbox -> {
            if (this.query.startsWith("@")) {
                return StringUtils.containsIgnoreCase(mailbox.getOwner().map(GameProfile::getName).orElse("Unknown"), this.query.substring(1));
            }
            String name = nameOf(mailbox);
            return StringUtils.containsIgnoreCase(name.isEmpty() ? "Mailbox" : name, this.query);
        }).sorted(Comparator.comparing((IMailbox m) -> m.getOwner().map(GameProfile::getName).orElse("~"), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(m -> nameOf(m).isEmpty())
            .thenComparing(PostBoxScreen::nameOf, String.CASE_INSENSITIVE_ORDER)).toList();
        this.mailboxes.clear();
        this.mailboxes.addAll(filtered);
    }

    /** Skin for an owner's face: from the connection if they are online, else a cached default-skin entry. */
    private PlayerInfo getPlayerInfo(GameProfile profile) {
        ClientPacketListener connection = this.minecraft.getConnection();
        if (connection != null) {
            PlayerInfo info = connection.getPlayerInfo(profile.getId());
            if (info != null) return info;
        }
        return PLAYER_INFO_CACHE.computeIfAbsent(profile.getId(), id -> new PlayerInfo(profile, false));
    }

    public void showResponse(DeliveryResult result) {
        this.responseSuccess = result.success();
        this.responseKey = result.message();
        this.responseTimer = 0;
    }

    public void clearMessage() {
        this.messageBox.setValue("");
    }

    /** A button showing a small icon from the post box texture; dimmed when inactive. From Mighty Mail (MIT). */
    private static class IconButton extends Button {
        private final int u, v, iconWidth, iconHeight;

        IconButton(int x, int y, int u, int v, int iconWidth, int iconHeight, OnPress onPress) {
            super(x, y, 18, 18, CommonComponents.EMPTY, onPress, DEFAULT_NARRATION);
            this.u = u;
            this.v = v;
            this.iconWidth = iconWidth;
            this.iconHeight = iconHeight;
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            float brightness = this.active ? 1.0F : 0.5F;
            RenderSystem.enableBlend();
            graphics.setColor(brightness, brightness, brightness, this.alpha);
            graphics.blit(TEXTURE, this.getX() + (this.width - this.iconWidth) / 2, this.getY() + (this.height - this.iconHeight) / 2,
                this.u, this.v, this.iconWidth, this.iconHeight, 512, 256);
            RenderSystem.disableBlend();
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
