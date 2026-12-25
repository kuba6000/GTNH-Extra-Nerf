"""Hand-authored pixel art for the electrolysis cell controller. Requires Pillow.

--preview DIR composes the shipped atlas the way ElectrolysisCellScene does. The previews are not in-game screenshots.
"""

from pathlib import Path
import argparse

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ATLAS = ROOT / "src/main/resources/assets/gtnhextranerf/textures/gui/electrolysis_cell.png"

WIDTH, HEIGHT = 248, 112
LEFT, INNER, RIM, FLOOR = 16, 216, 32, 100
BATH, METAL = 52, 22
ANODE_BOTTOM = FLOOR - METAL
ANODES = [47, 109, 171]
# Two blocks tall, like the anodes in the structure
ANODE_WIDTH, ANODE_HEIGHT = 30, 64

INK = "#1f1d26"
BACK = "#34323e"
STEEL = ["#59616e", "#828b98", "#b3bbc4"]
BRICK = ["#5a3d31", "#7d5643"]
GRAPHITE = ["#1c1c1c", "#434246", "#5e5e5e"]
BATHS = ["#e07a26", "#f29b3a", "#ffd074"]
FROZEN = ["#8fa5b3", "#a9bcc7", "#d3dfe4"]
ALUMINIUM = ["#8b99a8", "#b5c1cc", "#eef3f6"]


def shell():
    im = Image.new("RGBA", (WIDTH, HEIGHT), BACK)
    d = ImageDraw.Draw(im)
    # Bus bar
    d.rectangle((0, 4, WIDTH, 13), fill=STEEL[1])
    d.line((0, 4, WIDTH, 4), fill=STEEL[2])
    d.line((0, 13, WIDTH, 13), fill=STEEL[0])
    # Brick pot, laid as one mirrored wall and hollowed out so that the joints line up around the bath
    d.rectangle((0, RIM, WIDTH, HEIGHT), fill=BRICK[1])
    for row, y in enumerate(range(RIM + 5, HEIGHT + 6, 6)):
        d.line((0, y, WIDTH, y), fill=BRICK[0])
        for x in range(9 - row % 2 * 6, WIDTH // 2, 12):
            for joint in (x, WIDTH - 1 - x):
                d.line((joint, y - 5, joint, y), fill=BRICK[0])
    d.line((0, RIM, WIDTH, RIM), fill=INK)
    d.rectangle((LEFT, RIM, LEFT + INNER - 1, FLOOR - 1), fill=BACK)
    # Heating elements
    for x in range(LEFT + 6, LEFT + INNER - 20, 30):
        d.rectangle((x, FLOOR + 4, x + 23, FLOOR + 7), fill=INK)
    d.rectangle((LEFT - 1, RIM, LEFT + INNER, FLOOR), outline=INK)
    d.line((LEFT, RIM, LEFT + INNER - 1, RIM), fill=BACK)
    d.rectangle((0, 0, WIDTH - 1, HEIGHT - 1), outline=INK)
    return im


def heaters():
    im = Image.new("RGBA", (INNER, 4))
    d = ImageDraw.Draw(im)
    for x in range(6, INNER - 20, 30):
        d.rectangle((x, 0, x + 23, 3), fill=BATHS[0])
        d.rectangle((x + 1, 1, x + 22, 2), fill=BATHS[2])
    return im


def liquid(ramp, rows, frame=None):
    """Flat colour with a light surface. It ripples over two frames, or stays smooth without one."""
    im = Image.new("RGBA", (INNER, rows), ramp[0])
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, INNER, 4), fill=ramp[1])
    d.line((0, 0, INNER, 0), fill=ramp[2])
    if frame is not None:
        for x in range(frame * 6, INNER, 12):
            d.line((x, 1, x + 5, 1), fill=ramp[2])
    return im


def anode(wet):
    """Graphite block. The wet variant is seen through the bath."""
    edge, body, light = ("#4a2620", "#6b3a2a", None) if wet else GRAPHITE
    im = Image.new("RGBA", (ANODE_WIDTH, ANODE_HEIGHT), body)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, ANODE_WIDTH - 1, ANODE_HEIGHT - 1), outline=edge)
    if not wet:
        d.line((1, 1, ANODE_WIDTH - 2, 1), fill=light)
    return im


