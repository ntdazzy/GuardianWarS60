# -*- coding: utf-8 -*-
"""
Sửa 8 bộ sprite anh hùng có khung hình bị cắt sai / thu nhỏ bất thường từ bản trích xuất ban đầu:
  h/52.png (Void Knight)    : khung 5..7 bị nhầm sang sprite King Arthur -> dựng lại từ chính Void Knight + chém tím
  h/44.png (King Arthur)    : khung 7 bị thu nhỏ thành chấm 6px          -> dựng nối tiếp từ khung 6 + vệt kiếm hoàng kim
  h/46.png (Dark Blade)     : khung 2..7 bị thu nhỏ một nửa              -> dựng bước chạy & nhát chém từ khung 0..1 nguyên cỡ
  h/40.png (Cannon Girl)    : khung 6 bị thu nhỏ do lóe nòng pháo        -> dùng khung 5 nguyên cỡ + lóe lửa nòng pháo
  h/38.png (Monkey King)    : khung 7 bị thu nhỏ do vung gậy             -> dùng khung 6 nguyên cỡ + vệt gậy hoàng kim
  h/22.png (Valkyrie Arael) : khung 6..7 bị thu nhỏ do thương dài        -> dùng khung 5 nguyên cỡ + vệt thương ánh sáng
  h/29.png (Winter)         : khung 6 bị thu nhỏ do mảnh băng            -> dùng khung 7 nguyên cỡ + tia băng lam
  h/31.png (Poseidon)       : khung 6 bị thu nhỏ do luồng nước           -> dùng khung 7 nguyên cỡ + sóng nước lam

Chạy: python -B fix_sprites.py  (sao lưu bản cũ vào h_orig/ ngoài res/ một lần)
"""
import math
import shutil
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
H_DIR = HERE / "res" / "h"
ORIG_DIR = HERE / "h_orig"
FW, FH = 40, 40

TARGETS = ("22.png", "29.png", "31.png", "38.png", "40.png", "44.png", "46.png", "52.png")


def get_frame(sheet, idx):
    return sheet.crop((idx * FW, 0, (idx + 1) * FW, FH))


def put_frame(sheet, idx, im):
    sheet.paste(Image.new("RGBA", (FW, FH), (0, 0, 0, 0)), (idx * FW, 0))
    sheet.paste(im, (idx * FW, 0))


def shift_frame(im, dx, dy):
    out = Image.new("RGBA", (FW, FH), (0, 0, 0, 0))
    out.alpha_composite(im, (dx, dy))
    return out


def draw_slash_arc(im, cx, cy, r_in, r_out, a0_deg, a1_deg, outer_col, inner_col):
    """Vẽ vệt chém / luồng chiêu 16-bit gọn trong khung 40x40, khớp phong cách các tướng gốc."""
    out = im.copy()
    px = out.load()
    a0 = math.radians(a0_deg)
    a1 = math.radians(a1_deg)
    steps = 48
    for i in range(steps + 1):
        t = i / steps
        ang = a0 + (a1 - a0) * t
        thick = (r_out - r_in) * math.sin(math.pi * t)
        r = r_in
        while r <= r_in + max(1.0, thick):
            x = int(round(cx + math.cos(ang) * r))
            y = int(round(cy + math.sin(ang) * r))
            if 0 <= x < FW and 0 <= y < FH:
                col = inner_col if (r - r_in) > thick * 0.45 else outer_col
                px[x, y] = col
            r += 0.5
    return out


def draw_burst_dots(im, points, col_core, col_edge):
    out = im.copy()
    px = out.load()
    for (x, y, big) in points:
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < FW and 0 <= ny < FH:
                if dx == 0 and dy == 0:
                    px[nx, ny] = col_core
                elif big:
                    px[nx, ny] = col_edge
    return out


def load_orig(name):
    return Image.open(ORIG_DIR / name).convert("RGBA")


def fix_52_void_knight():
    sh = load_orig("52.png")
    f2, f3, f4 = get_frame(sh, 2), get_frame(sh, 3), get_frame(sh, 4)
    # Khung 5: giương kiếm lùi nhẹ; Khung 6: chém mạnh vòng tím lớn; Khung 7: dư âm chém tím
    f5 = shift_frame(f3, 1, -1)
    f6 = draw_slash_arc(shift_frame(f4, -2, 0), 14, 20, 9, 15, 110, 255, (140, 30, 210, 255), (240, 180, 255, 255))
    f7 = draw_slash_arc(shift_frame(f2, -1, 0), 13, 21, 10, 14, 130, 240, (110, 20, 175, 255), (215, 130, 255, 255))
    put_frame(sh, 5, f5)
    put_frame(sh, 6, f6)
    put_frame(sh, 7, f7)
    sh.save(H_DIR / "52.png", optimize=True)


