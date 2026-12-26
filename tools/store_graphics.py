"""Makes the Play Store pictures in store/graphics from phone screenshots.
Usage: python3 tools/store_graphics.py <folder with s1.png ... s5.png>   (needs Pillow)"""
import os
import sys
from PIL import Image, ImageDraw, ImageFont

root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
shots, out = sys.argv[1], os.path.join(root, "store/graphics")
BLUE, AMBER, PAGE, TEXT = "#1F5FBF", "#FFC53D", "#F0F6FF", "#242428"


def font(size, weight=800):
    f = ImageFont.truetype(os.path.join(root, "app/src/main/res/font/baloo2.ttf"), size)
    f.set_variation_by_axes([weight])
    return f


def icon(size):
    """The launcher icon's drawing (res/drawable/ic_front.xml), drawn four times too big and shrunk to be smooth."""
    big = size * 4
    im = Image.new("RGB", (big, big), BLUE)
    d = ImageDraw.Draw(im)
    k = big / 72  # the middle 72 of 108 units, as a launcher shows it
    p = lambda x, y: ((x - 18) * k, (y - 18) * k)
    d.line([p(34, 70), p(74, 38)], fill="white", width=round(5 * k))
    for x, y in ((34, 70), (74, 38)):
        cx, cy = p(x, y)
        d.ellipse([cx - 2.5 * k, cy - 2.5 * k, cx + 2.5 * k, cy + 2.5 * k], fill="white")
    for x, y in ((41, 56), (54, 66), (62, 40)):
        cx, cy = p(x, y)
        d.ellipse([cx - 5 * k, cy - 5 * k, cx + 5 * k, cy + 5 * k], fill=AMBER)
    return im.resize((size, size), Image.LANCZOS)


def rounded(im, r):
    mask = Image.new("L", im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, im.width - 1, im.height - 1], r, fill=255)
    return mask


icon(512).save(f"{out}/icon-512.png")

banner = Image.new("RGB", (1024, 500), BLUE)
d = ImageDraw.Draw(banner)
mark = icon(230)
banner.paste(mark, (60, 135))
d.text((330, 120), "ML Lab", font=font(110), fill="white")
d.text((334, 255), "Machine learning, Hinglish mein.", font=font(42, 700), fill="white")
d.text((334, 312), "Pictures dekho, code phone par chalao.", font=font(36, 600), fill="#DCE8FF")
banner.save(f"{out}/feature-1024x500.png")

for i, (words, color) in enumerate([
    ("Pictures se samjho,\nlambe text se nahi", "#2F62E8"), ("Asli Python phone par,\nbina internet ke", "#23242E"),
    ("Apne data par\nmodel banao", "#0F7F86"), ("Python se PyTorch\naur AI Engineer tak", "#7C3FCB"), ("Interview ki taiyari:\nsawaal aur jawab", "#B04C00"),
], 1):
    page = Image.new("RGB", (1080, 1920), color)
    d = ImageDraw.Draw(page)
    for n, line in enumerate(words.split("\n")):
        f = font(78)
        d.text(((1080 - d.textlength(line, font=f)) / 2, 70 + n * 92), line, font=f, fill="white")
    shot = Image.open(f"{shots}/s{i}.png").convert("RGB")
    shot = shot.crop((0, 48, shot.width, shot.height - 30))  # without the status bar
    shot = shot.resize((800, round(shot.height * 800 / shot.width)), Image.LANCZOS)
    page.paste(shot, (140, 310), rounded(shot, 48))
    page.save(f"{out}/phone-{i}.png")
print("made", sorted(os.listdir(out)))
