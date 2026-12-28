# -*- coding: utf-8 -*-
"""
Chuẩn hóa âm lượng & cắt khoảng lặng đầu cho 16 file WAV gốc (s00..s15.wav) và bổ sung
6 âm thanh chiêu thức/bắn xa còn thiếu (s16..s21.wav), chuẩn 11025 Hz 8-bit PCM mono cho Nokia E72:

Vấn đề gốc:
  - s09.wav (Kiếm): 533ms im lặng đầu + biên độ chỉ 14/128 (-19 dB) -> bị cắt trước khi kịp kêu!
  - s14.wav (Boss gầm): 269ms im lặng đầu + biên độ 12/128 (-20 dB) -> chìm hẳn sau nhạc nền!
  - s00..s15 đều có 47..239ms im lặng đầu & biên độ chỉ 20..40% trong khi BGM chạy 100%.
  - Thiếu hẳn âm thanh riêng cho: Băng (s16), Bóng tối/Ám sát (s17), Búa/Địa chấn (s18),
    Hồi máu/Thánh quang (s19), Lốc xoáy gió (s20), Bắn xa thường (s21).

Chạy: python -B sfx_fix.py  (sao lưu bản gốc vào snd_orig/ ngoài res/ một lần)
"""
import math
import random
import shutil
import wave
from pathlib import Path

HERE = Path(__file__).resolve().parent
SND_DIR = HERE / "res" / "snd"
ORIG_DIR = HERE / "snd_orig"
SR = 11025


def read_wav_f(path):
    with wave.open(str(path), "rb") as w:
        assert w.getnchannels() == 1 and w.getsampwidth() == 1
        raw = w.readframes(w.getnframes())
    return [(b - 128) / 128.0 for b in raw]


def write_wav_f(path, samples):
    # Soft-clip nhẹ giữ độ dày âm rồi chuẩn hóa đỉnh về 0.90 (112/128) cho loa Nokia E72 nghe rõ trên nền BGM
    peak = max((abs(x) for x in samples), default=0.0)
    if peak > 1e-6:
        gain = 1.25 / peak
        samples = [math.tanh(x * gain) for x in samples]
        peak2 = max((abs(x) for x in samples), default=1.0)
        scale = 0.90 / peak2
        samples = [x * scale for x in samples]
    # Fade-out 8ms cuối tránh tiếng click trên loa E72
    fade = min(len(samples), int(SR * 0.008))
    for i in range(fade):
        samples[len(samples) - 1 - i] *= i / float(fade)
    out = bytearray(len(samples))
    for i, x in enumerate(samples):
        v = int(round(x * 124.0 + 128.0))
        if v < 2:
            v = 2
        elif v > 253:
            v = 253
        out[i] = v
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(1)
        w.setframerate(SR)
        w.writeframes(bytes(out))


def trim_and_boost(samples, max_dur_s=0.80):
    peak = max((abs(x) for x in samples), default=0.0)
    if peak < 1e-4:
        return samples
    thr = max(0.025, peak * 0.10)
    start = 0
    for i, x in enumerate(samples):
        if abs(x) >= thr:
            start = max(0, i - int(SR * 0.003))
            break
    end = len(samples)
    for i in range(len(samples) - 1, start, -1):
        if abs(samples[i]) >= thr * 0.5:
            end = min(len(samples), i + int(SR * 0.025))
            break
    trimmed = samples[start:end]
    max_n = int(SR * max_dur_s)
    if len(trimmed) > max_n:
        trimmed = trimmed[:max_n]
    # Fade-in 2ms để không nổ bụp
    fi = min(len(trimmed), int(SR * 0.002))
    for i in range(fi):
        trimmed[i] *= i / float(fi)
    return trimmed


def lp_noise(n, seed, alpha):
    rnd = random.Random(seed)
    out = [0.0] * n
    y = 0.0
    for i in range(n):
        y = y + alpha * ((rnd.random() * 2.0 - 1.0) - y)
        out[i] = y
    return out


