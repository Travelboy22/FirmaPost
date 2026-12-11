package dev.travelboy.firmapost.registry;

import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.block.MailboxBlock;
import dev.travelboy.firmapost.block.PostBoxBlock;
import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;
import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;

/**
 * One block entity type for all mailboxes and one for all post boxes. They accept any {@link MailboxBlock} or
 * {@link PostBoxBlock}, not a fixed list, so boxes registered later by KubeJS startup scripts work too.
 */
public final class FPBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FirmaPost.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<MailboxBlockEntity>> MAILBOX = TYPES.register("mailbox",
        () -> new BlockEntityType<>(MailboxBlockEntity::new, Set.of(), null) {
            @Override
            public boolean isValid(BlockState state) {
                return state.getBlock() instanceof MailboxBlock;
            }
        });

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<PostBoxBlockEntity>> POST_BOX = TYPES.register("post_box",
        () -> new BlockEntityType<>(PostBoxBlockEntity::new, Set.of(), null) {
            @Override
            public boolean isValid(BlockState state) {
                return state.getBlock() instanceof PostBoxBlock;
            }
        });

    private FPBlockEntities() {}
}
