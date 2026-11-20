from pathlib import Path
import re, subprocess
from PIL import Image, ImageDraw, ImageFont

ROOT = Path("app/src/main")
RES = ROOT / "res"
RES.mkdir(parents=True, exist_ok=True)

def font(size, bold=False, ethiopic=False):
    candidates = []
    if ethiopic:
        candidates += [
            "/usr/share/fonts/truetype/noto/NotoSansEthiopic-Bold.ttf" if bold else "/usr/share/fonts/truetype/noto/NotoSansEthiopic-Regular.ttf",
            "/usr/share/fonts/truetype/noto/NotoSansEthiopic[wght].ttf",
        ]
    candidates += [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    ]
    for p in candidates:
        if Path(p).exists():
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()

S = 512
im = Image.new("RGBA", (S, S), (4, 7, 8, 255))
d = ImageDraw.Draw(im)
# Subtle dark glass background and emerald border
d.rounded_rectangle((12, 12, 500, 500), radius=104, fill=(5, 9, 10, 255), outline=(0, 235, 125, 255), width=9)
d.rounded_rectangle((25, 25, 487, 487), radius=92, outline=(0, 95, 60, 255), width=2)
# Wallet body
d.rounded_rectangle((83, 112, 429, 330), radius=48, fill=(246, 248, 250, 255), outline=(0, 240, 135, 255), width=8)
# Wallet card tabs
d.polygon([(165, 96), (296, 42), (354, 42), (240, 110)], fill=(0, 220, 118, 255))
d.polygon([(225, 104), (345, 65), (395, 65), (298, 112)], fill=(0, 170, 95, 255))
# Amharic denomination
f_birr = font(128, True, True)
box = d.textbbox((0,0), "ብር", font=f_birr)
d.text(((S-(box[2]-box[0]))/2, 145), "ብር", font=f_birr, fill=(5, 10, 10, 255), stroke_width=1)
# Green wallet clasp
d.rounded_rectangle((351, 190, 458, 260), radius=30, fill=(4, 10, 11, 255), outline=(0, 230, 125, 255), width=7)
d.ellipse((382, 208, 427, 253), fill=(0, 230, 125, 255))
# Gold Negus word under wallet
gold = (255, 190, 35, 255)
f_negus = font(52, True, True)
bb = d.textbbox((0,0), "ንጉስ", font=f_negus)
tw = bb[2]-bb[0]
d.line((58, 365, 130, 365), fill=gold, width=4)
d.line((382, 365, 454, 365), fill=gold, width=4)
d.text(((S-tw)/2, 332), "ንጉስ", font=f_negus, fill=gold, stroke_width=1)
# Brand wordmark
f_brand = font(53, True)
word = "BirrFlow"
bb = d.textbbox((0,0), word, font=f_brand)
d.text(((S-(bb[2]-bb[0]))/2, 410), word, font=f_brand, fill=(245, 248, 248, 255), stroke_width=1)
# Green underline
d.arc((78, 447, 434, 510), start=195, end=345, fill=(0, 235, 125, 255), width=6)

# Use the exact official artwork supplied by the app owner for every launcher density.
logo_path = Path(__file__).with_name("birrflow_icon_small.jpg")
if not logo_path.exists():
    raise SystemExit(f"Official BirrFlow logo asset missing: {logo_path}")
im = Image.open(logo_path).convert("RGBA")
# Keep the complete wordmark inside Android's adaptive-icon safe area.
# The canvas fills the launcher tile; only the artwork gets a small, centered inset.
safe_canvas = Image.new("RGBA", (512, 512), (5, 9, 10, 255))
safe_art = im.resize((420, 420), Image.Resampling.LANCZOS)
safe_canvas.alpha_composite(safe_art, ((512 - 420) // 2, (512 - 420) // 2))
im = safe_canvas

manifest = ROOT / "AndroidManifest.xml"
if not manifest.exists():
    raise SystemExit("AndroidManifest.xml not found")
xml = manifest.read_text()
m = re.search(r'android:icon\s*=\s*"@mipmap/([^"]+)"', xml)
icon_name = m.group(1) if m else "ic_launcher"
# The manifest previously pointed at the legacy crown vector (@drawable/negus_launcher),
# so the generated official artwork was never used by Android launchers.
icon_name = "ic_launcher"
xml = re.sub(r'android:icon\s*=\s*"[^"]+"', 'android:icon="@mipmap/ic_launcher"', xml)
xml = re.sub(r'android:roundIcon\s*=\s*"[^"]+"', 'android:roundIcon="@mipmap/ic_launcher_round"', xml)
manifest.write_text(xml)

dirs = sorted(RES.glob("mipmap*"))
if not dirs:
    dirs = [RES / "mipmap-mdpi"]
    dirs[0].mkdir(parents=True, exist_ok=True)
sizes = {"mipmap-mdpi":48, "mipmap-hdpi":72, "mipmap-xhdpi":96, "mipmap-xxhdpi":144, "mipmap-xxxhdpi":192}
for folder in dirs:
    if folder.is_dir() and folder.name in sizes:
        size = sizes[folder.name]
        im.resize((size,size), Image.Resampling.LANCZOS).save(folder / f"{icon_name}.png", optimize=True)
        # Replace round launcher too when the project has one
        if (folder / f"{icon_name}_round.png").exists():
            im.resize((size,size), Image.Resampling.LANCZOS).save(folder / f"{icon_name}_round.png", optimize=True)

# Android 8+ adaptive icon: artwork already includes a full-bleed black canvas.
anydpi = RES / "mipmap-anydpi-v26"
if anydpi.exists():
    foreground_name = f"{icon_name}_foreground"
    # Android adaptive icons mask the outer edges. Keep the complete square logo
    # inside the safe area, with a matching dark background filling the mask.
    fg = Image.new("RGBA", (512, 512), (5, 9, 10, 255))
    safe_size = 368  # 72% of canvas: preserves the complete logo on Samsung masks
    artwork = im.resize((safe_size, safe_size), Image.Resampling.LANCZOS)
    fg.alpha_composite(artwork, ((512-safe_size)//2, (512-safe_size)//2))
    (RES / "mipmap-xxxhdpi").mkdir(parents=True, exist_ok=True)
    fg.save(RES / "mipmap-xxxhdpi" / f"{foreground_name}.png", optimize=True)
    (RES / "values").mkdir(exist_ok=True)
    colors = RES / "values" / "birrflow_brand_colors.xml"
    colors.write_text("""<resources><color name="birrflow_brand_background">#05090A</color></resources>""")
    adaptive = f'''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/birrflow_brand_background"/>
    <foreground android:drawable="@mipmap/{foreground_name}"/>
</adaptive-icon>'''
    (anydpi / f"{icon_name}.xml").write_text(adaptive)
    round_xml = anydpi / f"{icon_name}_round.xml"
    if round_xml.exists():
        round_xml.write_text(adaptive)

print(f"Applied NEGUS / BirrFlow launcher branding to @{icon_name}")
