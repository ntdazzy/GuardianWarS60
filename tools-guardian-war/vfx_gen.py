# -*- coding: utf-8 -*-
"""
Vẽ lại các dải hiệu ứng chiêu thức bị cắt sai khi trích xuất (res/vfx/fxNN.png, 6 khung 52x52, nền trong suốt).

Lỗi gốc:
  fx01 = sprite nhân vật Monkey King (không phải hiệu ứng)  -> vẽ lại: Lốc xoáy gió
  fx02 = hoa hồng khổng lồ dùng cho MỌI chiêu cung tên      -> chuyển sang fx12 (Poison Rose), vẽ fx02: Mưa tên
  fx03 = khung 1 cầu lửa, khung 2-6 là đuốc/đèn bản đồ     -> vẽ lại: Nổ lửa
  fx07 = sprite nhân vật Joker                              -> vẽ lại: Trảm bóng tối (lưỡi liềm tím)
  fx08 = mảnh vụn trộn lẫn (máu, vòng, lưỡi hái, khung rỗng) -> vẽ lại: Pháo năng lượng
  fx11 = khung cuối là khung UI                             -> thay khung cuối bằng khung 5 mờ dần

Chạy: python -B vfx_gen.py   (ghi đè res/vfx; bản gốc lưu một lần ở vfx_orig/ để tái tạo)
"""
import math
import random
import shutil
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
VFX = HERE / "res" / "vfx"
F = 52            # kích thước khung
N = 6             # số khung
C = F // 2


def strip():
    return Image.new("RGBA", (F * N, F), (0, 0, 0, 0))


def frame():
    return Image.new("RGBA", (F, F), (0, 0, 0, 0))


def put(img, x, y, col):
    x, y = int(round(x)), int(round(y))
    if 0 <= x < F and 0 <= y < F:
        img.putpixel((x, y), col)


def outline(img, col):
    """Viền 1px màu tối quanh mọi điểm ảnh đặc -> nét pixel art rõ trên mọi nền bản đồ."""
    src = img.copy()
    px = src.load()
    for y in range(F):
        for x in range(F):
            if px[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < F and 0 <= ny < F and px[nx, ny][3] > 0 and px[nx, ny][:3] != col[:3]:
                        img.putpixel((x, y), col)
                        break
    return img


def arc_band(img, cx, cy, r_in, r_out, a0, a1, cols, squash=1.0):
    """Dải cung tròn (lưỡi liềm / vòng gió) tô theo bán kính, cols = [ngoài -> trong]."""
    steps = max(8, int(abs(a1 - a0) * r_out / 1.2))
    for i in range(steps + 1):
        a = a0 + (a1 - a0) * i / steps
        t = i / steps
        thick = r_out - r_in
        w = thick * math.sin(math.pi * t)          # mảnh ở hai đầu, dày ở giữa
        r = r_in
        while r <= r_in + max(1.0, w):
            k = (r - r_in) / max(1.0, w)
            col = cols[min(len(cols) - 1, int(k * len(cols)))]
            put(img, cx + math.cos(a) * r, cy + math.sin(a) * r * squash, col)
            r += 0.5


def disc(img, cx, cy, r, col):
    d = ImageDraw.Draw(img)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=col)


# ----------------------------------------------------------------------------- fx01 Lốc xoáy gió
def gen_whirlwind():
    s = strip()
    cols = [(40, 110, 70, 255), (120, 230, 150, 255), (220, 255, 230, 255)]
    for f in range(N):
        im = frame()
        rot = f * 1.05
        grow = 8 + f * 3
        fade = f >= 4
        for k in range(3):
            base = rot + k * (2 * math.pi / 3)
            r = grow + k * 2
            arc_band(im, C, C + 4, r - 5, r + 5, base, base + 2.3, cols, squash=0.55)
        # cột gió dọc
        for y in range(C - 16 + f * 2, C + 10):
            w = 3 + (C + 10 - y) // 6
            for x in range(-w, w + 1):
                if (x + y + f) % 4 == 0:
                    put(im, C + x + int(math.sin(y * 0.4 + f) * 3), y, cols[1])
        # lá bay
        rnd = random.Random(f)
        for _ in range(6):
            a = rnd.random() * 6.28 + rot
            rr = grow + 6 + rnd.random() * 6
            put(im, C + math.cos(a) * rr, C + 4 + math.sin(a) * rr * 0.55, (255, 255, 255, 255))
        if fade:
            im = fade_img(im, 0.55 if f == 4 else 0.3)
        s.paste(outline(im, (16, 40, 28, 255)), (f * F, 0))
    return s


