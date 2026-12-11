package dev.travelboy.firmapost.registry;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.block.MailboxBlock;
import dev.travelboy.firmapost.block.PostBoxBlock;
import dev.travelboy.firmapost.block.RomanMailboxBlock;
import dev.travelboy.firmapost.block.RomanPostBoxBlock;

/**
 * One mailbox ({@code firmapost:mailbox/<wood>}) and one post box ({@code firmapost:post_box/<wood>}) per wood in
 * {@link Woods#active()}, and a Roman mailbox and post box per TFC rock. The maps keep registration order, which is also the creative tab order.
 */
public final class FPBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(FirmaPost.MOD_ID);

    public static final Map<Woods.Wood, DeferredBlock<MailboxBlock>> MAILBOXES = new LinkedHashMap<>();
    public static final Map<Woods.Wood, DeferredBlock<PostBoxBlock>> POST_BOXES = new LinkedHashMap<>();
    /** Roman boxes per TFC rock: {@code firmapost:roman_mailbox/<rock>} and {@code firmapost:roman_post_box/<rock>}. */
    public static final Map<String, DeferredBlock<RomanMailboxBlock>> ROMAN_MAILBOXES = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<RomanPostBoxBlock>> ROMAN_POST_BOXES = new LinkedHashMap<>();

    static {
        for (Woods.Wood wood : Woods.active()) {
            MAILBOXES.put(wood, BLOCKS.register("mailbox/" + wood.name(), () -> new MailboxBlock(props())));
            POST_BOXES.put(wood, BLOCKS.register("post_box/" + wood.name(), () -> new PostBoxBlock(props())));
        }
        for (String rock : Woods.ROCKS) {
            ROMAN_MAILBOXES.put(rock, BLOCKS.register("roman_mailbox/" + rock, () -> new RomanMailboxBlock(stoneProps())));
            ROMAN_POST_BOXES.put(rock, BLOCKS.register("roman_post_box/" + rock, () -> new RomanPostBoxBlock(stoneProps())));
        }
    }

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion();
    }

    private static BlockBehaviour.Properties stoneProps() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F, 6.0F).sound(SoundType.STONE).noOcclusion();
    }

    private FPBlocks() {}
}
