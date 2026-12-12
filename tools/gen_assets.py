"""Writes the per-wood JSON for Firma Post: blockstates, models, item models, recipes, loot tables, tags,
TFC item sizes and the English lang file. Run from the repo root: python tools/gen_assets.py

The wood lists must match src/main/java/dev/travelboy/firmapost/registry/Woods.java.
Also writes the template models every wood's model points at (mailbox_template, mailbox_template_mail,
post_box_template). Models face north (front at z=0); blockstates turn them.
"""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
MOD = "firmapost"

TFC = ["acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir", "hickory", "kapok", "mangrove",
       "maple", "oak", "palm", "pine", "rosewood", "sequoia", "spruce", "sycamore", "white_cedar", "willow"]
AFC = ["araucaria", "baobab", "beech", "cypress", "eucalyptus", "fig", "ginkgo", "hevea", "ipe", "ironwood",
       "mahoe", "mahogany", "teak", "tualang"]
BENEATH = ["crimson", "warped"]
ROCKS = ["granite", "diorite", "gabbro", "shale", "claystone", "limestone", "conglomerate", "dolomite", "chert", "chalk",
         "rhyolite", "basalt", "andesite", "dacite", "quartzite", "slate", "phyllite", "schist", "gneiss", "marble", "tuff"]
WOODS = [("tfc", w) for w in TFC] + [("afc", w) for w in AFC] + [("beneath", w) for w in BENEATH]

FACING_Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def write(path, data):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def title(name):
    return " ".join(p.capitalize() for p in name.split("_"))


def conditions(mod):
    return [] if mod == "tfc" else [{"type": "neoforge:mod_loaded", "modid": mod}]


def with_conditions(mod, data):
    c = conditions(mod)
    return ({"neoforge:conditions": c} | data) if c else data


IRON = "tfc:block/metal/smooth/wrought_iron"
COPPER = "tfc:block/metal/smooth/copper"
SLOT = "minecraft:block/coal_block"


def _fit(lo, hi):
    """Keeps a UV span inside 0..16: parts of a model above or beside the block would otherwise sample the
    neighbouring sprite in the texture atlas."""
    if hi - lo >= 16:
        return 0, 16
    if lo < 0:
        return 0, hi - lo
    if hi > 16:
        return 16 - (hi - lo), 16
    return lo, hi


def _uv(face, frm, to):
    x1, y1, z1 = frm
    x2, y2, z2 = to
    u, v = {
        "north": ((16 - x2, 16 - x1), (16 - y2, 16 - y1)),
        "south": ((x1, x2), (16 - y2, 16 - y1)),
        "east": ((16 - z2, 16 - z1), (16 - y2, 16 - y1)),
        "west": ((z1, z2), (16 - y2, 16 - y1)),
        "up": ((x1, x2), (z1, z2)),
        "down": ((x1, x2), (16 - z2, 16 - z1)),
    }[face]
    u, v = _fit(*u), _fit(*v)
    return [u[0], v[0], u[1], v[1]]


def cube(frm, to, tex, faces="nsewud"):
    names = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}
    return {"from": frm, "to": to,
            "faces": {names[c]: {"uv": _uv(names[c], frm, to), "texture": tex} for c in faces}}


DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.5, 0.5, 0.5]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -2, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.3, 0.3, 0.3]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.35, 0.35, 0.35]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.35, 0.35, 0.35]},
}


