# -*- coding: utf-8 -*-
"""
Biên dịch mã nguồn Java J2ME sang Bytecode chuẩn CLDC 1.1 (major=47, minor=0, StackMap),
chuyển toàn bộ StringBuilder -> StringBuffer, kiểm định nghiêm ngặt tập lệnh & API CLDC 1.1 / MIDP 2.0,
kiểm tra 100% chuỗi tiếng Việt khớp bảng glyph /font.dat và đóng gói GUARDIAN-WAR-E72.jar cho Nokia E72.
"""
from hashlib import sha256
from pathlib import Path
import io
import shutil
from PIL import Image
import struct
import subprocess
import sys
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent          # tools-guardian-war
PROJ = HERE.parent                              # thư mục gốc repo
ROOT = HERE.parents[2]                          # (chỉ dùng khi nằm trong Gundam_Remake)
sys.path.insert(0, str(HERE))

from cldc11_compiler import (
    parse_class,
    serialize_class,
    downgrade_java8_to_cldc11,
    verify_cldc11_class,
)

SRC_DIR = HERE / "src"
RES_DIR = HERE / "res"
EMU_JAR = HERE / "lib" / "j2me-midp20-stubs.jar"   # header API MIDP-2.0 / CLDC-1.1 / MMAPI cho javac
OUT_DIR = PROJ / "dist"
OUT_JAR = OUT_DIR / "GUARDIAN-WAR-E72.jar"

PROTECTED_JARS = [
    ROOT / "dist" / "part2-max" / "MAX-E72.jar",
    ROOT / "dist" / "part1-zero" / "ZERO-E72.jar",
    ROOT / "dist" / "part2-max" / "MAX-FULL-E72.jar",
]

ALLOWED_CLDC11_CLASSES = {
    "java/lang/Object",
    "java/lang/String",
    "java/lang/StringBuffer",
    "java/lang/System",
    "java/lang/Runtime",
    "java/lang/Thread",
    "java/lang/Runnable",
    "java/lang/Integer",
    "java/lang/Class",
    "java/lang/Throwable",
    "java/lang/Exception",
    "java/lang/RuntimeException",
    "java/lang/Error",
    "java/lang/OutOfMemoryError",
    "java/lang/InterruptedException",
    "java/util/Random",
    "java/io/InputStream",
    "java/io/OutputStream",
    "java/io/DataInputStream",
    "java/io/DataOutputStream",
    "java/io/ByteArrayInputStream",
    "java/io/ByteArrayOutputStream",
    "java/io/IOException",
    "javax/microedition/midlet/MIDlet",
    "javax/microedition/lcdui/Display",
    "javax/microedition/lcdui/Displayable",
    "javax/microedition/lcdui/Canvas",
    "javax/microedition/lcdui/Graphics",
    "javax/microedition/lcdui/Image",
    "javax/microedition/lcdui/game/GameCanvas",
    "javax/microedition/lcdui/game/Sprite",
    "javax/microedition/rms/RecordStore",
    "javax/microedition/media/Manager",
    "javax/microedition/media/Player",
    "javax/microedition/media/Control",
    "javax/microedition/media/control/VolumeControl",
}


def load_font_dat_charset(font_dat: Path) -> set:
    raw = font_dat.read_bytes()
    cnt = struct.unpack_from(">H", raw, 0)[0]
    pos = 5
    chars = {"\n"}
    for _ in range(cnt):
        code = struct.unpack_from(">H", raw, pos)[0]
        chars.add(chr(code))
        pos += 8
    return chars


