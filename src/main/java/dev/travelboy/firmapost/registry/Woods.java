package dev.travelboy.firmapost.registry;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.fml.ModList;

/**
 * Every wood that gets a mailbox and a post box. TFC woods always; ArborFirmaCraft and Beneath woods only when
 * those mods are installed (their blocks are not registered otherwise, and their recipes carry a mod_loaded
 * condition). The block models take their planks and log textures straight from the wood's own mod, so the
 * boxes match that wood's TFC look exactly.
 *
 * <p>Keep this list in step with {@code tools/gen_assets.py}, which writes the JSON for each wood.
 */
public final class Woods {
    public record Wood(String modId, String name) {}

    public static final List<String> TFC = List.of(
        "acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir", "hickory", "kapok", "mangrove",
        "maple", "oak", "palm", "pine", "rosewood", "sequoia", "spruce", "sycamore", "white_cedar", "willow");
    public static final List<String> AFC = List.of(
        "araucaria", "baobab", "beech", "cypress", "eucalyptus", "fig", "ginkgo", "hevea", "ipe", "ironwood",
        "mahoe", "mahogany", "teak", "tualang");
    public static final List<String> BENEATH = List.of("crimson", "warped");
    /** TFC rocks: each gets a Roman mailbox and a Roman post box of that stone, with bronze fittings. */
    public static final List<String> ROCKS = List.of(
        "granite", "diorite", "gabbro", "shale", "claystone", "limestone", "conglomerate", "dolomite", "chert", "chalk",
        "rhyolite", "basalt", "andesite", "dacite", "quartzite", "slate", "phyllite", "schist", "gneiss", "marble", "tuff");

    /** The woods to register in this game: TFC plus any installed add-on. */
    public static List<Wood> active() {
        List<Wood> out = new ArrayList<>();
        TFC.forEach(w -> out.add(new Wood("tfc", w)));
        if (ModList.get().isLoaded("afc")) AFC.forEach(w -> out.add(new Wood("afc", w)));
        if (ModList.get().isLoaded("beneath")) BENEATH.forEach(w -> out.add(new Wood("beneath", w)));
        return out;
    }

    private Woods() {}
}
