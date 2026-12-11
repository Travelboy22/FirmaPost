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
import dev.travelboy.firmapost.block.MailboxBlock;

/**
 * KubeJS block type {@code firmapost:mailbox}: a new mailbox that works like the built-in ones (naming, flag,
 * queue, limits) with its own textures. In a startup script:
 * <pre>{@code
 * StartupEvents.registry('block', event => {
 *   event.create('gilded_mailbox', 'firmapost:mailbox')
 *     .displayName('Gilded Mailbox')
 *     .planks('minecraft:block/dark_oak_planks')   // box and lid
 *     .log('minecraft:block/dark_oak_log')         // post and door
 *     .iron('tfc:block/metal/smooth/gold')         // bands, hinges, latch
 *     .flag('tfc:block/metal/smooth/silver')       // the flag
 *   event.create('basalt_capsa', 'firmapost:mailbox').roman()  // Roman model: stone chest on a column
 *     .displayName('Basalt Capsa')
 *     .stone('tfc:block/rock/smooth/basalt')
 *     .bricks('tfc:block/rock/bricks/basalt')
 *     .bronze('tfc:block/metal/smooth/black_bronze')
 * })
 * }</pre>
 * Add a recipe in a server script as usual. The block is tagged {@code #firmapost:mailboxes} and mineable with an axe.
 */
public class MailboxBlockBuilder extends BlockBuilder {
    protected transient String planks = "tfc:block/wood/planks/oak";
    protected transient String log = "tfc:block/wood/log/oak";
    protected transient String iron = "tfc:block/metal/smooth/wrought_iron";
    protected transient String flag = "tfc:block/metal/smooth/copper";
    protected transient String slot = "minecraft:block/coal_block";

    protected transient boolean roman;

    public MailboxBlockBuilder(ResourceLocation id) {
        super(id);
        hardness(2.0f);
        resistance(3.0f);
        soundType(SoundType.WOOD);
        notSolid();
        tagBoth(new ResourceLocation[]{FirmaPost.id("mailboxes")});
        tagBlock(new ResourceLocation[]{BlockTags.MINEABLE_WITH_AXE.location()});
    }

    /** Texture of the box and lid. */
    public MailboxBlockBuilder planks(String texture) { planks = texture; return this; }
    /** Texture of the post and door. */
    public MailboxBlockBuilder log(String texture) { log = texture; return this; }
    /** Texture of the metal bands, hinges and latch. */
    public MailboxBlockBuilder iron(String texture) { iron = texture; return this; }
    /** Texture of the flag. */
    public MailboxBlockBuilder flag(String texture) { flag = texture; return this; }
    /** Texture of the letter slot. */
    public MailboxBlockBuilder slot(String texture) { slot = texture; return this; }

    /**
     * Uses the Roman model instead (stone, bronze fittings) and stone sound and mining. Set the textures with
     * {@code stone}, {@code bricks} and {@code bronze}; default granite.
     */
    public MailboxBlockBuilder roman() {
        roman = true;
        planks = "tfc:block/rock/smooth/granite";
        log = "tfc:block/rock/bricks/granite";
        iron = "tfc:block/metal/smooth/bronze";
        soundType(SoundType.STONE);
        tagBlock(new ResourceLocation[]{BlockTags.MINEABLE_WITH_PICKAXE.location(), FirmaPost.id("roman_boxes")});
        tagItem(new ResourceLocation[]{FirmaPost.id("roman_boxes")});
        return this;
    }

    /** Roman model: the smooth stone of the body (same as planks). */
    public MailboxBlockBuilder stone(String texture) { planks = texture; return this; }
    /** Roman model: the brick plinth and door (same as log). */
    public MailboxBlockBuilder bricks(String texture) { log = texture; return this; }
    /** Roman model: the bronze fittings (same as iron). */
    public MailboxBlockBuilder bronze(String texture) { iron = texture; return this; }

    @Override
    public Block createObject() {
        return roman ? new dev.travelboy.firmapost.block.RomanMailboxBlock(createProperties()) : new MailboxBlock(createProperties());
    }

    protected ResourceLocation model(String suffix) {
        return id.withPath(p -> "block/" + p + suffix);
    }

    @Override
    protected void generateBlockState(VariantBlockStateGenerator bs) {
        String[] facings = {"north", "east", "south", "west"};
        for (int i = 0; i < 4; i++) {
            int y = i * 90;
            bs.variant("facing=" + facings[i] + ",has_mail=false", v -> v.model(model("")).y(y));
            bs.variant("facing=" + facings[i] + ",has_mail=true", v -> v.model(model("_mail")).y(y));
        }
    }

    @Override
    protected void generateBlockModels(KubeAssetGenerator gen) {
        String template = roman ? "roman_mailbox_template" : "mailbox_template";
        gen.blockModel(id, m -> textures(m, template));
        gen.blockModel(id.withPath(p -> p + "_mail"), m -> textures(m, template + "_mail"));
    }

    protected void textures(ModelGenerator m, String template) {
        m.parent(FirmaPost.id("block/" + template));
        m.texture(roman ? "stone" : "planks", planks);
        m.texture(roman ? "bricks" : "log", log);
        m.texture(roman ? "bronze" : "iron", iron);
        m.texture("flag", flag);
        m.texture("slot", slot);
        m.texture("particle", planks);
    }

    @Override
    protected void generateItemModel(ModelGenerator m) {
        m.parent(model(""));
    }
}
