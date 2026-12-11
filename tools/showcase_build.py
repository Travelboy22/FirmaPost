"""Writes the Firma Post showcase datapack functions.

Usage: python tools/showcase_build.py <datapack function folder> [x0 y0 z0]
x0, z0 is the north-west corner of the site and y0 the ground level players stand on.

Writes build.mcfunction (TFC only) and addons.mcfunction (ArborFirmaCraft and Beneath boxes; a function with an
unknown block id would fail to load, so they are kept apart). In game: /function firmapost_showcase:build
"""
import json
import pathlib
import sys

out = pathlib.Path(sys.argv[1])
X0, Y0, Z0 = (int(v) for v in sys.argv[2:5]) if len(sys.argv) >= 5 else (0, 70, 0)

TFC = ["acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir", "hickory", "kapok", "mangrove",
       "maple", "oak", "palm", "pine", "rosewood", "sequoia", "spruce", "sycamore", "white_cedar", "willow"]
AFC = ["araucaria", "baobab", "beech", "cypress", "eucalyptus", "fig", "ginkgo", "hevea", "ipe", "ironwood",
       "mahoe", "mahogany", "teak", "tualang"]
BENEATH = ["crimson", "warped"]
ROCKS = ["granite", "diorite", "gabbro", "shale", "claystone", "limestone", "conglomerate", "dolomite", "chert", "chalk",
         "rhyolite", "basalt", "andesite", "dacite", "quartzite", "slate", "phyllite", "schist", "gneiss", "marble", "tuff"]

L = []


def c(cmd):
    L.append(cmd)


def P(x, y, z):
    return f"{X0 + x} {Y0 + y} {Z0 + z}"


def fill(x1, y1, z1, x2, y2, z2, block, mode=""):
    c(f"fill {P(x1, y1, z1)} {P(x2, y2, z2)} {block}{(' ' + mode) if mode else ''}")


def snbt_str(text):
    return json.dumps(text)


def sign(x, z, lines, rot=8, wood="oak"):
    msgs = ",".join("'" + json.dumps(t).replace("'", "\\'") + "'" for t in lines)
    c(f"setblock {P(x, 0, z)} minecraft:{wood}_sign[rotation={rot}]{{front_text:{{messages:[{msgs}]}}}}")


def letter_nbt(message, sender):
    return (f'{{id:"firmapost:letter",count:1,components:{{"firmapost:mail_info":'
            f'{{sender:{snbt_str(sender)},message:{snbt_str(message)}}}}}}}')


# Site: x 0..50, z 0..34. Ground y-1, players stand on y 0.
W0, W1, N0, N1 = 0, 50, 0, 42
c("# Firma Post showcase. Rebuild with /function firmapost_showcase:build")
c(f"kill @e[type=!minecraft:player,x={X0 + W0},y={Y0 - 12},z={Z0 + N0},dx={W1 - W0},dy=30,dz={N1 - N0}]")
for y in range(0, 21, 10):
    fill(W0, y, N0, W1, y + 9, N1, "minecraft:air")
fill(W0, -12, N0, W1, -9, N1, "tfc:rock/raw/granite")
fill(W0, -8, N0, W1, -2, N1, "tfc:dirt/mollisol")
fill(W0, -1, N0, W1, -1, N1, "tfc:grass/mollisol")

# The road (via) east to west, and a paved plaza south of it.
fill(W0, -1, 12, W1, -1, 15, "tfc:rock/cobble/granite")
fill(W0, -1, 13, W1, -1, 14, "tfc:rock/smooth/granite")
fill(14, -1, 16, 30, -1, 24, "tfc:rock/smooth/granite")


def house(x, wood, name, flag_up=False, mail=None, box=None):
    """A small house north of the road, door on the south side, mailbox at the road edge."""
    planks = f"tfc:wood/planks/{wood}"
    log = f"tfc:wood/log/{wood}[axis=y]"
    fill(x, 0, 3, x + 6, 3, 8, planks)
    fill(x + 1, 0, 4, x + 5, 3, 7, "minecraft:air")
    for cx, cz in ((x, 3), (x + 6, 3), (x, 8), (x + 6, 8)):
        fill(cx, 0, cz, cx, 3, cz, log)
    fill(x - 1, 4, 2, x + 7, 4, 9, f"tfc:wood/planks/{wood}_slab")
    fill(x + 3, 0, 8, x + 3, 1, 8, "minecraft:air")              # doorway
    fill(x + 1, 1, 8, x + 1, 1, 8, "minecraft:glass_pane")        # window
    fill(x + 5, 1, 8, x + 5, 1, 8, "minecraft:glass_pane")
    fill(x + 1, -1, 9, x + 5, -1, 11, "tfc:rock/cobble/granite")  # front path
    items = ""
    if mail:
        items = ",Items:[" + ",".join(f"{{Slot:{i}b,{m[1:]}" for i, m in enumerate(mail)) + "]"
    c(f"setblock {P(x + 5, 0, 11)} {box or 'firmapost:mailbox/' + wood}[facing=south,has_mail={'true' if flag_up else 'false'}]"
      f"{{PresetName:{snbt_str(name)}{items}}}")


