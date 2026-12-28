# Guardian War S60 — Nokia E72 (J2ME 320×240)

Bản chuyển thể offline của **Guardian War: RPG Pixel Hero** sang Java ME (`CLDC-1.1 / MIDP-2.0`) cho Nokia E72 / Symbian S60v3, màn hình ngang 320×240.

## Cài đặt

Chép `dist/GUARDIAN-WAR-E72.jar` vào máy rồi mở để cài (hoặc chạy `tools-guardian-war/push_gw_e72.ps1` khi E72 cắm USB chế độ PC Suite / MTP).

## Phím (bàn phím QWERTY E72 — phím số in chung trên phím chữ)

| Phím | Chức năng |
|---|---|
| Phím điều hướng / `2 4 6 8` | Di chuyển • `1 3 9` đi chéo |
| `OK` / `5` | Tương tác / xác nhận |
| Phím chọn trái | Chiêu mộ (trong Chiêu mộ: `1` hệ số, `2` Auto Roll) |
| Phím chọn phải | Menu 12 tính năng / Trở về |
| `7` | Bật / đổi Auto Farm (Quái & Gỗ → Leo vùng → Cày phó bản → Tắt) |
| `0` | Bản đồ thế giới • `#` Cửa hàng • `*` MOD |
| Trong Menu | `1` Cường hóa / nâng nhanh • `3` Đội mạnh nhất • `7` Mặc tối ưu • `9` Cài đặt |

## Build

Yêu cầu: JDK 8+ (`javac`), Python 3 + Pillow.

```powershell
python -B tools-guardian-war/world_art.py     # (tuỳ chọn) dựng lại bản đồ 20 vùng + lớp tiền cảnh mái/cổng (res/land/)
python -B tools-guardian-war/skill_art.py     # (tuỳ chọn) dựng lại 56×2 dải hiệu ứng chiêu thức (res/land/s*.png)
python -B tools-guardian-war/guardians_art.py # (tuỳ chọn) dựng lại 4 trùm sa mạc + Bạch tuộc bóng đêm (res/b/16..20.png)
python -B tools-guardian-war/bgm_fallback.py  # (tuỳ chọn) cắt nhạc nền WAV dự phòng cho giả lập (res/pcm/)
python -B tools-guardian-war/vfx_gen.py       # (tuỳ chọn) vẽ lại các dải hiệu ứng dùng chung (res/vfx/)
python -B tools-guardian-war/build_gw_e72.py  # -> dist/GUARDIAN-WAR-E72.jar (bản gọn ~4.8 MB cho E72 thật; thêm --with-pcm nếu cần WAV BGM trên giả lập)
```

Build biên dịch `src/gw/*.java` rồi hạ bytecode xuống CLDC-1.1 (`major 47` + StackMap), chia ô bản đồ (`tiles/`), kiểm tra chỉ dùng API J2ME và mọi chuỗi tiếng Việt đều có trong `/font.dat`.

## Test A–Z & kiểm thử E72i

```powershell
powershell -ExecutionPolicy Bypass -File tools-guardian-war/test/run_test.ps1            # chạy kịch bản A-Z, có cửa sổ x2
powershell -ExecutionPolicy Bypass -File tools-guardian-war/test/run_test.ps1 -Play      # xong giữ cửa sổ để chơi tay
powershell -ExecutionPolicy Bypass -File tools-guardian-war/test/run_test.ps1 -Script skills  # kiểm tra hiệu ứng chiêu
powershell -ExecutionPolicy Bypass -File tools-guardian-war/test/run_e72_checks.ps1 -MemoryMB 24  # 2.418 kiểm tra E72i 24 MB (mây, quái, lưu, quay tướng, 56×2 chiêu)
powershell -ExecutionPolicy Bypass -File tools-guardian-war/test/run_e72_checks.ps1 -MemoryMB 32  # chạy trên cấu hình 32 MB
```

`run_test.ps1` chạy game trên MicroEmulator 2.0.4 (tự tải về), bấm phím theo `test/*_script.txt`, chụp ảnh và kiểm tra trạng thái; báo cáo ở `docs/test-<tên>/index.html`.
`run_e72_checks.ps1` chạy `E72Checks` trong thư mục lưu thử cô lập trên `E72i_Emulator` (24 MB hoặc 32 MB) để xác minh sương mù 19 vùng, hồi sinh sạch trạng thái, gom đồ trước khi lưu, vòng quay & Auto Roll 2.000 lượt, chia mục tiêu đội hình và đủ 56×2 hiệu ứng chiêu.

## Cấu trúc

```
dist/GUARDIAN-WAR-E72.jar        bản cài cuối cùng
tools-guardian-war/
  src/gw/                        mã nguồn game (GWCanvas, UIRenderer, DataStore, PixFont, MIDlet)
  res/                           tài nguyên đóng vào JAR (sprite, land/, pcm/, b/16..19, âm thanh, font, data.bin)
  world_art.py                   dựng bản đồ riêng cho làng + 19 vùng (res/land/)
  skill_art.py                   dựng 56×2 dải hiệu ứng chiêu riêng từng tướng (res/land/s0..55.png)
  guardians_art.py               dựng 4 trùm sa mạc + huy hiệu (res/b/16..19.png)
  bgm_fallback.py                cắt nhạc nền dự phòng theo đoạn WAV 4 giây (res/pcm/)
  vfx_gen.py, vfx_orig/          trình vẽ lại hiệu ứng dùng chung + bản gốc để tái tạo
  fix_sprites.py, h_orig/        trình sửa 8 bộ sprite tướng lỗi khung + bản gốc
  sfx_fix.py, snd_orig/          chuẩn hóa WAV + 6 âm chiêu thức mới (s16..s21) + bản gốc
  build_gw_e72.py, cldc11_compiler.py, lib/   build + hạ bytecode CLDC-1.1 + header API J2ME
  push_gw_e72.ps1                chép JAR lên E72 và đối chiếu SHA-256
  test/                          run_test.ps1 (A-Z trực quan) + run_e72_checks.ps1 / E72Checks.java (kiểm thử E72i 24/32 MB)
```
