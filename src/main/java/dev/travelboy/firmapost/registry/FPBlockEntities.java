package dev.travelboy.firmapost.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;
import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;

/** One block entity type for all mailboxes and one for all post boxes, whatever the wood. */
public final class FPBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FirmaPost.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<MailboxBlockEntity>> MAILBOX = TYPES.register("mailbox",
        () -> BlockEntityType.Builder.of(MailboxBlockEntity::new, FPBlocks.allMailboxes()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<PostBoxBlockEntity>> POST_BOX = TYPES.register("post_box",
        () -> BlockEntityType.Builder.of(PostBoxBlockEntity::new, FPBlocks.allPostBoxes()).build(null));

    private FPBlockEntities() {}
}
