"""Tạo từng đoạn nhạc dự phòng từ năm MP3 đang có cho máy không hỗ trợ MP3."""
from pathlib import Path
import subprocess
import wave

import imageio_ffmpeg

root = Path(__file__).resolve().parent / "res"
out = root / "pcm"
out.mkdir(exist_ok=True)
for track in range(5):
    mp3 = root / "snd" / f"bgm{track}.mp3"
    raw = subprocess.check_output([imageio_ffmpeg.get_ffmpeg_exe(), "-v", "error",
                                   "-i", str(mp3), "-ac", "1", "-ar", "11025", "-f", "s16le", "-"])
    size = 4 * 11025 * 2
    for i, off in enumerate(range(0, len(raw), size)):
        with wave.open(str(out / f"{track}-{i}.wav"), "wb") as w:
            w.setparams((1, 2, 11025, 0, 'NONE', 'NONE'))
            w.writeframes(raw[off:off+size])