house(2, "oak", "Villa Marcus", flag_up=True,
      mail=[letter_nbt("Salve! The wheat is in. Bring your sickle on Mars day.", "Iulia")])
house(13, "acacia", "Domus Iulia", box="firmapost:roman_mailbox/marble")
house(24, "birch", "Casa Titus")
house(35, "kapok", "Taberna Aulus")

# Plaza: post boxes, the guide and a chest of stationery.
for i, box in enumerate(["post_box/chestnut", "roman_post_box/marble", "post_box/sequoia"]):
    c(f"setblock {P(18 + i * 4, 0, 17)} firmapost:{box}[facing=north]")
guide = '{id:"patchouli:guide_book",count:1,components:{"patchouli:book":"tfc:field_guide"}}'
c(f"setblock {P(28, 0, 22)} minecraft:lectern[facing=west,has_book=true]{{Book:{guide}}}")
chest_items = [
    ("minecraft:paper", 32), ("tfc:burlap_cloth", 16), ("firmapost:mailbox/oak", 4), ("firmapost:post_box/oak", 1),
    ("tfc:wood/lumber/oak", 32), ("tfc:metal/ingot/wrought_iron", 4), ("tfc:metal/sheet/wrought_iron", 2),
    ("tfc:metal/ingot/copper", 8), ("tfc:food/barley_bread", 8),
]
parts = [f'{{Slot:{i}b,id:"{id_}",count:{n}}}' for i, (id_, n) in enumerate(chest_items)]
c(f"setblock {P(16, 0, 22)} minecraft:chest[facing=east]{{Items:[{','.join(parts)}]}}")
sign(17, 19, ["Post Boxes", "Pick a mailbox,", "write, add paper", "or burlap. Send!"], rot=0)
sign(27, 19, ["Field Guide", "The Post:", "mailboxes, post", "boxes, parcels"], rot=0)

# Every TFC wood along the south edge: mailboxes, then post boxes behind them.
for i, wood in enumerate(TFC):
    c(f"setblock {P(2 + i * 2, 0, 28)} firmapost:mailbox/{wood}[facing=north]")
    c(f"setblock {P(2 + i * 2, 0, 31)} firmapost:post_box/{wood}[facing=north]")
sign(1, 26, ["Every TFC wood", "Mailboxes, and", "post boxes", "behind them"], rot=0)

# Roman boxes in every TFC rock, further south.
for i, rock in enumerate(ROCKS):
    c(f"setblock {P(2 + i * 2, 0, 35)} firmapost:roman_mailbox/{rock}[facing=north]")
    c(f"setblock {P(2 + i * 2, 0, 38)} firmapost:roman_post_box/{rock}[facing=north]")
fill(0, -1, 33, 44, -1, 40, "tfc:rock/bricks/limestone")
sign(1, 33, ["Roman Post", "Every TFC rock:", "mailboxes, post", "boxes behind"], rot=0)

c("gamerule doMobSpawning false")
c("gamerule doWeatherCycle false")
c("weather clear")
c(f"setworldspawn {P(22, 0, 20)}")
c(f"tp @a {P(22, 0, 21)} 0 15")
c('tellraw @a {"text":"Firma Post showcase built. ArborFirmaCraft and Beneath boxes: /function firmapost_showcase:addons"}')

addons = ["# ArborFirmaCraft and Beneath boxes (needs those mods). Part of the Firma Post showcase."]
for i, wood in enumerate(AFC + BENEATH):
    mod = "afc" if wood in AFC else "beneath"
    addons.append(f"setblock {P(47, 0, 2 + i * 2)} firmapost:mailbox/{wood}[facing=west]")
    addons.append(f"setblock {P(49, 0, 2 + i * 2)} firmapost:post_box/{wood}[facing=west]")

out.mkdir(parents=True, exist_ok=True)
(out / "build.mcfunction").write_text("\n".join(L) + "\n", encoding="utf-8")
(out / "addons.mcfunction").write_text("\n".join(addons) + "\n", encoding="utf-8")
print(len(L), "commands")
