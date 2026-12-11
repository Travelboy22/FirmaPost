package dev.travelboy.firmapost.registry;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.block.MailboxBlock;
import dev.travelboy.firmapost.block.PostBoxBlock;

/**
 * One mailbox ({@code firmapost:mailbox/<wood>}) and one post box ({@code firmapost:post_box/<wood>}) per wood in
 * {@link Woods#active()}. The maps keep registration order, which is also the creative tab order.
 */
public final class FPBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(FirmaPost.MOD_ID);

    public static final Map<Woods.Wood, DeferredBlock<MailboxBlock>> MAILBOXES = new LinkedHashMap<>();
    public static final Map<Woods.Wood, DeferredBlock<PostBoxBlock>> POST_BOXES = new LinkedHashMap<>();

    static {
        for (Woods.Wood wood : Woods.active()) {
            MAILBOXES.put(wood, BLOCKS.register("mailbox/" + wood.name(), () -> new MailboxBlock(props())));
            POST_BOXES.put(wood, BLOCKS.register("post_box/" + wood.name(), () -> new PostBoxBlock(props())));
        }
    }

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion();
    }

    public static Block[] allMailboxes() {
        return MAILBOXES.values().stream().map(DeferredBlock::get).toArray(Block[]::new);
    }

    public static Block[] allPostBoxes() {
        return POST_BOXES.values().stream().map(DeferredBlock::get).toArray(Block[]::new);
    }

    private FPBlocks() {}
}