def gen_sword_slash():
    """s09.wav: Tiếng vung kiếm sắc + tiếng keng kim loại (0.42s)."""
    n = int(SR * 0.42)
    ns = lp_noise(n, 901, 0.38)
    out = [0.0] * n
    for i in range(n):
        t = i / float(SR)
        # Vung gió cắt nhanh 0..0.18s
        whoosh = math.sin(math.pi * min(1.0, t / 0.18)) ** 1.4 if t < 0.18 else 0.0
        # Tiếng thép vang 0.04..0.42s
        ring_env = math.exp(-(t - 0.04) * 11.0) if t >= 0.04 else (t / 0.04)
        f1 = 1650.0 - t * 900.0
        f2 = 2480.0 - t * 1100.0
        ring = 0.55 * math.sin(2 * math.pi * f1 * t) + 0.35 * math.sin(2 * math.pi * f2 * t)
        punch = math.sin(2 * math.pi * (240.0 - t * 450.0) * t) * math.exp(-t * 28.0)
        out[i] = ns[i] * whoosh * 1.45 + ring * ring_env * 0.65 + punch * 0.65
    return out


def gen_boss_roar():
    """s14.wav: Tiếng gầm trầm uy lực của Đại Boss (0.68s)."""
    n = int(SR * 0.68)
    ns = lp_noise(n, 1401, 0.16)
    out = [0.0] * n
    phase = 0.0
    for i in range(n):
        t = i / float(SR)
        env = min(1.0, t / 0.04) * math.exp(-max(0.0, t - 0.14) * 4.0)
        freq = 135.0 - 58.0 * (t / 0.68) + 14.0 * math.sin(2 * math.pi * 24.0 * t)
        phase += 2 * math.pi * freq / SR
        growl = math.tanh(2.4 * (math.sin(phase) + 0.55 * math.sin(phase * 2.01) + 0.3 * math.sin(phase * 3.03)))
        out[i] = (0.72 * growl + 0.85 * ns[i]) * env
    return out


def gen_ice_shatter():
    """s16.wav: Băng tinh vỡ giòn (0.48s)."""
    n = int(SR * 0.48)
    ns = lp_noise(n, 1601, 0.65)
    out = [0.0] * n
    tones = (1760.0, 2349.0, 2793.0, 3520.0)
    for i in range(n):
        t = i / float(SR)
        burst = math.exp(-t * 18.0)
        shimmer = 0.0
        for idx, f in enumerate(tones):
            dt = t - idx * 0.032
            if dt >= 0.0:
                shimmer += math.sin(2 * math.pi * f * dt) * math.exp(-dt * 9.5)
        out[i] = ns[i] * burst * 0.95 + shimmer * 0.38
    return out


def gen_dark_slash():
    """s17.wav: Trảm bóng tối / Xúc tu vực thẳm (0.48s)."""
    n = int(SR * 0.48)
    ns = lp_noise(n, 1701, 0.25)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / float(SR)
        env = min(1.0, t / 0.02) * math.exp(-t * 5.8)
        f = 520.0 * math.exp(-t * 4.5) + 95.0
        ph += 2 * math.pi * f / SR
        bite = math.tanh(2.0 * math.sin(ph) + 0.8 * math.sin(ph * 1.498))  # quãng tam toàn u ám
        crit_ping = math.sin(2 * math.pi * (1480.0 - t * 1200.0) * t) * math.exp(-t * 19.0)
        out[i] = (0.65 * bite + 0.70 * ns[i]) * env + 0.50 * crit_ping
    return out


def gen_earth_slam():
    """s18.wav: Búa thần giáng địa chấn (0.52s)."""
    n = int(SR * 0.52)
    ns = lp_noise(n, 1801, 0.14)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / float(SR)
        f = 180.0 * math.exp(-t * 10.0) + 48.0
        ph += 2 * math.pi * f / SR
        thud = math.sin(ph) * math.exp(-t * 6.5)
        rumble = ns[i] * math.exp(-t * 4.8) * 1.35
        crack = ns[i] * math.exp(-t * 35.0) * 1.2
        out[i] = thud * 0.95 + rumble + crack
    return out