def mailbox_template(flag_up):
    el = [
        cube([6, 0, 6], [10, 10, 10], "#log"),                       # post
        cube([3, 10, 2], [13, 17, 14], "#planks"),                    # box
        cube([2.5, 17, 1.5], [13.5, 18.5, 14.5], "#planks"),          # lid
        cube([2.75, 9.75, 4], [13.25, 17.25, 5], "#iron", "ewud"),    # iron bands
        cube([2.75, 9.75, 11], [13.25, 17.25, 12], "#iron", "ewud"),
        cube([4, 11, 1.5], [12, 16, 2], "#log", "nsewud"),            # door
        cube([4.5, 11.5, 1.25], [6.5, 12.25, 1.5], "#iron", "nsewud"),  # hinges
        cube([4.5, 14.75, 1.25], [6.5, 15.5, 1.5], "#iron", "nsewud"),
        cube([10, 13, 1], [11, 14, 1.5], "#iron"),                    # latch
        cube([5.5, 15.25, 1.4], [9.5, 15.75, 1.5], "#slot", "n"),     # letter slot
        cube([5.5, 7, 5.5], [10.5, 8, 10.5], "#iron"),                # post collar
    ]
    if flag_up:
        el.append(cube([13, 12, 10], [13.75, 20, 11], "#iron"))       # arm, raised
        el.append(cube([13, 17, 11], [13.75, 20, 14], "#flag"))
    else:
        el.append(cube([13, 12.5, 4], [13.75, 13.5, 11], "#iron"))    # arm, lowered
        el.append(cube([13, 11.5, 1.5], [13.75, 14.5, 4], "#flag"))
    return {"parent": "block/block", "display": DISPLAY,
            "textures": {"iron": IRON, "flag": COPPER, "slot": SLOT, "particle": "#planks"}, "elements": el}


def post_box_template():
    el = [
        cube([2, 0, 2], [14, 2, 14], "#log"),                         # plinth
        cube([4, 2, 4], [12, 8, 12], "#log"),                         # pedestal
        cube([2, 8, 2], [14, 21, 14], "#planks"),                     # box
        cube([1, 21, 1], [15, 22.5, 15], "#planks"),                  # roof
        cube([3, 22.5, 3], [13, 23.5, 13], "#planks"),                # roof cap
        cube([1.75, 8, 1.75], [3, 21, 3], "#iron"),                   # corner straps
        cube([13, 8, 1.75], [14.25, 21, 3], "#iron"),
        cube([1.75, 8, 13], [3, 21, 14.25], "#iron"),
        cube([13, 8, 13], [14.25, 21, 14.25], "#iron"),
        cube([1.75, 13.5, 1.75], [14.25, 14.5, 14.25], "#iron", "nsew"),  # middle band
        cube([4, 16, 1.5], [12, 19, 2], "#iron"),                     # slot plate
        cube([5, 17, 1.4], [11, 18, 1.5], "#slot", "n"),              # slot
        cube([5, 9.5, 1.5], [11, 13, 2], "#log"),                     # collection door
        cube([7.5, 10.75, 1.25], [8.5, 11.75, 1.5], "#iron"),         # lock
    ]
    return {"parent": "block/block", "display": DISPLAY,
            "textures": {"iron": IRON, "slot": SLOT, "particle": "#planks"}, "elements": el}


BRONZE = "tfc:block/metal/smooth/bronze"


