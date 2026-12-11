"""Draws Firma Post's textures with Pillow. Run from the repo root:
    python tools/make_textures.py <path to Mighty Mail's post_box.png>

- gui/container/post_box.png: Mighty Mail's post box screen (MIT, MrCrayfish) recoloured from blue to dark wood,
  with a second side tab holding the stationery slot, and a faint paper icon for that slot.
- gui/letter.png: the sheet the letter screen draws on.
- gui/sprites/window.png: nine-slice window behind the mailbox naming screen.
- item/letter.png, item/parcel.png: 16x16 item icons.
(firmapost_logo.png is the CurseForge logo scaled to 128 px; small_logo() is an older draft, not called.)
"""
import colorsys
import os
import random
import sys

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
TEX = os.path.join(ROOT, "assets", "firmapost", "textures")


def out(path):
    full = os.path.join(TEX, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    return full


def post_box_gui(src):
    im = Image.open(src).convert("RGBA")
    px = im.load()
    w, h = im.size
    # Blue to wood: keep each pixel's lightness, swap hue and saturation for a warm brown.
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a and b > r + 25 and b > g:
                hh, ll, ss = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
                nr, ng, nb = colorsys.hls_to_rgb(0.08, ll * 0.78, min(0.45, ss * 0.6))
                px[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), a)
            elif a and abs(r - 160) < 3 and abs(g - 164) < 3 and abs(b - 175) < 3:
                px[x, y] = (88, 70, 52, a)  # list background
    # Second tab under the send tab (send tab is at x 281..306, y 17..44): copy it, then put a slot in it.
    tab = im.crop((278, 14, 307, 45))
    im.paste(tab, (278, 42), tab)
    slot = im.crop((113, 89, 131, 107))  # an inventory slot, frame included
    im.paste(slot, (286, 49))
    # Faint paper icon for the empty stationery slot, 16x16 at (112, 172)
    d = ImageDraw.Draw(im)
    d.rectangle((112, 172, 127, 187), fill=(0, 0, 0, 0))
    d.polygon([(115, 174), (122, 174), (125, 177), (125, 186), (115, 186)], fill=(150, 150, 150, 110), outline=(110, 110, 110, 160))
    for yy in (178, 180, 182, 184):
        d.line((117, yy, 123, yy), fill=(110, 110, 110, 140))
    im.save(out("gui/container/post_box.png"))


def letter_page():
    rnd = random.Random(7)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    px = im.load()
    for y in range(200):
        for x in range(160):
            n = rnd.randint(-6, 6)
            edge = min(x, y, 159 - x, 199 - y)
            shade = -14 if edge < 3 else (-6 if edge < 6 else 0)
            px[x, y] = (232 + n + shade, 220 + n + shade, 190 + n + shade, 255)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 159, 199), outline=(150, 128, 96, 255))
    for y in range(24, 178, 10):  # faint ruled lines under the text rows
        d.line((14, y, 145, y), fill=(214, 200, 168, 255))
    im.save(out("gui/letter.png"))


def window_sprite():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), fill=(196, 172, 132, 255), outline=(60, 42, 26, 255))
    d.line((1, 1, 14, 1), fill=(226, 206, 168, 255))
    d.line((1, 1, 1, 14), fill=(226, 206, 168, 255))
    d.line((1, 14, 14, 14), fill=(140, 112, 78, 255))
    d.line((14, 1, 14, 14), fill=(140, 112, 78, 255))
    im.save(out("gui/sprites/window.png"))
    with open(out("gui/sprites/window.png.mcmeta"), "w", newline="\n") as f:
        f.write('{\n  "gui": {\n    "scaling": {"type": "nine_slice", "width": 16, "height": 16, "border": 4}\n  }\n}\n')


def letter_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    paper, dark, fold = (236, 226, 198, 255), (120, 100, 72, 255), (196, 182, 150, 255)
    d.rectangle((1, 4, 14, 12), fill=paper, outline=dark)
    d.line((2, 5, 7, 9), fill=fold)
    d.line((13, 5, 8, 9), fill=fold)
    d.line((2, 11, 6, 8), fill=fold)
    d.line((13, 11, 9, 8), fill=fold)
    d.rectangle((7, 8, 8, 10), fill=(150, 44, 34, 255))  # wax seal
    d.point((7, 8), fill=(188, 70, 56, 255))
    d.line((2, 13, 14, 13), fill=(90, 74, 52, 140))
    im.save(out("item/letter.png"))


def parcel_item():
    rnd = random.Random(3)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(3, 15):
        for x in range(2, 14):
            weave = 10 if (x + y) % 2 == 0 else -6
            n = rnd.randint(-8, 8)
            px[x, y] = (146 + weave + n, 116 + weave + n, 74 + weave + n, 255)
    d = ImageDraw.Draw(im)
    d.rectangle((2, 3, 13, 14), outline=(84, 62, 36, 255))
    twine, knot = (214, 194, 142, 255), (176, 150, 98, 255)
    d.line((7, 3, 7, 14), fill=twine)
    d.line((2, 8, 13, 8), fill=twine)
    d.rectangle((6, 7, 8, 9), fill=knot)
    d.line((5, 1, 7, 7), fill=twine)
    d.line((10, 1, 8, 7), fill=twine)
    im.save(out("item/parcel.png"))


def small_logo():
    letter = Image.open(out("item/letter.png"))
    parcel = Image.open(out("item/parcel.png"))
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    im.paste(parcel.resize((80, 80), Image.NEAREST), (8, 36))
    im.alpha_composite(letter.resize((72, 72), Image.NEAREST), (52, 8))
    im.save(os.path.join(ROOT, "firmapost_logo.png"))


if __name__ == "__main__":
    post_box_gui(sys.argv[1])
    letter_page()
    window_sprite()
    letter_item()
    parcel_item()
    print("textures written")