def rewrite_stringbuilder_and_downgrade(raw_cls: bytes, allowed_font_chars: set) -> bytes:
    """Đổi mọi tham chiếu java/lang/StringBuilder -> java/lang/StringBuffer rồi hạ xuống CLDC 1.1 (47.0 + StackMap)."""
    cls = parse_class(raw_cls)
    cp = cls["cp"]
    for i, entry in enumerate(cp):
        if entry is not None and entry[0] == 1:
            s = entry[1]
            if "java/lang/StringBuilder" in s:
                cp[i] = (1, s.replace("java/lang/StringBuilder", "java/lang/StringBuffer"))

    rewritten = serialize_class(cls)
    cldc_bytes = downgrade_java8_to_cldc11(rewritten)

    # Kiểm định hậu biên dịch: 100% lớp tham chiếu phải thuộc CLDC 1.1 + MIDP 2.0 + gói gw/*
    vcls = parse_class(cldc_bytes)
    vcp = vcls["cp"]
    this_name = vcp[vcp[vcls["this_cls"]][1]][1]
    verify_cldc11_class(cldc_bytes, this_name)

    for entry in vcp[1:]:
        if entry is None:
            continue
        if entry[0] == 7:  # CONSTANT_Class
            cname = vcp[entry[1]][1]
            if cname.startswith("["):
                # Mảng kiểu nguyên thủy hoặc mảng đối tượng
                base = cname.lstrip("[")
                if base.startswith("L") and base.endswith(";"):
                    cname = base[1:-1]
                else:
                    continue
            if not cname.startswith("gw/"):
                assert cname in ALLOWED_CLDC11_CLASSES, f"Lớp không thuộc CLDC 1.1 phát hiện trong {this_name}: {cname}"
        elif entry[0] == 8:  # CONSTANT_String literal -> kiểm tra 100% ký tự nằm trong font.dat!
            lit = vcp[entry[1]][1]
            for ch in lit:
                assert ch in allowed_font_chars, f"Chuỗi {lit!r} trong {this_name} chứa ký tự {ch!r} (U+{ord(ch):04X}) ngoài /font.dat!"

    return cldc_bytes