def roman_mailbox_template(flag_up):
    """A stone chest (arca) on a short Tuscan column, bound in bronze, with a bronze plaque and slot."""
    el = [
        cube([3, 0, 3], [13, 2, 13], "#bricks"),                       # plinth
        cube([3.5, 2, 3.5], [12.5, 3, 12.5], "#stone"),                 # base moulding
        cube([5, 3, 5], [11, 10, 11], "#stone"),                        # column shaft
        cube([4.5, 10, 4.5], [11.5, 11, 11.5], "#stone"),               # capital: echinus
        cube([3.5, 11, 3.5], [12.5, 12, 12.5], "#stone"),               # capital: abacus
        cube([2, 12, 2], [14, 20, 14], "#stone"),                       # the chest
        cube([1.5, 20, 1.5], [14.5, 21, 14.5], "#stone"),               # lid
        cube([3, 21, 3], [13, 22, 13], "#stone"),                       # lid ridge
        cube([1.5, 21, 1.5], [3.5, 23, 3.5], "#stone"),                 # corner acroteria
        cube([12.5, 21, 1.5], [14.5, 23, 3.5], "#stone"),
        cube([1.5, 21, 12.5], [3.5, 23, 14.5], "#stone"),
        cube([12.5, 21, 12.5], [14.5, 23, 14.5], "#stone"),
        cube([1.75, 12, 1.75], [3, 20, 3], "#bronze"),                  # bronze corner bands
        cube([13, 12, 1.75], [14.25, 20, 3], "#bronze"),
        cube([1.75, 12, 13], [3, 20, 14.25], "#bronze"),
        cube([13, 12, 13], [14.25, 20, 14.25], "#bronze"),
        cube([4.5, 13, 1.5], [11.5, 18.5, 2], "#bronze"),               # tabula ansata on the front
        cube([3.5, 14.5, 1.6], [4.5, 17, 2], "#bronze"),                # its two handles (ansae)
        cube([11.5, 14.5, 1.6], [12.5, 17, 2], "#bronze"),
        cube([5.5, 17, 1.4], [10.5, 17.75, 1.5], "#slot", "n"),         # letter slot
        cube([7.5, 13.75, 1.25], [8.5, 14.75, 1.5], "#bronze"),         # lock boss
    ]
    if flag_up:
        el.append(cube([14, 15, 10], [14.75, 23, 11], "#bronze"))       # signal rod, raised
        el.append(cube([14, 20, 11], [14.75, 23, 14], "#flag"))         # signal disc
    else:
        el.append(cube([14, 15.5, 4], [14.75, 16.5, 11], "#bronze"))    # signal rod, lowered
        el.append(cube([14, 14.5, 1.5], [14.75, 17.5, 4], "#flag"))
    return {"parent": "block/block", "display": DISPLAY,
            "textures": {"bronze": BRONZE, "flag": COPPER, "slot": SLOT, "particle": "#stone"}, "elements": el}


def roman_post_box_template():
    """A small altar (ara): base, body, cornice and two scroll cushions, bronze tabula ansata with the slot."""
    el = [
        cube([1, 0, 1], [15, 2, 15], "#bricks"),                        # base
        cube([1.5, 2, 1.5], [14.5, 3, 14.5], "#stone"),                 # base moulding
        cube([2, 3, 2], [14, 18, 14], "#stone"),                        # body
        cube([1.5, 18, 1.5], [14.5, 19, 14.5], "#stone"),               # cornice
        cube([1, 19, 1], [15, 20, 15], "#stone"),
        cube([1, 20, 1.5], [4, 23, 14.5], "#stone"),                    # left cushion (pulvinus)
        cube([12, 20, 1.5], [15, 23, 14.5], "#stone"),                  # right cushion
        cube([5, 20, 5], [11, 21, 11], "#stone"),                       # focus between them
        cube([0.75, 20.75, 1.25], [4.25, 22.25, 1.5], "#bronze", "nsewud"),  # cushion end rosettes
        cube([11.75, 20.75, 1.25], [15.25, 22.25, 1.5], "#bronze", "nsewud"),
        cube([3.5, 10, 1.5], [12.5, 16, 2], "#bronze"),                 # tabula ansata
        cube([2.5, 11.5, 1.6], [3.5, 14.5, 2], "#bronze"),              # ansae
        cube([12.5, 11.5, 1.6], [13.5, 14.5, 2], "#bronze"),
        cube([5, 14, 1.4], [11, 15, 1.5], "#slot", "n"),                # letter slot
        cube([5, 4, 1.5], [11, 8.5, 2], "#bricks"),                     # collection door
        cube([7.5, 5.75, 1.25], [8.5, 6.75, 1.5], "#bronze"),           # lock
    ]
    return {"parent": "block/block", "display": DISPLAY,
            "textures": {"bronze": BRONZE, "slot": SLOT, "particle": "#stone"}, "elements": el}