# Bolts climb from the contact line at ARC_CONTACT: trunk, then one branch
ARC_WIDTH, ARC_HEIGHT, ARC_CONTACT, ARC_FRAMES = 16, 24, 17, 7
ARC_PERIOD, ARC_FRAME = 900, 60
ARCS = [
    ([(7, 17), (5, 13), (9, 10), (6, 6), (8, 2)], [(9, 10), (12, 8), (12, 5)]),
    ([(8, 17), (11, 14), (7, 11), (10, 7), (7, 4)], [(7, 11), (3, 9), (4, 6)]),
    ([(8, 17), (6, 14), (8, 11), (4, 8), (5, 3)], [(8, 11), (11, 10), (13, 6)]),
]


def arc(shape, frame):
    """One strike: spark, half bolt, full bolt, branched flash, then it thins out and breaks up."""
    im = Image.new("RGBA", (ARC_WIDTH, ARC_HEIGHT))
    d = ImageDraw.Draw(im)
    trunk, branch = ARCS[shape]
    glow, core, fading = "#6fb4f5", "#ffffff", "#a9d6ff"
    x, y = trunk[0]
    if frame in (2, 3):
        d.line(trunk, fill=glow, width=3)
    if frame == 3:
        d.line(branch, fill=glow, width=2)
    if frame in (0, 1, 2, 3, 4):
        reach = (1, 2, 5, 6, 3)[frame]
        d.line((x - reach, y, x + reach, y), fill=glow)
        d.line((x - reach // 2, y, x + reach // 2, y), fill=core)
        d.line((x, y - 1, x, y + 1), fill=core)
    if frame == 1:
        d.line(trunk[:3], fill=core)
    elif frame in (2, 3):
        d.line(trunk, fill=core)
    elif frame == 4:
        d.line(trunk, fill=fading)
        d.line(branch, fill=fading)
    elif frame >= 5:
        d.line(trunk, fill=glow)
        d.line(branch, fill=glow)
        # Gaps widen as the channel breaks up
        for row in range(ARC_HEIGHT):
            if row % 4 < (1 if frame == 5 else 3):
                d.line((0, row, ARC_WIDTH, row), fill=(0, 0, 0, 0))
    if frame == 3:
        d.point(branch[-1], fill=core)
    return im


def powder():
    im = Image.new("RGBA", (INNER, 8), "#ddd9e0")
    d = ImageDraw.Draw(im)
    d.line((0, 0, INNER, 0), fill="#ffffff")
    return im


def sprite(*rows):
    colours = {"m": ALUMINIUM[1], "w": ALUMINIUM[2], "b": "#ffe9b8"}
    im = Image.new("RGBA", (max(map(len, rows)), len(rows)))
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key in colours:
                im.putpixel((x, y), tuple(bytes.fromhex(colours[key][1:])) + (255,))
    return im


# Name: (u, v). Mirrored by the constants in ElectrolysisCellScene.
def sprites():
    return {
        "shell": ((0, 0), shell()),
        **{f"bath{i}": ((0, 112 + 52 * i), liquid(BATHS, BATH, i)) for i in range(2)},
        "frozen": ((0, 216), liquid(FROZEN, BATH)),
        **{f"metal{i}": ((0, 268 + 22 * i), liquid(ALUMINIUM, METAL, i)) for i in range(2)},
        "powder": ((0, 312), powder()),
        "heat": ((0, 320), heaters()),
        "solid": ((0, 324), liquid(ALUMINIUM, METAL)),
        "anode": ((256, 0), anode(False)),
        "wet": ((312, 0), anode(True)),
        **{f"arc{shape}{frame}": ((256 + ARC_WIDTH * frame, 96 + ARC_HEIGHT * shape), arc(shape, frame))
           for shape in range(len(ARCS)) for frame in range(ARC_FRAMES)},
        # A drop gains pixels while it hangs, then falls whole
        "bead0": ((256, 80), sprite("  m  ")),
        "bead1": ((264, 80), sprite(" mmm ")),
        "bead2": ((272, 80), sprite(" mmm ", "  m  ")),
        "bead3": ((280, 80), sprite("mmmmm", " mmm ", "  m  ")),
        "bead4": ((288, 80), sprite(" mmm ", "mwmmm", "mmmmm", " mmm ")),
        "drop": ((296, 80), sprite("  m  ", " mmm ", "mwwmm", "mwmmm", " mmm ")),
        "splash": ((304, 80), sprite("w   w", " w w ")),
        "bubble0": ((312, 80), sprite("b")),
        "bubble1": ((320, 80), sprite("bb", "bb")),
        "bubble2": ((328, 80), sprite(" b ", "b b", " b ")),
    }


def write():
    atlas = Image.new("RGBA", (512, 512))
    for position, image in sprites().values():
        atlas.paste(image, position)
    ATLAS.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(ATLAS, optimize=True)


def scene(ms, contents, litres, settled, molten, heating, power):
    parts = {name: image for name, (_, image) in sprites().items()}
    im = parts["shell"].copy()

    def put(name, x, y, crop=None):
        image = parts[name].crop(crop) if crop else parts[name]
        im.alpha_composite(image, (int(x), int(y)))

    frame = ms // 500 % 2
    if heating:
        put("heat", LEFT, FLOOR + 4)
    metal_height = -(-METAL * litres // 18432)
    metal_top = FLOOR - metal_height
    # Drawn deeper than to scale so that the smallest working charge reaches the anodes
    bath_height = contents * 30 // 128 if contents < 128 else 28 + contents * 14 // 1024
    surface = metal_top - bath_height
    if bath_height:
        put(f"bath{frame}" if molten else "frozen", LEFT, surface, (0, 0, INNER, bath_height))
    if metal_height:
        put(f"metal{frame}" if molten else "solid", LEFT, metal_top, (0, 0, INNER, metal_height))
    layer = (0, 2, 5, 8)[settled]
    if layer:
        put("powder", LEFT, metal_top - layer, (0, 0, INNER, layer))
    top = ANODE_BOTTOM - ANODE_HEIGHT
    dry = max(0, min(ANODE_HEIGHT, surface - top)) if molten else ANODE_HEIGHT
    shorted = power and metal_height >= METAL
    for i, x in enumerate(ANODES):
        if dry:
            put("anode", x, top, (0, 0, ANODE_WIDTH, dry))
        if dry < ANODE_HEIGHT:
            put("wet", x, top + dry, (0, dry, ANODE_WIDTH, ANODE_HEIGHT))
        if shorted:
            for j in range(2):
                strike, age = divmod(ms + i * 310 + j * 450, ARC_PERIOD)
                if age < ARC_FRAMES * ARC_FRAME:
                    spot = j * 10 + (strike * 2 + i) % 3 * 2
                    put(f"arc{(strike + i + j) % len(ARCS)}{age // ARC_FRAME}", x + spot, ANODE_BOTTOM - ARC_CONTACT)
        elif power:
            for j in range(4):
                t = (ms + i * 367 + j * 700) % 2800
                size = min(t // 300, 2)
                start = max(surface + 3, ANODE_BOTTOM - 5 - j // 2 * 8)
                free = t >= 900
                side = -size - 1 - free if j % 2 else ANODE_WIDTH + free
                rise = (start - surface - 1) * (t - 900) / 1900 if free else 0
                put(f"bubble{size}", x + side, round(start - rise))
            gap = metal_top - ANODE_BOTTOM
            for j, offset in enumerate((5, 20)):
                t = (ms + i * 577 + j * 1300) % 2400
                if t < 1500:
                    put(f"bead{t // 300}", x + offset, ANODE_BOTTOM, (0, 0, 5, min(gap, parts[f"bead{t // 300}"].height)))
                elif t >= 2150:
                    put("splash", x + offset, metal_top - 2)
                elif gap >= 6:
                    put("drop", x + offset, ANODE_BOTTOM + (gap - 5) * ((t - 1500) / 650) ** 2)
    return im


def preview(directory):
    directory.mkdir(parents=True, exist_ok=True)
    states = [(600, 6000, 0, True, True, True), (300, 1500, 2, True, True, True),
              (1000, 18432, 3, True, True, True), (400, 3000, 1, False, False, False), (0, 0, 0, False, True, False)]
    sheet = Image.new("RGBA", (WIDTH * 3, (HEIGHT + 4) * 3 * len(states)), "#c6c6c6")
    for i, state in enumerate(states):
        sheet.paste(scene(1650, *state).resize((WIDTH * 3, HEIGHT * 3), Image.NEAREST), (0, i * (HEIGHT + 4) * 3))
    sheet.save(directory / "states.png")
    frames = [scene(ms, *states[0]).resize((WIDTH * 3, HEIGHT * 3), Image.NEAREST).convert("RGB")
              for ms in range(0, 8400, 50)]
    frames[0].save(directory / "running.gif", save_all=True, append_images=frames[1:], duration=50, loop=0)
    frames = [scene(ms, *states[2]).resize((WIDTH * 3, HEIGHT * 3), Image.NEAREST).convert("RGB")
              for ms in range(0, 8100, 60)]
    frames[0].save(directory / "short-circuit.gif", save_all=True, append_images=frames[1:], duration=60, loop=0)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preview", type=Path)
    arguments = parser.parse_args()
    write()
    if arguments.preview:
        preview(arguments.preview)
