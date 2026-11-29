"""Play listing frames: caption, then the real screen inside a phone.

Output is 1080×2160, the tallest ratio Play accepts. Run with the
Pillow virtualenv used to generate branding/playstore/listing/.
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent
RAW = ROOT / "screenshots" / "raw"
OUT = ROOT / "listing"

W, H = 1080, 2160
BG_TOP = (61, 122, 58)
BG_BOTTOM = (42, 86, 40)
INK = (246, 249, 240)
MUTED = (206, 224, 196)
BODY = (18, 22, 18)
BODY_EDGE = (58, 68, 54)
BUTTON = (36, 44, 34)

FONT_PATH = "/System/Library/Fonts/SFNS.ttf"

# Raw captures are the full 1080×2424 Pixel frame, status bar included.
SHOTS = [
    (
        "01-home.png",
        "01-home.png",
        "What's happening, in tiles",
        "Make the ones that matter bigger.",
    ),
    (
        "02-next.png",
        "02-all-apps.png",
        "Type it, don't hunt",
        "Search your apps, or jump by letter.",
    ),
    (
        "04-look.png",
        "03-appearance.png",
        "It still looks like your phone",
        "System colors, your shape, a little frost.",
    ),
    (
        "06-actions.png",
        "04-actions.png",
        "Open the action, not the app",
        "Pin a shortcut as its own tile.",
    ),
    (
        "03-screens.png",
        "05-screens.png",
        "Move a whole screen",
        "Add one, hide one, or drag them into order.",
    ),
    (
        "05-settings.png",
        "06-settings.png",
        "You choose what it can see",
        "Calls, messages, calendar, photos, notifications.",
    ),
]


def font(size, weight):
    face = ImageFont.truetype(FONT_PATH, size)
    face.set_variation_by_name(weight)
    return face


def background():
    column = Image.new("RGB", (1, H))
    pixels = column.load()
    for y in range(H):
        t = y / (H - 1)
        pixels[0, y] = tuple(round(BG_TOP[i] + (BG_BOTTOM[i] - BG_TOP[i]) * t) for i in range(3))
    return column.resize((W, H), Image.Resampling.NEAREST)


def phone_frame(shot: Image.Image) -> Image.Image:
    """A full phone, screen matching the capture's aspect, with a soft shadow."""
    bezel_x, bezel_top, bezel_bottom = 24, 28, 28
    top = 300
    outer_h = H - top - 72
    screen_h = outer_h - bezel_top - bezel_bottom
    screen_w = round(screen_h * shot.width / shot.height)
    outer_w = screen_w + bezel_x * 2
    radius = 72
    screen_radius = 48

    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    left = (W - outer_w) // 2
    box = (left, top, left + outer_w, top + outer_h)

    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (box[0], box[1] + 28, box[2], box[3] + 36),
        radius=radius,
        fill=(12, 22, 10, 110),
    )
    layer.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(36)))

    draw = ImageDraw.Draw(layer)
    draw.rounded_rectangle(box, radius=radius, fill=BODY)
    # A thin lighter rim so the shell reads as a surface, not a flat block.
    draw.rounded_rectangle(box, radius=radius, outline=BODY_EDGE, width=3)

    screen = shot.convert("RGBA").resize((screen_w, screen_h), Image.Resampling.LANCZOS)
    mask = Image.new("L", (screen_w, screen_h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, screen_w, screen_h), radius=screen_radius, fill=255)
    layer.paste(screen, (left + bezel_x, top + bezel_top), mask)

    # Side keys, just outside the body.
    def key(x, y, h):
        draw.rounded_rectangle((x, y, x + 8, y + h), radius=4, fill=BUTTON)

    key(left - 6, top + 210, 78)
    key(left - 6, top + 310, 118)
    key(left - 6, top + 448, 118)
    key(left + outer_w - 2, top + 280, 150)

    # Earpiece in the top bezel.
    slot_w = 92
    slot_x = left + (outer_w - slot_w) // 2
    slot_y = top + 11
    draw.rounded_rectangle((slot_x, slot_y, slot_x + slot_w, slot_y + 8), radius=4, fill=(40, 48, 38))
    return layer


def caption(image, title, subtitle):
    draw = ImageDraw.Draw(image)
    title_font = font(68, b"Medium")
    sub_font = font(32, b"Regular")
    draw.text((W / 2, 128), title, font=title_font, fill=INK, anchor="ma")
    draw.text((W / 2, 220), subtitle, font=sub_font, fill=MUTED, anchor="ma")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for src, dest, title, subtitle in SHOTS:
        base = background().convert("RGBA")
        shot = Image.open(RAW / src)
        base.alpha_composite(phone_frame(shot))
        flat = base.convert("RGB")
        caption(flat, title, subtitle)
        path = OUT / dest
        flat.save(path, "PNG", optimize=True)
        print(path.name, flat.size)


if __name__ == "__main__":
    main()