write(f"assets/{MOD}/models/block/roman_mailbox_template.json", roman_mailbox_template(False))
write(f"assets/{MOD}/models/block/roman_mailbox_template_mail.json", roman_mailbox_template(True))
write(f"assets/{MOD}/models/block/roman_post_box_template.json", roman_post_box_template())
write(f"assets/{MOD}/models/block/mailbox_template.json", mailbox_template(False))
write(f"assets/{MOD}/models/block/mailbox_template_mail.json", mailbox_template(True))
write(f"assets/{MOD}/models/block/post_box_template.json", post_box_template())

lang = {
    "itemGroup.firmapost": "Firma Post",
    "item.firmapost.letter": "Letter",
    "item.firmapost.parcel": "Parcel",
    "container.firmapost.mailbox": "Mailbox",
    "container.firmapost.post_box": "Post Box",
    "gui.firmapost.name_mailbox": "Name Your Mailbox",
    "gui.firmapost.name_mailbox_hint": "Name others will see",
    "gui.firmapost.rename_failed": "Could not name the mailbox",
    "gui.firmapost.rename_mailbox": "Rename Your Mailbox",
    "gui.firmapost.not_your_mailbox": "Only the owner can rename this mailbox",
    "gui.firmapost.mailboxes": "Mailboxes",
    "gui.firmapost.search": "Search...",
    "gui.firmapost.search_mailboxes": "Search mailboxes",
    "gui.firmapost.enter_message": "Write your message...",
    "gui.firmapost.message": "Message",
    "gui.firmapost.send_letter": "Send as a letter (uses one paper)",
    "gui.firmapost.send_parcel": "Send as a parcel (uses one burlap cloth)",
    "gui.firmapost.hint.pick_mailbox": "Pick a mailbox from the list first",
    "gui.firmapost.hint.write_or_add": "Write a message, or put items in the parcel slots",
    "gui.firmapost.hint.needs_paper": "Put paper in the slot below this button to send a letter",
    "gui.firmapost.hint.needs_wrapping": "Put burlap cloth in the slot below this button to wrap a parcel",
    "gui.firmapost.stationery_slot": "Paper for a letter, or burlap cloth to wrap a parcel",
    "gui.firmapost.how_to": "How to Post",
    "gui.firmapost.post_box_info": "Pick a mailbox from the list. Search by name, or by owner with @ before the name. Write a message and put paper in the side slot to send a letter. To send a parcel, put up to six stacks in the parcel slots and burlap cloth in the side slot; the message goes in as a note. Then press send.",
    "gui.firmapost.from": "From %s",
    "gui.firmapost.signed": "%s",
    "gui.firmapost.letter": "Letter",
    "gui.firmapost.letter_read": "Use to read",
    "gui.firmapost.parcel_note": "Has a note inside",
    "gui.firmapost.parcel_count": "%s stacks inside",
    "gui.firmapost.parcel_open": "Use to unwrap",
    "gui.firmapost.invalid_dimension": "Mailboxes cannot be placed in this dimension",
    "gui.firmapost.invalid_mailbox": "Mail is not delivered in this dimension",
    "gui.firmapost.mailbox_limit": "You already own %s mailboxes",
    "gui.firmapost.default_mailbox_name": "Mailbox",
    "gui.firmapost.unknown_owner": "Unknown owner",
    "gui.firmapost.delivery.unknown_mailbox": "That mailbox is gone",
    "gui.firmapost.delivery.queue_full": "That mailbox is too full to take more",
    "gui.firmapost.delivery.undeliverable_dimension": "Mail cannot reach that mailbox",
    "gui.firmapost.delivery.sent": "Sent!",
    "gui.firmapost.delivery.sent_delayed": "Sent! The courier is on the way",
    "gui.firmapost.delivery.nothing_to_send": "Write a message or add items first",
    "gui.firmapost.delivery.banned_item": "Something here cannot be posted",
    "gui.firmapost.delivery.needs_paper": "A letter needs paper in the side slot",
    "gui.firmapost.delivery.needs_wrapping": "A parcel needs burlap cloth in the side slot",
    "gui.firmapost.delivery.refused": "The post refused this",
}

