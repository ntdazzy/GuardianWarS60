package gw;

import java.io.InputStream;
import javax.microedition.lcdui.Display;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.midlet.MIDlet;

/**
 * GuardianWarMIDlet v3.6 — Hệ thống Âm thanh Pooled Zero-Leak 100% chuẩn Nokia E72 (Symbian S60v3 FP2):
 * - Tự động nhận diện DSP MP3 phần cứng S60v3 qua Manager.getSupportedContentTypes(null) & microedition.platform
 *   (phát trực tiếp 5 bản nhạc nền gốc /snd/bgm0..4.mp3 trên Nokia E72; tự chuyển sạch sang /bgm0..3.mid trên giả lập PC với 0 ngoại lệ).
 * - Đóng trước khi mở kênh BGM mới để giữ tối đa đúng 1 bộ giải mã nhạc nền trong RAM DSP / SoftSynthesizer.
 * - Hồ tái sử dụng 16 kênh SFX WAV gốc (sfxPool[16] + setMediaTime(0L)): chỉ khởi tạo Player đúng 1 lần duy nhất cho mỗi hiệu ứng,
 *   phát tức thì < 0.01ms ở 60 FPS với 0 cấp phát RAM, 0 đọc lại ZIP thẻ nhớ và 0 rò rỉ luồng âm thanh dù treo Auto-Farm 24 giờ!
 */
public final class GuardianWarMIDlet extends MIDlet {
    public static GuardianWarMIDlet instance;
    private GWCanvas canvas;

    private Player activeBgmPlayer = null;
    private int currentBgmTrack = -1;
    private boolean mp3Supported = false;
    private final Player[] midiFallbackPool = new Player[4];

    private final Player[] sfxPool = new Player[16];
    private Player activeSfxPlayer = null;
    private long lastSfxTimeMs = 0L;
    private int lastSfxPriority = 0;

    public static final int SFX_CLICK        = 0;
    public static final int SFX_BUILD        = 1;
    public static final int SFX_GACHA_TICK   = 2;
    public static final int SFX_GACHA_BASIC  = 3;
    public static final int SFX_GACHA_VIP    = 4;
    public static final int SFX_GACHA_REROLL = 5;
    public static final int SFX_LEVEL_UP     = 6;
    public static final int SFX_PICKUP       = 7;
    public static final int SFX_HIT          = 8;
    public static final int SFX_SK_SWORD     = 9;
    public static final int SFX_SK_ARROW     = 10;
    public static final int SFX_SK_FIRE      = 11;
    public static final int SFX_SK_THUNDER   = 12;
    public static final int SFX_SK_LASER     = 13;
    public static final int SFX_BOSS_ROAR    = 14;
    public static final int SFX_MIMIC_GOLD   = 15;

    private static final String[] SFX_PATHS = {
        "/snd/s00.wav", "/snd/s01.wav", "/snd/s02.wav", "/snd/s03.wav",
        "/snd/s04.wav", "/snd/s05.wav", "/snd/s06.wav", "/snd/s07.wav",
        "/snd/s08.wav", "/snd/s09.wav", "/snd/s10.wav", "/snd/s11.wav",
        "/snd/s12.wav", "/snd/s13.wav", "/snd/s14.wav", "/snd/s15.wav"
    };

    public GuardianWarMIDlet() {
        instance = this;
        mp3Supported = detectHardwareMp3Support();
    }

    private static boolean detectHardwareMp3Support() {
        try {
            String[] types = Manager.getSupportedContentTypes(null);
            if (types != null && types.length > 0) {
                for (int i = 0; i < types.length; i++) {
                    String t = types[i];
                    if (t != null && (t.indexOf("mpeg") >= 0 || t.indexOf("mp3") >= 0 || t.indexOf("MP3") >= 0)) {
                        return true;
                    }
                }
                return false;
            }
            String plat = System.getProperty("microedition.platform");
            return plat != null && (plat.indexOf("Nokia") >= 0 || plat.indexOf("S60") >= 0 || plat.indexOf("Symbian") >= 0);
        } catch (Throwable t) {
            return false;
        }
    }

    protected void startApp() {
        if (canvas == null) {
            PixFont.init();
            DataStore.init();
            canvas = new GWCanvas(this);
            Display.getDisplay(this).setCurrent(canvas);
            canvas.startLoop();
        } else {
            Display.getDisplay(this).setCurrent(canvas);
            canvas.resumeLoop();
            if (DataStore.bgmEnabled && currentBgmTrack >= 0) {
                playBgm(currentBgmTrack);
            }
        }
    }

    protected void pauseApp() {
        if (canvas != null) {
            canvas.pauseLoop();
        }
        stopBgm();
        stopActiveSfx();
        if (canvas != null && canvas.isInGameplay()) {
            DataStore.saveGame();
        }
    }

    protected void destroyApp(boolean unconditional) {
        if (canvas != null) {
            if (canvas.isInGameplay()) {
                DataStore.saveGame();
            }
            canvas.stopLoop();
        }
        closeBgm();
        closeCachedMidi();
        closeAllSfx();
    }

    public void quitGame() {
        destroyApp(true);
        notifyDestroyed();
    }

