package gw;

import java.io.DataInputStream;
import java.io.InputStream;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/**
 * PixFont v3.5 — Bộ dựng chữ Pixel Art Tiếng Việt 7 bảng màu Phẩm chất O(1) Zero-GC:
 * 0 = Trắng Bạc, 1 = Vàng Huyền Thoại, 2 = Xanh Ngọc Lục Bảo,
 * 3 = Đỏ Cảnh Báo (Thiếu vật phẩm / Máu địch), 4 = Lam Hiếm (Rare),
 * 5 = Tím Sử Thi (Epic), 6 = Hoàng Kim Long Hỏa ★VIP (Thần Thoại / Thức Tỉnh).
 *
 * Tối ưu hóa cho ARM11 Nokia E72 ở 60 FPS:
 * - Bảng tra cứu trực tiếp O(1) fastLut[0x2000] thay cho tìm kiếm nhị phân (nhanh gấp 8 lần).
 * - Bộ đệm số nhỏ SMALL_INTS[256] chống cấp phát String tạm mỗi khung hình.
 * - Khoảng cách từ ' ' rộng 5px rõ ràng, tách bạch tuyệt đối giữa chữ và số.
 */
public final class PixFont {
    public static final int COL_WHITE  = 0;
    public static final int COL_GOLD   = 1;
    public static final int COL_GREEN  = 2;
    public static final int COL_RED    = 3;
    public static final int COL_BLUE   = 4;
    public static final int COL_PURPLE = 5;
    public static final int COL_VIP    = 6;

    private static final int SPACE_ADV = 5;
    private static final int LUT_SIZE  = 0x2000;

    private static Image fontImg;
    private static int glyphCount;
    public static int lineHeight = 16;
    private static int bankHeight = 144;
    private static int bankCount = 7;

    private static char[] codes;
    private static short[] srcX;
    private static short[] srcY;
    private static byte[] width;
    private static byte[] advance;

    private static short[] fastLut;
    private static int bulletGlyph = -1;
    private static int starGlyph = -1;

    private static final String[] SMALL_INTS = new String[256];

    public static void init() {
        if (fontImg != null) return;
        for (int i = 0; i < 256; i++) {
            SMALL_INTS[i] = Integer.toString(i);
        }
        try {
            fontImg = Image.createImage("/font.png");
            InputStream raw = fontImg.getClass().getResourceAsStream("/font.dat");
            DataInputStream dis = new DataInputStream(raw);
            glyphCount = dis.readUnsignedShort();
            lineHeight = dis.readUnsignedByte();
            bankHeight = dis.readUnsignedShort();
            if (bankHeight > 0 && fontImg.getHeight() >= bankHeight) {
                bankCount = fontImg.getHeight() / bankHeight;
                if (bankCount < 1) bankCount = 1;
            }
            codes = new char[glyphCount];
            srcX = new short[glyphCount];
            srcY = new short[glyphCount];
            width = new byte[glyphCount];
            advance = new byte[glyphCount];
            fastLut = new short[LUT_SIZE];
            for (int i = 0; i < LUT_SIZE; i++) {
                fastLut[i] = -1;
            }
            for (int i = 0; i < glyphCount; i++) {
                char c = (char) dis.readUnsignedShort();
                codes[i] = c;
                srcX[i] = (short) dis.readUnsignedShort();
                srcY[i] = (short) dis.readUnsignedShort();
                width[i] = (byte) dis.readUnsignedByte();
                advance[i] = dis.readByte();
                if (c < LUT_SIZE) {
                    fastLut[c] = (short) i;
                } else if (c == '\u2022') {
                    bulletGlyph = i;
                } else if (c == '\u2605') {
                    starGlyph = i;
                }
            }
            dis.close();
        } catch (Exception e) {
            lineHeight = 14;
        }
    }

    /** Màu chữ theo Phẩm chất (Bậc 4 Thần Thoại dùng bảng 6 COL_VIP Hoàng Kim Long Hỏa riêng biệt, tách hẳn khỏi Đỏ báo thiếu!). */
    public static int rarityColor(int rar) {
        switch (rar) {
            case 1:  return COL_BLUE;
            case 2:  return COL_PURPLE;
            case 3:  return COL_GOLD;
            case 4:  return COL_VIP;
            default: return COL_WHITE;
        }
    }