def build_jar(include_pcm: bool = False):
    protected_before = {p: sha256(p.read_bytes()).hexdigest() for p in PROTECTED_JARS if p.exists()}
    assert RES_DIR.exists() and (RES_DIR / "data.bin").exists(), "Hãy chạy extract_assets.py trước!"
    allowed_font_chars = load_font_dat_charset(RES_DIR / "font.dat")

    javac = shutil.which("javac")
    assert javac is not None, "Không tìm thấy javac!"
    java_files = sorted(SRC_DIR.rglob("*.java"))
    assert len(java_files) == 5, f"Thấy {len(java_files)} file .java: {java_files}"
    for jf in java_files:
        src_txt = jf.read_text(encoding="utf-8")
        assert ".class." not in src_txt and ".class)" not in src_txt, (
            f"Phát hiện class literal Java 5+ (ldc CONSTANT_Class gây VerifyError trên CLDC 1.1) trong {jf.name}!"
        )

    compiled_classes = {}
    with tempfile.TemporaryDirectory() as td:
        tdir = Path(td)
        cmd = [
            javac,
            "--release", "8",
            "-g:none",
            "-encoding", "UTF-8",
            "-cp", str(EMU_JAR),
            "-d", str(tdir),
        ] + [str(f) for f in java_files]
        res = subprocess.run(cmd, capture_output=True, text=True)
        if res.returncode != 0:
            raise RuntimeError(f"Lỗi biên dịch javac:\n{res.stdout}\n{res.stderr}")

        for cf in sorted(tdir.rglob("*.class")):
            rel = cf.relative_to(tdir).as_posix()
            compiled_classes[rel] = rewrite_stringbuilder_and_downgrade(cf.read_bytes(), allowed_font_chars)

    # Tạo MANIFEST.MF chuẩn Symbian S60v3 (mọi dòng < 72 UTF-8 byte!)
    manifest_lines = [
        "Manifest-Version: 1.0",
        "MIDlet-Name: Guardian War E72",
        "MIDlet-Version: 1.0.0",
        "MIDlet-Vendor: Fansipan-E72Port",
        "MIDlet-Icon: /icon.png",
        "MIDlet-1: Guardian War,/icon.png,gw.GuardianWarMIDlet",
        "MicroEdition-Configuration: CLDC-1.1",
        "MicroEdition-Profile: MIDP-2.0",
        "Nokia-MIDlet-Original-Display-Size: 320,240",
        "Nokia-MIDlet-Target-Display-Size: 320,240",
        "Nokia-MIDlet-no-exit: true",
        "",
    ]
    manifest_bytes = "\r\n".join(manifest_lines).encode("utf-8")
    for ln in manifest_lines:
        assert len(ln.encode("utf-8")) <= 70, f"Dòng MANIFEST quá 70 byte cho Symbian: {ln}"

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(OUT_JAR, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        zi_mf = zipfile.ZipInfo("META-INF/MANIFEST.MF", date_time=(2026, 12, 27, 20, 0, 0))
        zi_mf.compress_type = zipfile.ZIP_DEFLATED
        zf.writestr(zi_mf, manifest_bytes)

        for cname, cbytes in sorted(compiled_classes.items()):
            zi = zipfile.ZipInfo(cname, date_time=(2026, 12, 27, 20, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zf.writestr(zi, cbytes)

        for rf in sorted(RES_DIR.rglob("*")):
            if rf.is_file():
                rel_r = rf.relative_to(RES_DIR).as_posix()
                if rel_r.startswith("maps/m"):
                    continue  # Bản gốc để đối chiếu, game dùng các vùng ở land/.
                if not include_pcm and rel_r.startswith("pcm/"):
                    continue  # Nokia E72 dùng /snd/bgm*.mp3; chỉ đóng /pcm/ khi truyền --with-pcm.
                if rf.parent.name == "land" and rf.stem[0] in "za" and rf.stem[1:].isdigit():
                    # Chia bản đồ theo đúng kích thước ô dùng trong DataStore.drawTerrain.
                    with Image.open(rf) as world:
                        for y in range(0, world.height, 135):
                            for x in range(0, world.width, 164):
                                tile = world.crop((x, y, min(world.width,x+164), min(world.height,y+135)))
                                buf = io.BytesIO()
                                tile.save(buf, format="PNG")
                                name = f"tiles/{rf.stem}-{y//135*6 + x//164}.png"
                                info = zipfile.ZipInfo(name, date_time=(2026, 12, 27, 20, 0, 0))
                                info.compress_type = zipfile.ZIP_DEFLATED
                                zf.writestr(info, buf.getvalue())
                    continue
                zi = zipfile.ZipInfo(rel_r, date_time=(2026, 12, 27, 20, 0, 0))
                # File PNG đã nén tối ưu, DEFLATE level 9 nén cực gọn data.bin & font.dat & .mid
                zi.compress_type = zipfile.ZIP_DEFLATED
                zf.writestr(zi, rf.read_bytes())

    # Kiểm tra CRC gói JAR và toàn vẹn 100% các bản JAR cũ được bảo vệ
    with zipfile.ZipFile(OUT_JAR, "r") as vz:
        assert vz.testzip() is None, "JAR bị lỗi CRC!"

    for p_path, exp_hash in protected_before.items():
        if p_path.exists():
            act_hash = sha256(p_path.read_bytes()).hexdigest()
            assert act_hash == exp_hash, f"CẢNH BÁO: File bảo vệ bị đổi {p_path}!"

    jar_bytes = OUT_JAR.stat().st_size
    jar_sha = sha256(OUT_JAR.read_bytes()).hexdigest()
    print(f"BUILD_GUARDIAN_WAR_OK: size={jar_bytes} ({round(jar_bytes/1024, 1)} KB) classes={len(compiled_classes)} sha256={jar_sha}")


if __name__ == "__main__":
    build_jar(include_pcm="--with-pcm" in sys.argv)