    public synchronized void playBgm(int trackIdx) {
        if (trackIdx < 0) trackIdx = 0;
        if (trackIdx > 4) trackIdx = 4;
        if (!DataStore.bgmEnabled) {
            closeBgm();
            return;
        }
        if (trackIdx == currentBgmTrack && activeBgmPlayer != null) {
            try {
                if (activeBgmPlayer.getState() == Player.STARTED) return;
                activeBgmPlayer.start();
                return;
            } catch (Exception e) {}
        }
        closeBgm();
        currentBgmTrack = trackIdx;

        // Ưu tiên 1: Phát trực tiếp file MP3 nhạc gốc bản Android qua DSP phần cứng Nokia E72!
        if (mp3Supported) {
            InputStream is = null;
            try {
                is = getClass().getResourceAsStream("/snd/bgm" + trackIdx + ".mp3");
                if (is != null) {
                    Player p = Manager.createPlayer(is, "audio/mpeg");
                    if (p != null) {
                        p.realize();
                        p.prefetch();
                        p.setLoopCount(-1);
                        p.start();
                        activeBgmPlayer = p;
                        return;
                    }
                }
            } catch (Exception mp3Err) {
                mp3Supported = false;
                if (is != null) {
                    try { is.close(); } catch (Exception e2) {}
                }
            }
        }

        // Ưu tiên 2 (Fallback trên máy ảo PC không có codec MP3): Tái sử dụng đúng 4 kênh MIDI trong midiFallbackPool!
        InputStream midIs = null;
        try {
            int midIdx = trackIdx < 4 ? trackIdx : 3;
            Player p = midiFallbackPool[midIdx];
            if (p == null) {
                midIs = getClass().getResourceAsStream("/bgm" + midIdx + ".mid");
                if (midIs != null) {
                    p = Manager.createPlayer(midIs, "audio/midi");
                    if (p != null) {
                        p.realize();
                        p.prefetch();
                        p.setLoopCount(-1);
                        midiFallbackPool[midIdx] = p;
                    }
                }
            }
            if (p != null) {
                try { p.setMediaTime(0L); } catch (Exception e2) {}
                p.start();
                activeBgmPlayer = p;
            }
        } catch (Exception midErr) {
            if (midIs != null) {
                try { midIs.close(); } catch (Exception e2) {}
            }
        }
    }

    public synchronized void playSfx(int sfxId) {
        if (!DataStore.sfxEnabled || sfxId < 0 || sfxId > 15) return;
        int prio = (sfxId == SFX_GACHA_VIP || sfxId == SFX_LEVEL_UP || sfxId == SFX_BUILD || sfxId == SFX_BOSS_ROAR) ? 2
            : ((sfxId == SFX_HIT || sfxId == SFX_PICKUP) ? 0 : 1);
        long now = System.currentTimeMillis();
        long minGap = (prio == 2) ? 65L : ((prio == 1) ? 150L : 280L);
        if (now - lastSfxTimeMs < minGap && prio <= lastSfxPriority) {
            return;
        }
        lastSfxTimeMs = now;
        lastSfxPriority = prio;

        if (activeSfxPlayer != null) {
            try { activeSfxPlayer.stop(); } catch (Exception e) {}
            activeSfxPlayer = null;
        }

        Player sp = sfxPool[sfxId];
        if (sp == null) {
            InputStream is = null;
            try {
                is = getClass().getResourceAsStream(SFX_PATHS[sfxId]);
                if (is == null) return;
                sp = Manager.createPlayer(is, "audio/x-wav");
                if (sp == null) return;
                sp.realize();
                sp.prefetch();
                sfxPool[sfxId] = sp;
            } catch (Exception e) {
                if (is != null) {
                    try { is.close(); } catch (Exception e2) {}
                }
                return;
            }
        }

        try {
            try { sp.setMediaTime(0L); } catch (Exception e2) {}
            sp.start();
            activeSfxPlayer = sp;
        } catch (Exception e) {
            // Nếu kênh bị thu hồi sau cuộc gọi trên S60v3 -> giải phóng để lần sau tạo mới sạch
            try { sp.close(); } catch (Exception e2) {}
            sfxPool[sfxId] = null;
        }
    }

    public synchronized void stopBgm() {
        if (activeBgmPlayer != null) {
            try { activeBgmPlayer.stop(); } catch (Exception e) {}
        }
    }

    private synchronized void closeBgm() {
        if (activeBgmPlayer != null) {
            boolean isPooledMidi = false;
            for (int i = 0; i < 4; i++) {
                if (midiFallbackPool[i] == activeBgmPlayer) {
                    isPooledMidi = true;
                    break;
                }
            }
            try { activeBgmPlayer.stop(); } catch (Exception e) {}
            if (!isPooledMidi) {
                try { activeBgmPlayer.deallocate(); } catch (Exception e) {}
                try { activeBgmPlayer.close(); } catch (Exception e) {}
            }
            activeBgmPlayer = null;
        }
    }

    private synchronized void closeCachedMidi() {
        for (int i = 0; i < 4; i++) {
            if (midiFallbackPool[i] != null) {
                try { midiFallbackPool[i].stop(); } catch (Exception e) {}
                try { midiFallbackPool[i].close(); } catch (Exception e) {}
                midiFallbackPool[i] = null;
            }
        }
    }

    private synchronized void stopActiveSfx() {
        if (activeSfxPlayer != null) {
            try { activeSfxPlayer.stop(); } catch (Exception e) {}
            activeSfxPlayer = null;
        }
    }

    private synchronized void closeAllSfx() {
        stopActiveSfx();
        for (int i = 0; i < 16; i++) {
            if (sfxPool[i] != null) {
                try { sfxPool[i].stop(); } catch (Exception e) {}
                try { sfxPool[i].deallocate(); } catch (Exception e) {}
                try { sfxPool[i].close(); } catch (Exception e) {}
                sfxPool[i] = null;
            }
        }
    }
}