mailbox_items, post_box_items = [], []
for mod, wood in WOODS:
    planks = f"{mod}:block/wood/planks/{wood}"
    log = f"{mod}:block/wood/log/{wood}"
    lumber = f"{mod}:wood/lumber/{wood}"
    for kind, template in (("mailbox", "mailbox_template"), ("post_box", "post_box_template")):
        name = f"{kind}/{wood}"
        textures = {"planks": planks, "log": log, "particle": planks}
        if kind == "mailbox":
            write(f"assets/{MOD}/models/block/{name}.json", {"parent": f"{MOD}:block/{template}", "textures": textures})
            write(f"assets/{MOD}/models/block/{name}_mail.json", {"parent": f"{MOD}:block/{template}_mail", "textures": textures})
            variants = {}
            for facing, y in FACING_Y.items():
                for mail in ("false", "true"):
                    model = {"model": f"{MOD}:block/{name}" + ("_mail" if mail == "true" else "")}
                    if y:
                        model["y"] = y
                    variants[f"facing={facing},has_mail={mail}"] = model
            mailbox_items.append(f"{MOD}:{name}")
        else:
            write(f"assets/{MOD}/models/block/{name}.json", {"parent": f"{MOD}:block/{template}", "textures": textures})
            variants = {}
            for facing, y in FACING_Y.items():
                model = {"model": f"{MOD}:block/{name}"}
                if y:
                    model["y"] = y
                variants[f"facing={facing}"] = model
            post_box_items.append(f"{MOD}:{name}")
        write(f"assets/{MOD}/blockstates/{name}.json", {"variants": variants})
        write(f"assets/{MOD}/models/item/{name}.json", {"parent": f"{MOD}:block/{name}"})
        write(f"data/{MOD}/loot_table/blocks/{name}.json", with_conditions(mod, {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]}))
        lang[f"block.{MOD}.{kind}.{wood}"] = f"{title(wood)} {'Mailbox' if kind == 'mailbox' else 'Post Box'}"

    write(f"data/{MOD}/recipe/mailbox/{wood}.json", with_conditions(mod, {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["LLL", "LIL", " L "],
        "key": {"L": {"item": lumber}, "I": {"tag": "c:ingots/wrought_iron"}},
        "result": {"id": f"{MOD}:mailbox/{wood}", "count": 1}}))
    write(f"data/{MOD}/recipe/post_box/{wood}.json", with_conditions(mod, {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["LSL", "L L", "LLL"],
        "key": {"L": {"item": lumber}, "S": {"tag": "c:sheets/wrought_iron"}},
        "result": {"id": f"{MOD}:post_box/{wood}", "count": 1}}))