def gen_holy_heal():
    """s19.wav: Hồi máu / Hào quang thánh thiện (0.52s)."""
    n = int(SR * 0.52)
    out = [0.0] * n
    notes = (523.25, 659.25, 783.99, 1046.50, 1318.51)  # hợp âm Đô trưởng đi lên
    for i in range(n):
        t = i / float(SR)
        v = 0.0
        for idx, f in enumerate(notes):
            dt = t - idx * 0.055
            if dt >= 0.0:
                env = min(1.0, dt / 0.01) * math.exp(-dt * 7.5)
                v += (math.sin(2 * math.pi * f * dt) + 0.3 * math.sin(4 * math.pi * f * dt)) * env
        out[i] = v * 0.36
    return out


def gen_wind_vortex():
    """s20.wav: Lốc xoáy gió / Kiếm bão (0.46s)."""
    n = int(SR * 0.46)
    ns1 = lp_noise(n, 2001, 0.32)
    ns2 = lp_noise(n, 2002, 0.09)
    out = [0.0] * n
    for i in range(n):
        t = i / float(SR)
        env = math.sin(math.pi * (t / 0.46)) ** 0.8
        swirl = 0.65 + 0.35 * math.sin(2 * math.pi * 11.0 * t)
        whistle = math.sin(2 * math.pi * (420.0 + 360.0 * math.sin(math.pi * t / 0.46)) * t) * 0.25
        out[i] = ((ns1[i] - ns2[i]) * 1.45 * swirl + whistle) * env
    return out


def gen_bow_shot():
    """s21.wav: Bắn cung / đạn phép cơ bản (0.14s, gọn nhẹ)."""
    n = int(SR * 0.14)
    ns = lp_noise(n, 2101, 0.45)
    out = [0.0] * n
    ph = 0.0
    for i in range(n):
        t = i / float(SR)
        f = 760.0 * math.exp(-t * 16.0) + 190.0
        ph += 2 * math.pi * f / SR
        twang = math.sin(ph) * math.exp(-t * 22.0)
        zip_s = ns[i] * math.exp(-t * 26.0)
        out[i] = twang * 0.7 + zip_s * 0.8
    return out


def main():
    if not ORIG_DIR.exists():
        ORIG_DIR.mkdir()
        for i in range(16):
            p = SND_DIR / f"s{i:02d}.wav"
            shutil.copyfile(p, ORIG_DIR / p.name)

    # 1. Cắt khoảng lặng đầu & chuẩn hóa âm lượng toàn bộ s00..s15 (trừ s09 & s14 bị lỗi gần như câm)
    for i in range(16):
        if i in (9, 14):
            continue
        raw = read_wav_f(ORIG_DIR / f"s{i:02d}.wav")
        trimmed = trim_and_boost(raw, max_dur_s=0.75 if i != 4 else 0.95)
        write_wav_f(SND_DIR / f"s{i:02d}.wav", trimmed)

    # 2. Thay s09 (Kiếm) & s14 (Boss gầm) bị lỗi câm, và thêm s16..s21
    write_wav_f(SND_DIR / "s09.wav", gen_sword_slash())
    write_wav_f(SND_DIR / "s14.wav", gen_boss_roar())
    write_wav_f(SND_DIR / "s16.wav", gen_ice_shatter())
    write_wav_f(SND_DIR / "s17.wav", gen_dark_slash())
    write_wav_f(SND_DIR / "s18.wav", gen_earth_slam())
    write_wav_f(SND_DIR / "s19.wav", gen_holy_heal())
    write_wav_f(SND_DIR / "s20.wav", gen_wind_vortex())
    write_wav_f(SND_DIR / "s21.wav", gen_bow_shot())
    print("SFX_FIX_OK: 22 WAV files ready (s00..s21)")


if __name__ == "__main__":
    main()