def fix_44_king_arthur():
    sh = load_orig("44.png")
    f5, f6 = get_frame(sh, 5), get_frame(sh, 6)
    f7 = draw_slash_arc(shift_frame(f6, -1, 0), 18, 19, 10, 16, 115, 260, (60, 185, 255, 255), (255, 250, 200, 255))
    put_frame(sh, 7, f7)
    sh.save(H_DIR / "44.png", optimize=True)


def fix_46_dark_blade():
    sh = load_orig("46.png")
    f0, f1 = get_frame(sh, 0), get_frame(sh, 1)
    # Dựng chu kỳ chạy 2..4 & chém 5..7 giữ nguyên tỷ lệ khung 0..1
    put_frame(sh, 2, shift_frame(f0, -1, -2))
    put_frame(sh, 3, shift_frame(f1, 0, -1))
    put_frame(sh, 4, shift_frame(f0, 1, -2))
    put_frame(sh, 5, shift_frame(f1, 1, -1))
    f6 = draw_slash_arc(shift_frame(f0, -2, 0), 14, 21, 9, 15, 105, 255, (150, 35, 215, 255), (245, 210, 255, 255))
    f7 = draw_slash_arc(shift_frame(f1, -1, 0), 13, 22, 10, 14, 130, 245, (120, 25, 185, 255), (230, 170, 255, 255))
    put_frame(sh, 6, f6)
    put_frame(sh, 7, f7)
    sh.save(H_DIR / "46.png", optimize=True)


def fix_40_cannon_girl():
    sh = load_orig("40.png")
    f5 = get_frame(sh, 5)
    f6 = draw_burst_dots(
        shift_frame(f5, 2, 0),
        [(6, 23, True), (4, 20, True), (3, 26, True), (8, 18, False), (7, 29, False), (2, 23, False)],
        (255, 250, 200, 255),
        (255, 145, 40, 255),
    )
    put_frame(sh, 6, f6)
    sh.save(H_DIR / "40.png", optimize=True)


def fix_38_monkey_king():
    sh = load_orig("38.png")
    f6 = get_frame(sh, 6)
    f7 = draw_slash_arc(shift_frame(f6, -1, 0), 17, 19, 11, 16, 110, 255, (235, 145, 20, 255), (255, 245, 155, 255))
    put_frame(sh, 7, f7)
    sh.save(H_DIR / "38.png", optimize=True)


def fix_22_valkyrie():
    sh = load_orig("22.png")
    f5 = get_frame(sh, 5)
    f6 = draw_slash_arc(shift_frame(f5, -2, 0), 15, 21, 9, 15, 120, 250, (245, 190, 45, 255), (255, 255, 220, 255))
    f7 = draw_slash_arc(shift_frame(f5, -1, -1), 14, 20, 10, 14, 135, 245, (220, 160, 30, 255), (255, 250, 190, 255))
    put_frame(sh, 6, f6)
    put_frame(sh, 7, f7)
    sh.save(H_DIR / "22.png", optimize=True)


def fix_29_winter():
    sh = load_orig("29.png")
    f7 = get_frame(sh, 7)
    f6 = draw_burst_dots(
        shift_frame(f7, -1, -1),
        [(8, 16, True), (6, 22, True), (12, 12, True), (10, 26, False), (5, 14, False)],
        (240, 255, 255, 255),
        (90, 205, 255, 255),
    )
    put_frame(sh, 6, f6)
    sh.save(H_DIR / "29.png", optimize=True)


def fix_31_poseidon():
    sh = load_orig("31.png")
    f7 = get_frame(sh, 7)
    f6 = draw_slash_arc(shift_frame(f7, -1, 0), 15, 21, 9, 14, 125, 245, (45, 165, 245, 255), (205, 248, 255, 255))
    put_frame(sh, 6, f6)
    sh.save(H_DIR / "31.png", optimize=True)


def main():
    if not ORIG_DIR.exists():
        ORIG_DIR.mkdir()
        for name in TARGETS:
            shutil.copyfile(H_DIR / name, ORIG_DIR / name)
    fix_52_void_knight()
    fix_44_king_arthur()
    fix_46_dark_blade()
    fix_40_cannon_girl()
    fix_38_monkey_king()
    fix_22_valkyrie()
    fix_29_winter()
    fix_31_poseidon()
    print("FIX_SPRITES_OK: 8 hero sheets repaired")


if __name__ == "__main__":
    main()