roman_mailbox_items, roman_post_box_items = [], []
for rock in ROCKS:
    textures = {"stone": f"tfc:block/rock/smooth/{rock}", "bricks": f"tfc:block/rock/bricks/{rock}",
                "particle": f"tfc:block/rock/smooth/{rock}"}
    brick = f"tfc:brick/{rock}"
    for kind in ("roman_mailbox", "roman_post_box"):
        name = f"{kind}/{rock}"
        write(f"assets/{MOD}/models/block/{name}.json", {"parent": f"{MOD}:block/{kind}_template", "textures": textures})
        variants = {}
        if kind == "roman_mailbox":
            write(f"assets/{MOD}/models/block/{name}_mail.json", {"parent": f"{MOD}:block/{kind}_template_mail", "textures": textures})
            for facing, y in FACING_Y.items():
                for mail in ("false", "true"):
                    model = {"model": f"{MOD}:block/{name}" + ("_mail" if mail == "true" else "")}
                    if y:
                        model["y"] = y
                    variants[f"facing={facing},has_mail={mail}"] = model
            roman_mailbox_items.append(f"{MOD}:{name}")
            lang[f"block.{MOD}.{name.replace('/', '.')}"] = f"Roman {title(rock)} Mailbox"
        else:
            for facing, y in FACING_Y.items():
                model = {"model": f"{MOD}:block/{name}"}
                if y:
                    model["y"] = y
                variants[f"facing={facing}"] = model
            roman_post_box_items.append(f"{MOD}:{name}")
            lang[f"block.{MOD}.{name.replace('/', '.')}"] = f"Roman {title(rock)} Post Box"
        write(f"assets/{MOD}/blockstates/{name}.json", {"variants": variants})
        write(f"assets/{MOD}/models/item/{name}.json", {"parent": f"{MOD}:block/{name}"})
        write(f"data/{MOD}/loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write(f"data/{MOD}/recipe/roman_mailbox/{rock}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["BBB", "BIB", " B "],
        "key": {"B": {"item": brick}, "I": {"tag": "c:ingots/bronze"}},
        "result": {"id": f"{MOD}:roman_mailbox/{rock}", "count": 1}})
    write(f"data/{MOD}/recipe/roman_post_box/{rock}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["BSB", "B B", "BBB"],
        "key": {"B": {"item": brick}, "S": {"tag": "c:sheets/bronze"}},
        "result": {"id": f"{MOD}:roman_post_box/{rock}", "count": 1}})


def tag_values(ids):
    # Optional entries, so a missing add-on mod does not break the tag.
    return [{"id": i, "required": False} for i in ids]


write(f"data/{MOD}/tags/block/mailboxes.json", {"values": tag_values(mailbox_items) + roman_mailbox_items})
write(f"data/{MOD}/tags/block/post_boxes.json", {"values": tag_values(post_box_items) + roman_post_box_items})
write(f"data/{MOD}/tags/item/mailboxes.json", {"values": tag_values(mailbox_items) + roman_mailbox_items})
write(f"data/{MOD}/tags/item/post_boxes.json", {"values": tag_values(post_box_items) + roman_post_box_items})
write(f"data/{MOD}/tags/block/roman_boxes.json", {"values": roman_mailbox_items + roman_post_box_items})
write(f"data/{MOD}/tags/item/roman_boxes.json", {"values": roman_mailbox_items + roman_post_box_items})
write("data/minecraft/tags/block/mineable/axe.json", {"values": tag_values(mailbox_items + post_box_items)})
write("data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"#{MOD}:roman_boxes"]})
write(f"data/{MOD}/tags/item/letter_paper.json", {"values": ["minecraft:paper"]})
write(f"data/{MOD}/tags/item/parcel_wrapping.json", {"values": ["tfc:burlap_cloth"]})
write(f"data/{MOD}/tags/item/unmailable.json", {"values": []})

write(f"data/{MOD}/tfc/item_size/mailboxes.json", {"ingredient": {"tag": f"{MOD}:mailboxes"}, "size": "very_large", "weight": "heavy"})
write(f"data/{MOD}/tfc/item_size/post_boxes.json", {"ingredient": {"tag": f"{MOD}:post_boxes"}, "size": "very_large", "weight": "heavy"})
write(f"data/{MOD}/tfc/item_size/letter.json", {"ingredient": {"item": f"{MOD}:letter"}, "size": "very_small", "weight": "very_light"})
write(f"data/{MOD}/tfc/item_size/parcel.json", {"ingredient": {"item": f"{MOD}:parcel"}, "size": "large", "weight": "medium"})

write(f"assets/{MOD}/models/item/letter.json", {"parent": "item/generated", "textures": {"layer0": f"{MOD}:item/letter"}})
write(f"assets/{MOD}/models/item/parcel.json", {"parent": "item/generated", "textures": {"layer0": f"{MOD}:item/parcel"}})
write(f"assets/{MOD}/lang/en_us.json", lang)
print(f"{len(WOODS)} woods written")