# ----------------------------------------------------------------------------- fx02 Mưa tên
def gen_arrow_volley():
    s = strip()
    shaft = (240, 220, 160, 255)
    head = (255, 255, 255, 255)
    fletch = (230, 80, 70, 255)
    for f in range(N):
        im = frame()
        rnd = random.Random(7)
        for i in range(7):
            ox = rnd.randint(-18, 18)
            land_y = C + 8 + rnd.randint(-6, 8)
            prog = min(1.0, (f + 1) / 3.0 - i * 0.07)
            if prog <= 0:
                continue
            tip_y = land_y - (1 - prog) * 30
            tip_x = C + ox + (1 - prog) * 10
            for t in range(10):                       # thân tên chéo, dày 2px
                put(im, tip_x + t * 0.45, tip_y - t, shaft)
                put(im, tip_x + t * 0.45 + 1, tip_y - t, shaft)
            put(im, tip_x, tip_y, head)
            put(im, tip_x + 1, tip_y, head)
            put(im, tip_x - 1, tip_y - 1, head)
            put(im, tip_x + 2, tip_y - 1, head)
            for q in range(3):
                put(im, tip_x + 4 + q, tip_y - 9 - q, fletch)
                put(im, tip_x + 3 + q, tip_y - 10 - q, fletch)
            if prog >= 1.0 and f >= 2:                 # tia lửa khi cắm xuống
                sp = (255, 230, 90, 255)
                for a in range(0, 360, 60):
                    rr = 2 + (f - 2)
                    put(im, tip_x + math.cos(math.radians(a)) * rr, tip_y + math.sin(math.radians(a)) * rr * 0.6, sp)
        if f >= 4:
            im = fade_img(im, 0.6 if f == 4 else 0.3)
        s.paste(outline(im, (50, 30, 20, 255)), (f * F, 0))
    return s


# ----------------------------------------------------------------------------- fx03 Nổ lửa
def gen_fire_burst():
    s = strip()
    ring = [(120, 20, 10, 255), (230, 70, 20, 255), (255, 160, 40, 255), (255, 235, 120, 255), (255, 255, 230, 255)]
    radii = [6, 12, 17, 20, 21, 20]
    for f in range(N):
        im = frame()
        r = radii[f]
        layers = 5 if f < 3 else (4 if f == 3 else 3)
        for li in range(layers):
            rr = r - li * (r / 5.0)
            if rr < 1:
                break
            col = ring[li] if f < 4 else ring[max(0, li - 1)]
            rnd = random.Random(f * 10 + li)
            for a in range(0, 360, 6):                # mép lửa răng cưa
                jag = rnd.randint(-2, 2) if li == 0 else 0
                ex = C + math.cos(math.radians(a)) * (rr + jag)
                ey = C + 4 + math.sin(math.radians(a)) * (rr + jag) * 0.8
                ImageDraw.Draw(im).line((C, C + 4, ex, ey), fill=col)
        if f >= 3:                                    # khói xám bay lên
            smoke = (90, 80, 76, 255)
            for k in range(5):
                disc(im, C - 12 + k * 6, C - 4 - (f - 3) * 5 - (k % 2) * 3, 3 + (f - 3), smoke)
        rnd = random.Random(99 + f)                   # tàn lửa
        for _ in range(8 + f * 2):
            a = rnd.random() * 6.28
            d = r + 2 + rnd.random() * 6
            put(im, C + math.cos(a) * d, C + 4 + math.sin(a) * d * 0.8, (255, 200, 60, 255))
        if f == 5:
            im = fade_img(im, 0.45)
        s.paste(outline(im, (50, 10, 6, 255)), (f * F, 0))
    return s


# ----------------------------------------------------------------------------- fx07 Trảm bóng tối
def gen_shadow_slash():
    s = strip()
    cols = [(70, 10, 90, 255), (170, 40, 200, 255), (240, 120, 255, 255), (255, 230, 255, 255)]
    for f in range(N):
        im = frame()
        sweep = min(1.0, (f + 1) / 3.0)
        a0 = math.radians(-150)
        a1 = a0 + math.radians(220) * sweep
        if f <= 3:
            arc_band(im, C, C + 2, 13, 22, a0, a1, cols)
        if f >= 1:                                    # nhát chém thứ hai ngược chiều
            sw2 = min(1.0, f / 3.0)
            b0 = math.radians(30)
            arc_band(im, C + 2, C + 4, 8, 15, b0, b0 + math.radians(200) * sw2, cols[1:])
        if f >= 3:                                    # mảnh bóng tối vỡ ra
            rnd = random.Random(f)
            for _ in range(10 + (f - 3) * 4):
                a = rnd.random() * 6.28
                d = 10 + (f - 3) * 5 + rnd.random() * 6
                put(im, C + math.cos(a) * d, C + 2 + math.sin(a) * d, cols[2])
        if f >= 4:
            im = fade_img(im, 0.6 if f == 4 else 0.3)
        s.paste(outline(im, (24, 0, 34, 255)), (f * F, 0))
    return s


