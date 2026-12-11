package dev.travelboy.firmapost.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.mail.MailInfo;
import dev.travelboy.firmapost.registry.FPDataComponents;
import dev.travelboy.firmapost.registry.FPItems;

/**
 * A burlap parcel tied with twine: up to six stacks plus an optional note. Use it to unwrap: the items go to the
 * player's inventory (or drop if it is full), and a note comes out as a letter. Parcels cannot go inside other
 * containers. Based on Mighty Mail's PackageItem (MrCrayfish, MIT).
 */
public class ParcelItem extends Item {
    public ParcelItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(NonNullList<ItemStack> items, @Nullable String message, @Nullable String sender) {
        ItemStack stack = new ItemStack(FPItems.PARCEL.get());
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        stack.set(FPDataComponents.MAIL_INFO.get(), MailInfo.of(message, sender));
        return stack;
    }

    public static ItemContainerContents contents(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        MailInfo info = stack.get(FPDataComponents.MAIL_INFO.get());
        if (info != null) {
            info.sender().ifPresent(s -> lines.add(Component.translatable(FirmaPost.key("gui", "from"), s).withStyle(ChatFormatting.GRAY)));
            if (info.message().isPresent()) lines.add(Component.translatable(FirmaPost.key("gui", "parcel_note")).withStyle(ChatFormatting.GRAY));
        }
        long count = contents(stack).nonEmptyStream().count();
        lines.add(Component.translatable(FirmaPost.key("gui", "parcel_count"), count).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(FirmaPost.key("gui", "parcel_open")).withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.0F, 0.9F + 0.2F * level.random.nextFloat());
            List<ItemStack> out = new ArrayList<>();
            contents(stack).nonEmptyItemsCopy().forEach(out::add);
            MailInfo info = stack.get(FPDataComponents.MAIL_INFO.get());
            if (info != null && info.message().isPresent()) {
                out.add(LetterItem.create(info.message().get(), info.sender().orElse(null)));
            }
            stack.shrink(1); // the hand slot is now free and may take the first unwrapped stack
            for (ItemStack s : out) {
                if (!player.getInventory().add(s)) player.drop(s, false);
            }
            // The caller puts the returned stack in the hand, so return what is there now, not EMPTY,
            // or the first unwrapped stack would be overwritten and lost.
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, true);
    }
}