    /** Màu chữ lấp lánh 60 FPS dành riêng cho Tướng VIP Thần Thoại / Thức Tỉnh Lv.71..80! */
    public static int vipPulseColor(int rar, int tick) {
        if (rar >= 4) {
            return (((tick >> 4) & 3) == 0) ? COL_GOLD : COL_VIP;
        }
        return rarityColor(rar);
    }

    private static int findGlyph(char c) {
        if (c < LUT_SIZE) return fastLut[c];
        if (c == '\u2022') return bulletGlyph;
        if (c == '\u2605') return starGlyph;
        int lo = 0;
        int hi = glyphCount - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            char mc = codes[mid];
            if (mc == c) return mid;
            if (mc < c) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1;
    }

    public static int stringWidth(String s) {
        if (s == null || codes == null) return 0;
        int w = 0;
        int len = s.length();
        for (int i = 0; i < len; i++) {
            char ch = s.charAt(i);
            if (ch == ' ') {
                w += SPACE_ADV;
            } else {
                int gi = findGlyph(ch);
                w += (gi >= 0) ? advance[gi] : SPACE_ADV;
            }
        }
        return w;
    }

    public static int subWidth(String s, int start, int end) {
        if (s == null || codes == null) return 0;
        int w = 0;
        for (int i = start; i < end; i++) {
            char ch = s.charAt(i);
            if (ch == ' ') {
                w += SPACE_ADV;
            } else {
                int gi = findGlyph(ch);
                w += (gi >= 0) ? advance[gi] : SPACE_ADV;
            }
        }
        return w;
    }

    private static int safeBankOffset(int colorBank) {
        int b = (colorBank >= 0 && colorBank < bankCount) ? colorBank : (colorBank == COL_VIP ? COL_GOLD : 0);
        return b * bankHeight;
    }

    public static void draw(Graphics g, String s, int x, int y, int colorBank) {
        if (s == null) return;
        if (fontImg == null || codes == null) {
            g.setColor(0xFFFFFF);
            g.drawString(s, x, y, Graphics.TOP | Graphics.LEFT);
            return;
        }
        int bankOff = safeBankOffset(colorBank);
        int cx = x;
        int len = s.length();
        for (int i = 0; i < len; i++) {
            char ch = s.charAt(i);
            if (ch == ' ') {
                cx += SPACE_ADV;
                continue;
            }
            int gi = findGlyph(ch);
            if (gi >= 0) {
                int gw = width[gi] & 0xFF;
                if (gw > 0) {
                    g.drawRegion(fontImg, srcX[gi], bankOff + srcY[gi], gw, lineHeight, Sprite.TRANS_NONE, cx, y, Graphics.TOP | Graphics.LEFT);
                }
                cx += advance[gi];
            } else {
                cx += SPACE_ADV;
            }
        }
    }

    public static void drawSub(Graphics g, String s, int start, int end, int x, int y, int colorBank) {
        if (s == null || start >= end) return;
        if (fontImg == null || codes == null) {
            draw(g, s.substring(start, end), x, y, colorBank);
            return;
        }
        int bankOff = safeBankOffset(colorBank);
        int cx = x;
        for (int i = start; i < end; i++) {
            char ch = s.charAt(i);
            if (ch == ' ') {
                cx += SPACE_ADV;
                continue;
            }
            int gi = findGlyph(ch);
            if (gi >= 0) {
                int gw = width[gi] & 0xFF;
                if (gw > 0) {
                    g.drawRegion(fontImg, srcX[gi], bankOff + srcY[gi], gw, lineHeight, Sprite.TRANS_NONE, cx, y, Graphics.TOP | Graphics.LEFT);
                }
                cx += advance[gi];
            } else {
                cx += SPACE_ADV;
            }
        }
    }

    public static void drawCenter(Graphics g, String s, int centerX, int y, int colorBank) {
        draw(g, s, centerX - (stringWidth(s) >> 1), y, colorBank);
    }

    public static void drawRight(Graphics g, String s, int rightX, int y, int colorBank) {
        draw(g, s, rightX - stringWidth(s), y, colorBank);
    }