# ----------------------------------------------------------------------------- fx08 Pháo năng lượng
def gen_energy_blast():
    s = strip()
    cols = [(20, 70, 140, 255), (60, 170, 255, 255), (160, 230, 255, 255), (255, 255, 255, 255)]
    for f in range(N):
        im = frame()
        d = ImageDraw.Draw(im)
        core = [4, 9, 13, 15, 12, 7][f]
        for li, col in enumerate(cols):
            rr = core - li * (core / 4.0)
            if rr >= 1:
                d.ellipse((C - rr, C + 2 - rr, C + rr, C + 2 + rr), fill=col)
        # tia năng lượng toả ra
        rays = 8
        for k in range(rays):
            a = k * (2 * math.pi / rays) + f * 0.25
            ln = core + 4 + f * 3
            col = cols[2] if k % 2 == 0 else cols[1]
            for t in range(int(core), int(ln)):
                put(im, C + math.cos(a) * t, C + 2 + math.sin(a) * t, col)
        if f >= 2:                                    # sóng xung kích
            rr = 10 + f * 4
            d.ellipse((C - rr, C + 2 - rr * 0.6, C + rr, C + 2 + rr * 0.6), outline=cols[1])
        if f >= 4:
            im = fade_img(im, 0.6 if f == 4 else 0.3)
        s.paste(outline(im, (8, 24, 60, 255)), (f * F, 0))
    return s


def fade_img(im, k):
    out = im.copy()
    px = out.load()
    rnd = random.Random(int(k * 1000))
    for y in range(F):
        for x in range(F):
            r, g, b, a = px[x, y]
            if a and rnd.random() > k:                # mờ dần kiểu pixel (dither) thay vì alpha mềm
                px[x, y] = (0, 0, 0, 0)
    return out


def fix_tentacle_last_frame(path):
    im = Image.open(path).convert("RGBA")
    f4 = im.crop((4 * F, 0, 5 * F, F))
    im.paste(Image.new("RGBA", (F, F), (0, 0, 0, 0)), (5 * F, 0))
    im.paste(fade_img(f4, 0.35), (5 * F, 0))
    return im


def fix_aura_tail_frames(path):
    """Khắc phục fx10.png có khung 4 quá mảnh (31px) & khung 5 trống hoàn toàn (0px) -> tan mượt ở 60 FPS."""
    im = Image.open(path).convert("RGBA")
    f3 = im.crop((3 * F, 0, 4 * F, F))
    blank = Image.new("RGBA", (F, F), (0, 0, 0, 0))
    im.paste(blank, (4 * F, 0))
    im.paste(fade_img(f3, 0.58), (4 * F, 0))
    im.paste(blank, (5 * F, 0))
    im.paste(fade_img(f3, 0.28), (5 * F, 0))
    return im


def save_indexed_p(im, path):
    """Lưu PNG bảng màu 8-bit P + trong suốt 1-bit tRNS (không mất điểm ảnh, blit nhanh gấp 3-4x trên ARM11 E72)."""
    rgba = im.convert("RGBA")
    px = list(rgba.getdata())
    colors, cmap = [], {}
    for r, g, b, a in px:
        if a >= 128 and (r, g, b) not in cmap:
            if len(colors) < 255:
                cmap[(r, g, b)] = len(colors) + 1
                colors.append((r, g, b))
    if len(colors) <= 255 and all((a < 128) or ((r, g, b) in cmap) for r, g, b, a in px):
        pal = [0, 0, 0]
        for r, g, b in colors:
            pal.extend([r, g, b])
        pal.extend([0] * (768 - len(pal)))
        out = Image.new("P", rgba.size)
        out.putpalette(pal)
        out.putdata([0 if a < 128 else cmap[(r, g, b)] for r, g, b, a in px])
        out.save(path, optimize=True, transparency=0)
    else:
        rgba.save(path, optimize=True)


def main():
    backup = HERE / "vfx_orig"      # ngoài res/ để không bị đóng vào JAR
    if not backup.exists():
        backup.mkdir()
        for n in ("fx01", "fx02", "fx03", "fx07", "fx08", "fx10", "fx11"):
            shutil.copyfile(VFX / f"{n}.png", backup / f"{n}.png")
    elif not (backup / "fx10.png").exists():
        shutil.copyfile(VFX / "fx10.png", backup / "fx10.png")
    if not (VFX / "fx12.png").exists():
        shutil.copyfile(backup / "fx02.png", VFX / "fx12.png")   # hoa hồng giữ cho Poison Rose
    save_indexed_p(gen_whirlwind(), VFX / "fx01.png")
    save_indexed_p(gen_arrow_volley(), VFX / "fx02.png")
    save_indexed_p(gen_fire_burst(), VFX / "fx03.png")
    save_indexed_p(gen_shadow_slash(), VFX / "fx07.png")
    save_indexed_p(gen_energy_blast(), VFX / "fx08.png")
    save_indexed_p(fix_aura_tail_frames(backup / "fx10.png"), VFX / "fx10.png")
    save_indexed_p(fix_tentacle_last_frame(backup / "fx11.png"), VFX / "fx11.png")
    print("VFX_GEN_OK")


if __name__ == "__main__":
    main()
