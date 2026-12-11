package dev.travelboy.firmapost.compat.kubejs;

import dev.latvian.mods.kubejs.block.BlockBuilder;
import dev.latvian.mods.kubejs.client.ModelGenerator;
import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.block.PostBoxBlock;

/**
 * KubeJS block type {@code firmapost:post_box}: a new post box with its own textures. In a startup script:
 * <pre>{@code
 * StartupEvents.registry('block', event => {
 *   event.create('stone_post_box', 'firmapost:post_box')
 *     .displayName('Stone Post Box')
 *     .planks('tfc:block/rock/smooth/marble')   // box and roof
 *     .log('tfc:block/rock/bricks/marble')      // plinth, pedestal and door
 *     .iron('tfc:block/metal/smooth/bronze')    // straps, slot plate and lock
 * })
 * }</pre>
 * The block is tagged {@code #firmapost:post_boxes} and mineable with an axe.
 */
public class PostBoxBlockBuilder extends BlockBuilder {
    protected transient String planks = "tfc:block/wood/planks/oak";
    protected transient String log = "tfc:block/wood/log/oak";
    protected transient String iron = "tfc:block/metal/smooth/wrought_iron";
    protected transient String slot = "minecraft:block/coal_block";

    public PostBoxBlockBuilder(ResourceLocation id) {
        super(id);
        hardness(2.0f);
        resistance(3.0f);
        soundType(SoundType.WOOD);
        notSolid();
        tagBoth(new ResourceLocation[]{FirmaPost.id("post_boxes")});
        tagBlock(new ResourceLocation[]{BlockTags.MINEABLE_WITH_AXE.location()});
    }

    public PostBoxBlockBuilder planks(String texture) { planks = texture; return this; }
    public PostBoxBlockBuilder log(String texture) { log = texture; return this; }
    public PostBoxBlockBuilder iron(String texture) { iron = texture; return this; }
    public PostBoxBlockBuilder slot(String texture) { slot = texture; return this; }

    @Override
    public Block createObject() {
        return new PostBoxBlock(createProperties());
    }

    @Override
    protected void generateBlockState(VariantBlockStateGenerator bs) {
        String[] facings = {"north", "east", "south", "west"};
        for (int i = 0; i < 4; i++) {
            int y = i * 90;
            bs.variant("facing=" + facings[i], v -> v.model(id.withPath(p -> "block/" + p)).y(y));
        }
    }

    @Override
    protected void generateBlockModels(KubeAssetGenerator gen) {
        gen.blockModel(id, m -> {
            m.parent(FirmaPost.id("block/post_box_template"));
            m.texture("planks", planks);
            m.texture("log", log);
            m.texture("iron", iron);
            m.texture("slot", slot);
            m.texture("particle", planks);
        });
    }

    @Override
    protected void generateItemModel(ModelGenerator m) {
        m.parent(id.withPath(p -> "block/" + p));
    }
}