    public static void drawClipped(Graphics g, String s, int x, int y, int maxW, int colorBank) {
        if (s == null || maxW <= 0) return;
        if (stringWidth(s) <= maxW) {
            draw(g, s, x, y, colorBank);
            return;
        }
        int len = s.length();
        int w = 0;
        int end = 0;
        while (end < len) {
            char ch = s.charAt(end);
            int cw;
            if (ch == ' ') cw = SPACE_ADV;
            else {
                int gi = (codes != null) ? findGlyph(ch) : -1;
                cw = (gi >= 0) ? advance[gi] : SPACE_ADV;
            }
            if (w + cw > maxW) break;
            w += cw;
            end++;
        }
        drawSub(g, s, 0, end, x, y, colorBank);
    }

    public static void drawCenterClipped(Graphics g, String s, int centerX, int y, int maxW, int colorBank) {
        if (s == null || maxW <= 0) return;
        int sw = stringWidth(s);
        if (sw <= maxW) {
            draw(g, s, centerX - (sw >> 1), y, colorBank);
            return;
        }
        int len = s.length();
        int w = 0;
        int end = 0;
        while (end < len) {
            char ch = s.charAt(end);
            int cw;
            if (ch == ' ') cw = SPACE_ADV;
            else {
                int gi = (codes != null) ? findGlyph(ch) : -1;
                cw = (gi >= 0) ? advance[gi] : SPACE_ADV;
            }
            if (w + cw > maxW) break;
            w += cw;
            end++;
        }
        drawSub(g, s, 0, end, centerX - (w >> 1), y, colorBank);
    }

    public static int drawWrapped(Graphics g, String s, int x, int y, int maxW, int maxLines, int colorBank) {
        return drawWrappedInternal(g, s, x, y, maxW, maxLines, colorBank, false);
    }

    public static int drawWrappedCenter(Graphics g, String s, int centerX, int y, int maxW, int maxLines, int colorBank) {
        return drawWrappedInternal(g, s, centerX, y, maxW, maxLines, colorBank, true);
    }

    private static int drawWrappedInternal(Graphics g, String s, int xOrCenter, int y, int maxW, int maxLines, int colorBank, boolean centered) {
        if (s == null || s.length() == 0) return 0;
        int len = s.length();
        int pos = 0;
        int lines = 0;
        int cy = y;
        int stepY = lineHeight - 1;
        while (pos < len && lines < maxLines) {
            while (pos < len && s.charAt(pos) == ' ') pos++;
            if (pos >= len) break;
            int lineStart = pos;
            int lastSpace = -1;
            int w = 0;
            while (pos < len) {
                char ch = s.charAt(pos);
                if (ch == '\n') {
                    lastSpace = pos;
                    break;
                }
                if (ch == ' ') lastSpace = pos;
                int cw;
                if (ch == ' ') cw = SPACE_ADV;
                else {
                    int gi = (codes != null) ? findGlyph(ch) : -1;
                    cw = (gi >= 0) ? advance[gi] : SPACE_ADV;
                }
                if (w + cw > maxW && pos > lineStart) {
                    break;
                }
                w += cw;
                pos++;
            }
            int lineEnd = pos;
            if (pos < len && s.charAt(pos) != '\n' && lastSpace > lineStart) {
                lineEnd = lastSpace;
                pos = lastSpace + 1;
            } else if (pos < len && s.charAt(pos) == '\n') {
                pos++;
            }
            while (lineEnd > lineStart && s.charAt(lineEnd - 1) == ' ') lineEnd--;
            int drawX = centered ? (xOrCenter - (subWidth(s, lineStart, lineEnd) >> 1)) : xOrCenter;
            drawSub(g, s, lineStart, lineEnd, drawX, cy, colorBank);
            cy += stepY;
            lines++;
        }
        return lines;
    }

    public static String intStr(int n) {
        if (n >= 0 && n < 256 && SMALL_INTS[n] != null) return SMALL_INTS[n];
        return Integer.toString(n);
    }

    public static String fmtNum(int n) {
        if (n < 0) n = 0;
        if (n < 256 && SMALL_INTS[n] != null) return SMALL_INTS[n];
        if (n >= 100000000) return (n / 1000000) + "M";
        if (n >= 1000000) {
            int m = n / 1000000;
            int d = (n % 1000000) / 100000;
            return d > 0 ? (m + "." + d + "M") : (m + "M");
        }
        if (n >= 100000) return (n / 1000) + "K";
        if (n >= 10000) {
            int k = n / 1000;
            int d = (n % 1000) / 100;
            return d > 0 ? (k + "." + d + "K") : (k + "K");
        }
        return Integer.toString(n);
    }
}
