package dev.travelboy.firmapost.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.client.ClientHooks;
import dev.travelboy.firmapost.mail.MailInfo;
import dev.travelboy.firmapost.registry.FPDataComponents;
import dev.travelboy.firmapost.registry.FPItems;

/**
 * A folded paper letter: a message and its sender, written at a post box. Use it to read it on a page; it is kept
 * afterwards. A blank letter (from the creative tab) has nothing to read.
 */
public class LetterItem extends Item {
    public LetterItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(@Nullable String message, @Nullable String sender) {
        ItemStack stack = new ItemStack(FPItems.LETTER.get());
        stack.set(FPDataComponents.MAIL_INFO.get(), MailInfo.of(message, sender));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        MailInfo info = stack.get(FPDataComponents.MAIL_INFO.get());
        if (info != null) {
            info.sender().ifPresent(s -> lines.add(Component.translatable(FirmaPost.key("gui", "from"), s).withStyle(ChatFormatting.GRAY)));
            if (info.message().isPresent()) lines.add(Component.translatable(FirmaPost.key("gui", "letter_read")).withStyle(ChatFormatting.YELLOW));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        MailInfo info = stack.get(FPDataComponents.MAIL_INFO.get());
        if (info == null || info.message().isEmpty()) return InteractionResultHolder.pass(stack);
        if (level.isClientSide()) ClientHooks.openLetterScreen(info);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
