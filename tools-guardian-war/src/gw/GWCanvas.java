package gw;

import java.util.Random;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.lcdui.game.Sprite;

/**
 * GWCanvas v3.0 — Engine Hành động 60 FPS mượt tuyệt đối chuẩn Guardian War Ultimate Edition:
 * - Tốc độ khung hình 60 FPS (16ms/tick), nội suy Camera mượt + Rung chấn màn hình (Screen Shake) + Bóng đổ chân thực.
 * - Kết xuất 10 Bản đồ địa hình Pre-Painted 16-bit (/maps/m0..m9.png) bằng 1 lệnh blit duy nhất siêu nhanh trên Nokia E72.
 * - Cả 56 Anh hùng thi triển đồng thời KỸ NĂNG 1 + KỸ NĂNG 2 thật kèm 12 dải Hiệu ứng đa frame 52x52 (/vfx/fx00..11.png) & Tiếng SFX WAV gốc.
 * - Làng Caerleon sống động với 6 NPC hoạt ảnh (/npcs.png) & Lộ trình Xây dựng Công trình bằng Gỗ tại chỗ (WorldBuildingConfig).
 * - Quái, Rương & Đại Boss rơi trực tiếp Rương Trang Bị 5 Phẩm chất + Dòng phụ vào Hành trang 24 ô.
 */
public final class GWCanvas extends GameCanvas implements Runnable {
    public static final int SCREEN_W = 320;
    public static final int SCREEN_H = 240;

    private static final int STATE_TITLE = 0;
    private static final int STATE_PLAY  = 1;

    public static final int MODE_WORLD       = 0;
    public static final int MODE_DUNGEON     = 1;
    public static final int MODE_TOWER       = 2;
    public static final int MODE_WORLDBOSS   = 3;
    public static final int MODE_PVP         = 4;
    public static final int MODE_TUTORIAL    = 5;
    public static final int MODE_RAID        = 6;
    public static final int MODE_GOLDEN      = 7;
    public static final int MODE_PET_DUNGEON = 8;
    public static final int MODE_COL_DUNGEON = 9;
    public static final int MODE_DEFENSE     = 10;

    public static final int QTYPE_KILL    = 0;
    public static final int QTYPE_RESCUE  = 1;
    public static final int QTYPE_CHOP    = 2;
    public static final int QTYPE_FOG     = 3;
    public static final int QTYPE_BOSS    = 4;
    public static final int QTYPE_GACHA   = 5;
    public static final int QTYPE_UPGRADE = 6;
    public static final int QTYPE_BUILD   = 7;

    public static String lastQuestBannerText = "";

    private static final int BIT_UP    = 1;
    private static final int BIT_DOWN  = 2;
    private static final int BIT_LEFT  = 4;
    private static final int BIT_RIGHT = 8;

    private final GuardianWarMIDlet midlet;
    public final Random rng = new Random(System.currentTimeMillis());

    private final Object stateLock = new Object();
    private volatile boolean running = false;
    private volatile boolean paused = false;
    private Thread loopThread;

    private int appState = STATE_TITLE;
    private int titleCursor = 0;
    public int menuState = UIRenderer.MENU_NONE;
    public int playMode = MODE_WORLD;
    private int activeDungeonIdx = 0;
    private int dungeonWave = 1;
    private int raidTimerTicks = 0;
    private long raidTotalDmg = 0L;
    private int defenseTreeHp = 0;
    private int defenseTreeMaxHp = 0;
    private long pvpMatchDmg = 0L;
    public final long[] pvpHeroDmg = new long[6];
    public final long[] pvpHeroHeal = new long[6];
    public final int[] pvpHeroIdSnap = { -1, -1, -1, -1, -1, -1 };
    public boolean pvpLastWon = true;
    public int pvpLastMedals = 15;
    public int pvpLastPts = 35;
    private final Random pvpRng = new Random();

    private static final int[] WORLD_TREE_XS = { 195, 285, 385, 465, 225, 335, 455, 645, 755, 855, 675, 825 };
    private static final int[] WORLD_TREE_YS = { 105, 88,  112, 152, 435, 458, 425, 92,  86,  125, 445, 432 };
    private static final int[] WORLD_MINE_XS = { 255, 435, 665, 845 };
    private static final int[] WORLD_MINE_YS = { 165, 365, 375, 185 };

    // Trạng thái Buff Đột kích hầm ngục
    private int raidAtkBonusPct = 0;
    private int raidCritBonus = 0;
    private int raidCdrPct = 0;
    private int raidDefPct = 0;

    // Màn mở đầu MapTutorial & Hộp thoại Chân dung kiểu Gundam
    private int tutKeys = 0;
    private int tutRescued = 0;
    private boolean tutClimaxTriggered = false;
    private boolean dlgActive = false;
    private int dlgCount = 0;
    private int dlgIdx = 0;
    private boolean dlgEndTutorial = false;
    private final boolean[] dlgIsBoss = new boolean[6];
    private final int[] dlgPortrait = new int[6];
    private final String[] dlgSpeaker = new String[6];
    private final String[] dlgText = new String[6];

    public int tickCount = 0;
    private int heldDirs = 0;
    private int mineAccumTick = 0;

    private int worldW = 720;
    private int worldH = 520;
    private int camX = 0;
    private int camY = 0;
    private int camShakeTicks = 0;
    private int activeMapId = 0;
    private int bridgeY, exitY, lairX, lairY;

    private static final int[] FORM_DX = { 0, -44, 44, -52, 52, 0 };
    private static final int[] FORM_DY = { -20, -26, -26, 20, 20, 32 };

    public int leaderX = 360;
    public int leaderY = 280;
    private boolean squadMoving = false;
    private boolean leaderFaceLeft = false;

    private final int[] sqHeroIdx = new int[6];
    private final int[] sqX = new int[6];
    private final int[] sqY = new int[6];
    private final int[] sqHp = new int[6];
    private final int[] sqMaxHp = new int[6];
    private final int[] aimTarget = new int[6], aimPoint = new int[6];
    private final int[] target = new int[6];
    private final int[] castPause = new int[6];
    private final int[] haste = new int[6];
    private int teamHasteTicks, ghostTicks;
    private int bossTextDamage, bossTextTicks;
    private boolean bossTextCrit;
    private static final int[] RING_X = {-100,-54,54,100,54,-54};
    private static final int[] RING_Y = {0,-72,-72,0,72,72};
    private static final int[] ARC_X = { -40, 40, -22, 22, -22, 22 };
    private static final int[] ARC_Y = { 0, 0, -33, -33, 33, 33 };
    private final int[] sqAtkCd = new int[6];
    private final int[] sqSkill1Cd = new int[6];
    private final int[] sqSkill2Cd = new int[6];
    private final int[] sqAnimFrame = new int[6];
    private final int[] sqAtkAnimTick = new int[6];
    private final boolean[] sqFaceLeft = new boolean[6];
    private int petShootCd = 45;
    private int petSkillCd = 180;
    private int outOfCombatTicks = 0;
    private int campHealCd = 0;

    // Công trình Làng & Chiến trường (kèm slot xây dựng Roadmap 0..7!)
    private static final int MAX_BLDGS = 14;
    private int bldgCount = 0;
    private final boolean[] bldgIsTown = new boolean[MAX_BLDGS];
    private final int[] bldgSpr0 = new int[MAX_BLDGS];
    private final int[] bldgSpr1 = new int[MAX_BLDGS];
    private final int[] bldgX = new int[MAX_BLDGS];
    private final int[] bldgY = new int[MAX_BLDGS];
    private final int[] bldgAction = new int[MAX_BLDGS];
    private final int[] bldgRoadmapSlot = new int[MAX_BLDGS]; // -1 = xây sẵn, 4..7 = cần Gỗ xây dựng!
    private final String[] bldgLabel = new String[MAX_BLDGS];
    private final String[] bldgBuildLabel = new String[MAX_BLDGS];

    // 6 NPC Hoạt ảnh trong Làng Caerleon (/npcs.png)
    private static final int MAX_NPCS = 6;
    private int npcCount = 0;
    private final int[] npcRow = new int[MAX_NPCS];
    private final int[] npcX = new int[MAX_NPCS];
    private final int[] npcY = new int[MAX_NPCS];
    private final int[] npcLinkSlot = new int[MAX_NPCS];

    private static final int MAX_PROPS = 40;
    private int propCount = 0;
    private final int[] propKind = new int[MAX_PROPS];
    private final int[] propX = new int[MAX_PROPS];
    private final int[] propY = new int[MAX_PROPS];
    private final int[] propHp = new int[MAX_PROPS];
    private final int[] propMaxHp = new int[MAX_PROPS];
    private final int[] propRespawn = new int[MAX_PROPS];
    private final int[] propShake = new int[MAX_PROPS];
    private final int[] propExtra = new int[MAX_PROPS];
    private int chopAnimTick = 0;

    private static final int MAX_MOBS = 24;
    private final int[] assigned = new int[MAX_MOBS + 1];
    private final int[] mobLevel = new int[MAX_MOBS];
    private final boolean[] elite = new boolean[MAX_MOBS];
    private final boolean[] mobAlive = new boolean[MAX_MOBS];
    private final int[] mobType = new int[MAX_MOBS];
    private final boolean[] mobIsBotHero = new boolean[MAX_MOBS];
    private final int[] mobX = new int[MAX_MOBS];
    private final int[] mobY = new int[MAX_MOBS];
    private final int[] mobHomeX = new int[MAX_MOBS];
    private final int[] mobHomeY = new int[MAX_MOBS];
    private final int[] mobHp = new int[MAX_MOBS];
    private final int[] mobMaxHp = new int[MAX_MOBS];
    private final int[] mobAtk = new int[MAX_MOBS];
    private final int[] mobAtkCd = new int[MAX_MOBS];
    private final int[] mobAtkAnim = new int[MAX_MOBS];
    private final int[] mobMoving = new int[MAX_MOBS];
    private final int[] mobRespawn = new int[MAX_MOBS];
    private final int[] mobHitFlash = new int[MAX_MOBS];
    private final int[] mobSkillCd = new int[MAX_MOBS];
    private final boolean[] mobFaceLeft = new boolean[MAX_MOBS];

    public boolean bossAlive = false;
    private int bossIdx = 0;
    public String activeBossTitle = "";
    private int bossX = 0;
    private int bossY = 0;
    public int bossHp = 0;
    public int bossMaxHp = 1;
    private int bossAtk = 20;
    private int bossAtkCd = 65;
    private int bossAtkAnim = 0;
    private int bossMoving = 0;
    private int bossSkillCd = 180;
    private int bossRespawn = 0;
    private int bossHitFlash = 0;
    private boolean bossFaceLeft = true;

    private static final int MAX_AOE = 5;
    private final int[] aoeTimer = new int[MAX_AOE];
    private final int[] aoeMaxTimer = new int[MAX_AOE];
    private final int[] aoeX = new int[MAX_AOE];
    private final int[] aoeY = new int[MAX_AOE];
    private final int[] aoeRadius = new int[MAX_AOE];
    private final int[] aoeDmg = new int[MAX_AOE];

    private static final int MAX_PROJS = 30;
    private final boolean[] prjActive = new boolean[MAX_PROJS];
    private final boolean[] prjFromPlayer = new boolean[MAX_PROJS];
    private final int[] prjSpr = new int[MAX_PROJS];
    private final int[] prjX = new int[MAX_PROJS];
    private final int[] prjY = new int[MAX_PROJS];
    private final int[] prjVx = new int[MAX_PROJS];
    private final int[] prjVy = new int[MAX_PROJS];
    private final int[] prjDmg = new int[MAX_PROJS];
    private final int[] prjLife = new int[MAX_PROJS];
    private final boolean[] prjCrit = new boolean[MAX_PROJS];
    private final int[] prjFx = new int[MAX_PROJS];      // hiệu ứng trạng thái mang theo (chéo từ chiêu)
    private final int[] prjOwner = new int[MAX_PROJS];   // ô đội hình bắn ra (hút máu đúng người)

    // ---- 17 Hiệu ứng trạng thái (chuẩn hệ StatusEffect bản Android gốc, Zero-GC) ----
    private final int[] sqTauntT = new int[6];   // Khiêu khích: quái dồn đánh + giảm 30% sát thương
    private final int[] sqLifeT = new int[6];    // Hút máu 30%
    private final int[] sqRageT = new int[6];    // Cuồng nộ: +40% công, đánh nhanh
    private final int[] sqShield = new int[6];   // Khiên chắn hấp thụ sát thương trước máu
    private int teamDefT, teamAtkT, teamHotT, teamCleanseT, teamCritBuffT;
    private final int[] mobCurseT = new int[MAX_MOBS];  // Nguyền: nhận +30% sát thương
    private final int[] mobStunT = new int[MAX_MOBS];   // Choáng: đứng yên
    private final int[] mobFreezeT = new int[MAX_MOBS]; // Đóng băng/Chậm: giảm 50% tốc chạy & đánh
    private final int[] mobDotT = new int[MAX_MOBS];    // DoT (Thiêu đốt / Trúng độc / Chảy máu)
    private final int[] mobDotDmg = new int[MAX_MOBS];
    private final byte[] mobDotKind = new byte[MAX_MOBS]; // 1=Cháy, 2=Độc, 3=Chảy máu
    private int bossCurseT, bossStunT, bossStunCdT, bossFreezeT, bossDotT, bossDotDmg;
    private byte bossDotKind;
    private int pendingHitFx;                    // hiệu ứng áp lên mọi mục tiêu trúng trong chiêu đang tung
    private int rollSlot;                        // ô đội hình đang tính sát thương

    // Triệu hồi phân thân / Đệ cây / Slime trên chiến trường (Zero-GC, tối đa 4 thực thể đồng thời)
    private static final int MAX_SUMMONS = 8;
    private final int[] sumLife = new int[MAX_SUMMONS];
    private final int[] sumX = new int[MAX_SUMMONS];
    private final int[] sumY = new int[MAX_SUMMONS];
    private final int[] sumAtk = new int[MAX_SUMMONS];
    private final int[] sumCd = new int[MAX_SUMMONS];
    private final int[] sumHeroIdx = new int[MAX_SUMMONS];
    private final byte[] sumKind = new byte[MAX_SUMMONS]; // 0=Phân thân tướng, 1=Đệ cây, 2=Slime, 3=Linh hồn

    // 12 Dải Hiệu ứng Chiêu thức đa frame 52x52 (/vfx/fx00..11.png: 6 frame x 3 tick = 18 tick @ 60FPS!)
    private static final int MAX_VFX = 64;
    private final int[] vfxLife = new int[MAX_VFX];
    private final int[] vfxMaxLife = new int[MAX_VFX];
    private final int[] vfxStripId = new int[MAX_VFX];
    private final int[] vfxX = new int[MAX_VFX];
    private final int[] vfxY = new int[MAX_VFX];
    private final int[] vfxRingCol = new int[MAX_VFX];

    // Vật phẩm rơi trên mặt đất (icon 0..15 = Tài nguyên; icon 100..104 = Rương Trang Bị Phẩm Chất 0..4!)
    private static final int MAX_DROPS = 28;
    private final int[] drpLife = new int[MAX_DROPS];
    private final int[] drpIcon = new int[MAX_DROPS];
    private final int[] drpAmount = new int[MAX_DROPS];
    private final int[] drpX = new int[MAX_DROPS];
    private final int[] drpY = new int[MAX_DROPS];

    private static final int MAX_FLOATS = 24;
    private final int[] fltLife = new int[MAX_FLOATS];
    private final int[] fltX = new int[MAX_FLOATS];
    private final int[] fltY = new int[MAX_FLOATS];
    private final int[] fltCol = new int[MAX_FLOATS];
    private final String[] fltTxt = new String[MAX_FLOATS];

    // Hệ thống bản đồ nhiều lớp 2.5D: va chạm công trình AABB + lớp tiền cảnh mái nhà/cổng vòm/tán cây Y-sorted
    private static final int MAX_COLLIDERS = 20;
    private int colliderCount = 0;
    private final int[] colX1 = new int[MAX_COLLIDERS], colY1 = new int[MAX_COLLIDERS];
    private final int[] colX2 = new int[MAX_COLLIDERS], colY2 = new int[MAX_COLLIDERS];
    private static final int MAX_ROOFS = 16;
    private int roofCount = 0;
    private final int[] roofX = new int[MAX_ROOFS], roofY = new int[MAX_ROOFS];
    private final int[] roofSortY = new int[MAX_ROOFS], roofKind = new int[MAX_ROOFS], roofReqBldg = new int[MAX_ROOFS];

    private final int[] sortKey = new int[128];
    private final int[] sortRef = new int[128];

    private String toastText = null;
    public int toastTicks = 0;
    private int toastColor = PixFont.COL_GOLD;

    // Chuỗi Liên Trảm COMBO, Chống đè chữ chiêu, Tạm nhường tay lái Auto-Farm & Hạt thời tiết Quần xã 60 FPS (Zero-GC!)
    public int comboCount = 0;
    private int comboTimer = 0;
    private int skillShoutCd = 0;
    private int manualSteerHoldTicks = 0;
    private int autoRaidPickDelay = 0;
    private int autoEquipTick = 0;

    private static final int MAX_MOTES = 14;
    private final int[] moteX = new int[MAX_MOTES];
    private final int[] moteY = new int[MAX_MOTES];
    private boolean motesReady = false;

    public GWCanvas(GuardianWarMIDlet midlet) {
        super(false);
        this.midlet = midlet;
        setFullScreenMode(true);
        titleCursor = DataStore.hasSaveOnDisk ? 0 : 1;
    }

    public boolean isInGameplay() {
        return appState == STATE_PLAY && playMode != MODE_TUTORIAL;
    }

    public void triggerScreenShake(int ticks) {
        if (ticks > camShakeTicks) camShakeTicks = ticks;
    }

    public boolean isNearBossForHud() {
        if (!bossAlive || bossMaxHp <= 0) return false;
        if (playMode != MODE_WORLD) return true;
        return approxDist(leaderX, leaderY, bossX, bossY) <= 240;
    }

    public int getActiveSquadCount() {
        int cnt = 0;
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim; s++) if (sqHeroIdx[s] >= 0) cnt++;
        return cnt > 0 ? cnt : 1;
    }

    public int getAliveSquadCount() {
        int cnt = 0;
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim; s++) if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) cnt++;
        return cnt;
    }

    public int getSquadHpPercent() {
        long cur = 0, mx = 0;
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim; s++) {
            if (sqHeroIdx[s] >= 0 && sqMaxHp[s] > 0) {
                cur += sqHp[s];
                mx += sqMaxHp[s];
            }
        }
        return mx > 0 ? (int) ((cur * 100L) / mx) : 100;
    }

    public void startLoop() {
        running = true;
        paused = false;
        loopThread = new Thread(this);
        loopThread.start();
    }

    public void pauseLoop() {
        paused = true;
        heldDirs = 0;
    }

    public void resumeLoop() {
        paused = false;
        heldDirs = 0;
    }

    public void stopLoop() {
        running = false;
    }

    public void showToast(String msg, int col) {
        toastText = msg;
        toastColor = col;
        toastTicks = 76; // ~1.25 giây gọn gàng ở 60 FPS
    }

    private void closeMenuToGameplay() {
        UIRenderer.gachaAutoMode = 0;
        UIRenderer.medalShopOpen = false;
        menuState = UIRenderer.MENU_NONE;
        DataStore.freeMenuAssets();
    }

    // =========================================================================
    // VÒNG LẶP 60 FPS THỰC THỤ (16ms/FRAME — MƯỢT TUYỆT ĐỐI TRÊN ARM11 600MHz E72!)
    // =========================================================================
    /**
     * Vòng lặp bước cố định 60 Hz tách rời khung hình:
     * - Logic luôn chạy đúng 60 lần/giây thực (tốc độ game không bị chậm khi máy vẽ nặng).
     * - Máy chậm: chạy bù tối đa MAX_CATCHUP bước logic rồi vẽ 1 lần (không xoắn ốc tụt FPS).
     * - Không có bước logic mới -> không vẽ lại (tiết kiệm CPU/pin).
     * Đồng hồ Thread.sleep trên S60 thô (~15.6ms) nên bộ tích lũy bù sai số thay vì tin sleep.
     */
    private static final int STEP_UNITS = 1000;   // 1 bước = 1000/60 ms (đơn vị ms*60)
    private static final int MAX_CATCHUP = 4;

    private void tick60() {
        tickCount++;
        if (appState == STATE_PLAY) {
            updateIdleMines60Hz();
            UIRenderer.tickEvents(this);
            if (dlgActive) {
                // Hộp thoại chân dung đang hiển thị
            } else if (menuState == UIRenderer.MENU_NONE) {
                updateGameplay60Hz();
            } else if (menuState == UIRenderer.MENU_GACHA) {
                UIRenderer.updateGachaAnim(this, rng);
            } else if (menuState == UIRenderer.MENU_RAID_CARDS && DataStore.modAutoFarmMode > 0) {
                if (autoRaidPickDelay > 0) {
                    autoRaidPickDelay--;
                } else {
                    applyRaidCardChoice(pickBestRaidBuffSlot());
                }
            }
        }
        if (camShakeTicks > 0) camShakeTicks--;
        if (toastTicks > 0) toastTicks--;
        if (questBannerTicks > 0) questBannerTicks--;
        if (autoFarmArmTicks > 0) autoFarmArmTicks--;
    }

    public void run() {
        Graphics g = getGraphics();
        long last = System.currentTimeMillis();
        int acc = STEP_UNITS; // vẽ ngay khung đầu tiên
        while (running) {
            long now = System.currentTimeMillis();
            long dt = now - last;
            last = now;
            if (dt < 0L) dt = 0L;
            if (dt > 250L) dt = 250L; // quay lại từ nền / GC dài: không chạy bù quá 1/4 giây
            if (paused) {
                acc = 0;
            } else {
                acc += (int) dt * 60;
                int steps = 0;
                try {
                    synchronized (stateLock) {
                        while (acc >= STEP_UNITS && steps < MAX_CATCHUP) {
                            tick60();
                            acc -= STEP_UNITS;
                            steps++;
                        }
                        if (steps == MAX_CATCHUP && acc >= STEP_UNITS) acc = 0;
                        if (steps > 0) renderFrame(g);
                    }
                    if (steps > 0) flushGraphics();
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
            int waitMs = paused ? 120 : ((STEP_UNITS - acc) / 60);
            if (waitMs < 1) waitMs = 1;
            try {
                Thread.sleep(waitMs);
            } catch (InterruptedException ie) {}
        }
    }

    private void updateIdleMines60Hz() {
        if (playMode == MODE_TUTORIAL) return;
        mineAccumTick++;
        if (mineAccumTick >= 60) { // Mỗi 1 giây thực (60 tick)
            mineAccumTick = 0;
            if (DataStore.townBldgBuilt[6] != 0) {
                int gCap = DataStore.goldMineLv * 1200;
                int cCap = DataStore.crystalMineLv * 80;
                int mineBonus = 100 + DataStore.getOutpostMineBonusPct();
                if (DataStore.storedMineGold < gCap) {
                    DataStore.storedMineGold += ((6 + DataStore.goldMineLv * 4) * mineBonus) / 100;
                    if (DataStore.storedMineGold > gCap) DataStore.storedMineGold = gCap;
                }
                if (DataStore.storedMineCrystal < cCap) {
                    DataStore.storedMineCrystal += ((1 + (DataStore.crystalMineLv >> 1)) * mineBonus) / 100;
                    if (DataStore.storedMineCrystal > cCap) DataStore.storedMineCrystal = cCap;
                }
            }
        }
    }

    // =========================================================================
    // HỘP THOẠI CHÂN DUNG KIỂU GUNDAM & MÀN MỞ ĐẦU LÂU ĐÀI BÓNG TỐI (/maps/m7.png)
    // =========================================================================
    private void clearDialogue() {
        dlgActive = false;
        dlgCount = 0;
        dlgIdx = 0;
        dlgEndTutorial = false;
    }

    private void pushDialogue(boolean isBoss, int pIdx, String speaker, String text) {
        if (dlgCount >= 6) return;
        dlgIsBoss[dlgCount] = isBoss;
        dlgPortrait[dlgCount] = pIdx < 0 ? 0 : pIdx;
        dlgSpeaker[dlgCount] = speaker;
        dlgText[dlgCount] = text;
        dlgCount++;
        dlgActive = true;
    }

    public void startTutorialPrologue() {
        playMode = MODE_TUTORIAL;
        clearTransientEntities();
        clearDialogue();
        tutKeys = 0;
        tutRescued = 0;
        tutClimaxTriggered = false;
        DataStore.getFieldBldgSheet();
        activeMapId = 7; // Bản đồ Lâu Đài Bóng Tối MapTutorial có Móng Vuốt Quỷ & Thảm Đỏ!
        DataStore.selectTerrain(activeMapId);

        worldW = 720;
        worldH = 360;

        addBuilding(false, 11, 11, 650, 185, 0, -1, null);
        addBuilding(false, 8,  9,  210, 95,  0, -1, null);
        addBuilding(false, 8,  9,  210, 285, 0, -1, null);
        addBuilding(false, 8,  9,  470, 95,  0, -1, null);
        addBuilding(false, 8,  9,  470, 285, 0, -1, null);
        addProp(11, 340, 88,  0, -1);
        addProp(11, 340, 292, 0, -1);

        int h1 = DataStore.findHeroByOrigId(1010);
        if (h1 < 0) h1 = 3;
        int h2 = DataStore.findHeroByOrigId(1024);
        if (h2 < 0) h2 = 6;
        addProp(14, 305, 255, 1, h1);
        addProp(14, 435, 125, 1, h2);

        int eGuard = 18 % DataStore.enemyCount;
        DataStore.getEnemySheet(eGuard);
        spawnMob(0, eGuard, false, 235, 185, 3);
        spawnMob(1, eGuard, false, 275, 155, 3);
        spawnMob(2, eGuard, false, 385, 205, 3);
        spawnMob(3, eGuard, false, 455, 180, 4);

        int luciferIdx = DataStore.LUCIFER;
        spawnBoss(luciferIdx, 595, 185, 30, "Chúa tể bóng tối");
        bossMaxHp = 50000;
        bossHp = bossMaxHp;

        leaderX = 88;
        leaderY = 185;
        int renna = DataStore.findHeroByOrigId(1003);
        if (renna < 0) renna = 2;
        for (int i = 0; i < 6; i++) {
            sqHeroIdx[i] = -1;
            sqHp[i] = 0;
            sqMaxHp[i] = 0;
            sqX[i] = leaderX + FORM_DX[i];
            sqY[i] = leaderY + FORM_DY[i];
        }
        sqHeroIdx[0] = 0;     sqMaxHp[0] = 2600; sqHp[0] = 2600; DataStore.getHeroSheet(0);
        sqHeroIdx[1] = renna; sqMaxHp[1] = 2300; sqHp[1] = 2300; DataStore.getHeroSheet(renna);

        snapCameraImmediate();
        midlet.playBgm(4); // Nhạc Boss Lucifer gốc!

        pushDialogue(false, 0, "Arthur", "Năm 16xx, Chúa tể bóng tối trở lại! Ta phải tiến lên!");
        pushDialogue(false, h1, DataStore.heroName[h1], "Con quái vật đang giữ chìa khóa, cứu tôi với!");
    }

    private void triggerTutorialLuciferClimax() {
        if (tutClimaxTriggered) return;
        tutClimaxTriggered = true;
        heldDirs = 0;
        int luciferIdx = DataStore.LUCIFER;
        int renna = DataStore.findHeroByOrigId(1003);
        if (renna < 0) renna = 2;

        spawnVfx(11, leaderX, leaderY - 12, 0xFF2838);
        spawnVfx(5,  leaderX + 18, leaderY - 6, 0x88D8FF);
        triggerScreenShake(16);
        midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
        for (int s = 0; s < 4; s++) {
            if (sqHeroIdx[s] >= 0) sqHp[s] = 1;
        }

        clearDialogue();
        dlgEndTutorial = true;
        pushDialogue(true,  luciferIdx, "Chúa tể bóng tối", "Biến khỏi mắt ta, lũ chuột bọ! Thật thảm hại!");
        pushDialogue(false, 0,          "Arthur",           "Không thể kết thúc như vậy được!");
        pushDialogue(false, renna,      DataStore.heroName[renna], "Tôi sẽ mang cơ hội thứ hai đến cho bạn! Hãy tìm đường về ngôi làng.");
    }

    private void finishTutorialToCaerleon() {
        clearDialogue();
        DataStore.tutorialDone = 1;
        loadWorldZone(0, 0);
        DataStore.saveGame();
    }

    private int cacheTutKey = -1;
    private String strTutObj = "";

    public String getTutorialObjectiveText() {
        if (tutRescued < 2) {
            int k = (tutKeys << 8) | tutRescued;
            if (k != cacheTutKey) {
                cacheTutKey = k;
                int shownKeys = tutKeys > 2 ? 2 : tutKeys;
                strTutObj = "Chìa khóa " + shownKeys + "/2 • Cứu " + tutRescued + "/2";
            }
            return strTutObj;
        }
        return "Tiến tới Chúa tể bóng tối";
    }

    // =========================================================================
    // DỰNG LÀNG CAERLEON (6 NPC ĐỘNG + LỘ TRÌNH XÂY CÔNG TRÌNH!), 20 VÙNG & 10 CHẾ ĐỘ
    // =========================================================================
    public void syncSquadFromData() {
        DataStore.sanitizeSquad();
        DataStore.markStatsDirty();
        if (playMode == MODE_TUTORIAL) return;
        int maxS = DataStore.maxSquadSlots();
        for (int i = 0; i < 6; i++) {
            int hi = (i < maxS) ? DataStore.squad[i] : -1;
            if (hi >= 0 && DataStore.heroLv[hi] <= 0) hi = -1;
            if (sqHeroIdx[i] != hi) {
                target[i] = -1;
                sqSkill1Cd[i] = sqSkill2Cd[i] = castPause[i] = waveCount[i] = 0;
            }
            sqHeroIdx[i] = hi;
            if (hi >= 0) {
                int mhp = DataStore.getHeroMaxHp(hi);
                if (playMode == MODE_PVP && DataStore.pvpStatueLv > 0) {
                    mhp += (mhp * DataStore.pvpStatueLv * 8) / 100;
                } else if (playMode == MODE_TOWER && DataStore.activeTowerType > 0 && DataStore.heroGroup[hi] == DataStore.activeTowerType) {
                    mhp += (mhp * 35) / 100;
                }
                sqMaxHp[i] = mhp;
                if (sqHp[i] <= 0 || sqHp[i] > mhp) sqHp[i] = mhp;
                if (sqX[i] == 0 && sqY[i] == 0) {
                    sqX[i] = leaderX + FORM_DX[i];
                    sqY[i] = leaderY + FORM_DY[i];
                }
                DataStore.getHeroSheet(hi);
                prepareSpells(i,hi);
            } else {
                prepareSpells(i,-1);
                sqHp[i] = 0;
                sqMaxHp[i] = 0;
            }
        }
    }

    public void healEntireSquad() {
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int i = 0; i < lim; i++) {
            int hi = sqHeroIdx[i];
            if (hi >= 0) {
                boolean wasDead = (sqHp[i] <= 0);
                if (playMode != MODE_TUTORIAL) {
                    int mhp = DataStore.getHeroMaxHp(hi);
                    if (playMode == MODE_PVP && DataStore.pvpStatueLv > 0) {
                        mhp += (mhp * DataStore.pvpStatueLv * 8) / 100;
                    } else if (playMode == MODE_TOWER && DataStore.activeTowerType > 0 && DataStore.heroGroup[hi] == DataStore.activeTowerType) {
                        mhp += (mhp * 35) / 100;
                    }
                    sqMaxHp[i] = mhp;
                }
                sqHp[i] = sqMaxHp[i];
                if (wasDead) {
                    sqX[i] = leaderX + FORM_DX[i];
                    sqY[i] = leaderY + FORM_DY[i];
                }
            }
        }
    }

    public boolean saveProgress() {
        synchronized (stateLock) {
            if (menuState == UIRenderer.MENU_GACHA) UIRenderer.finishSpin(this,rng);
            collectAllRemainingDrops();
            return DataStore.saveGame();
        }
    }

    private void collectAllRemainingDrops() {
        if (playMode == MODE_TUTORIAL) return;
        for (int i = 0; i < MAX_DROPS; i++) {
            if (drpLife[i] > 0) {
                grantDropPayload(drpIcon[i], drpAmount[i]);
                drpLife[i] = 0;
            }
        }
    }

    private void clearTransientEntities() {
        collectAllRemainingDrops();
        bldgCount = 0;
        npcCount = 0;
        propCount = 0;
        colliderCount = 0;
        roofCount = 0;
        bossAlive = false;
        bossRespawn = 0;
        bossHitFlash = 0;
        for (int i = 0; i < MAX_MOBS; i++) {
            mobAlive[i] = false;
            elite[i] = false;
            mobRespawn[i] = 0;
            mobIsBotHero[i] = false;
            mobHitFlash[i] = 0;
        }
        for (int i = 0; i < MAX_PROJS; i++) prjActive[i] = false;
        for (int i = 0; i < MAX_AOE; i++) aoeTimer[i] = 0;
        for (int i = 0; i < MAX_VFX; i++) {
            vfxLife[i] = sig[i] = 0;
            sigSheet[i] = null;
        }
        skillShoutCd = 0;
        for (int i = 0; i < MAX_DROPS; i++) drpLife[i] = 0;
        for (int i = 0; i < MAX_FLOATS; i++) fltLife[i] = 0;
        clearStatusEffects();
    }

    private void clearStatusEffects() {
        for (int s = 0; s < 6; s++) { sqTauntT[s] = 0; sqLifeT[s] = 0; sqRageT[s] = 0; sqShield[s] = 0; }
        for (int i = 0; i < MAX_MOBS; i++) { mobCurseT[i] = 0; mobStunT[i] = 0; mobFreezeT[i] = 0; mobDotT[i] = 0; mobDotKind[i] = 0; mobSkillCd[i] = 180; }
        for (int i = 0; i < MAX_SUMMONS; i++) sumLife[i] = 0;
        teamDefT = 0; teamAtkT = 0; teamHotT = 0; teamCleanseT = 0; teamCritBuffT = 0;
        bossCurseT = 0; bossStunT = 0; bossStunCdT = 0; bossFreezeT = 0; bossDotT = 0; bossDotKind = 0;
        teamHasteTicks = ghostTicks = 0;
        bossTextDamage = bossTextTicks = 0;
        bossTextCrit = false;
        comboCount = comboTimer = 0;
        bridgeClearing = exitClearing = 0;
        for (int s = 0; s < 6; s++) {
            aimTarget[s] = target[s] = -1;
            castPause[s] = haste[s] = sqSkill1Cd[s] = sqSkill2Cd[s] = 0;
            waveCount[s] = 0;
        }
        pendingHitFx = 0;
    }

    private void addBuilding(boolean isTown, int spr0, int spr1, int x, int y, int action, int rmSlot, String label) {
        if (bldgCount >= MAX_BLDGS) return;
        bldgIsTown[bldgCount] = isTown;
        bldgSpr0[bldgCount] = spr0;
        bldgSpr1[bldgCount] = spr1;
        bldgX[bldgCount] = x;
        bldgY[bldgCount] = y;
        bldgAction[bldgCount] = action;
        bldgRoadmapSlot[bldgCount] = rmSlot;
        bldgLabel[bldgCount] = label;
        bldgBuildLabel[bldgCount] = (rmSlot >= 4 && label != null) ? ("Xây " + label) : label;
        bldgCount++;
    }

    private void addCollider(int x1, int y1, int x2, int y2) {
        if (colliderCount >= MAX_COLLIDERS) return;
        colX1[colliderCount] = x1; colY1[colliderCount] = y1;
        colX2[colliderCount] = x2; colY2[colliderCount] = y2;
        colliderCount++;
    }

    private void addRoof(int kind, int x, int y, int sortY) {
        addRoof(kind, x, y, sortY, -1);
    }

    private void addRoof(int kind, int x, int y, int sortY, int reqTownBldg) {
        if (roofCount >= MAX_ROOFS) return;
        roofKind[roofCount] = kind;
        roofX[roofCount] = x;
        roofY[roofCount] = y;
        roofSortY[roofCount] = sortY;
        roofReqBldg[roofCount] = reqTownBldg;
        roofCount++;
    }

    private void addTownNpc(int row, int x, int y, int rmSlot) {
        if (npcCount >= MAX_NPCS) return;
        npcRow[npcCount] = row;
        npcX[npcCount] = x;
        npcY[npcCount] = y;
        npcLinkSlot[npcCount] = rmSlot;
        npcCount++;
    }

    private void addProp(int kind, int x, int y, int hp, int extra) {
        if (propCount >= MAX_PROPS) return;
        propKind[propCount] = kind;
        propX[propCount] = x;
        propY[propCount] = y;
        propHp[propCount] = hp;
        propMaxHp[propCount] = hp;
        propRespawn[propCount] = 0;
        propShake[propCount] = 0;
        propExtra[propCount] = extra;
        propCount++;
    }

    public void loadWorldZone(int zIdx, int entrySide) {
        if (zIdx < 0) zIdx = 0;
        if (zIdx >= DataStore.zoneCount) zIdx = DataStore.zoneCount - 1;
        playMode = MODE_WORLD;
        raidAtkBonusPct = 0;
        raidCritBonus = 0;
        raidCdrPct = 0;
        raidDefPct = 0;
        DataStore.currentZone = zIdx;
        DataStore.freeMenuAssets();
        clearTransientEntities();

        if (DataStore.isTownZone(zIdx)) {
            activeMapId = 0;
            DataStore.selectTerrain(10);
            DataStore.getTownBldgSheet();
            worldW = 720;
            worldH = 520;
            int treeK = DataStore.zoneTree[zIdx] & 7;

            // 4 Công trình xây sẵn + 4 Công trình thuộc Lộ trình Xây dựng Caerleon (4..7)!
            addBuilding(true, 0,  0,  317, 272, -1,                        -1, "Cây ước nguyện");
            addBuilding(true, 1,  2,  208, 255, UIRenderer.MENU_GACHA,     -1, "Cổng khải huyền");
            addBuilding(true, 9,  9,  212, 376, UIRenderer.MENU_EVENT,     -1, "Sự kiện & Nhiệm vụ");
            addBuilding(true, 10, 10, 304, 178, UIRenderer.MENU_ROADMAP,   -1, "Lộ trình Thế giới");

            addBuilding(true, 4,  4,  496, 168, UIRenderer.MENU_FORGE,      4, "Lò rèn");
            addBuilding(true, 3,  3,  226, 166, UIRenderer.MENU_TRAINING,   5, "Sân huấn luyện");
            addBuilding(true, 5,  5,  506, 376, UIRenderer.MENU_MINE,       6, "Tháp mỏ & Đổi đồ");
            addBuilding(true, 6,  7,  570, 305, UIRenderer.MENU_CHALLENGE,  7, "Khinh khí cầu");
            addBuilding(true, 8,  8,  360, 412, UIRenderer.MENU_PET,        7, "Trại thú cưng");

            int outZone = (zIdx + 1 < DataStore.zoneCount) ? (zIdx + 1) : 1;
            addBuilding(true, 10, 10, 360, 44,  -4, -1, DataStore.zoneName[outZone]);

            // 6 NPC hoạt ảnh 60 FPS đứng gác bên từng công trình trong Làng!
            addTownNpc(3, 398, 282, -1); // Tiên nữ Caerleon bên Cây ước nguyện
            addTownNpc(0, 456, 180,  4); // Thợ rèn đập búa bên Lò rèn
            addTownNpc(1, 268, 178,  5); // Kiếm sư bên Sân huấn luyện
            addTownNpc(4, 466, 386,  6); // Thợ mỏ bên Tháp mỏ tự động
            addTownNpc(2, 532, 320,  7); // Thuyền trưởng bên Khinh khí cầu
            addTownNpc(5, 250, 386, -1); // Thương nhân bên Bảng Sự kiện

            addProp(22, 306, 122, 0, -1);
            addProp(22, 414, 122, 0, -1);
            addProp(23, 294, 308, 0, -1);
            addProp(21, 148, 146, 0, -1);
            addProp(20, 572, 146, 0, -1);
            addProp(21, 148, 428, 0, -1);
            addProp(20, 572, 428, 0, -1);

            addProp(treeK, 84,  155, 30, -1);
            addProp(treeK, 636, 155, 30, -1);
            addProp(treeK, 88,  375, 30, -1);
            addProp(treeK, 632, 375, 30, -1);
            addProp(7,     98,  265, 40, -1);
            addProp(8,     622, 265, 40, -1);

            // Lớp tiền cảnh 2.5D Làng Caerleon: cổng vòm Bắc + mái nhà + tán cây che đầu nhân vật khi đi phía sau!
            addRoof(0, 360, 108, 114);
            addCollider(320, 74, 336, 108);
            addCollider(384, 74, 400, 108);
            addRoof(1, 265, 92, 100);
            addRoof(1, 455, 92, 100);
            addRoof(2, 142, 224, 238);
            addRoof(2, 578, 224, 238);

            leaderX = 360;
            leaderY = (entrySide == 1) ? 105 : 318;
            midlet.playBgm(0);
        } else {
            int bio = DataStore.zoneBiome[zIdx] & 0xFF;
            activeMapId = (bio >= 1 && bio <= 6) ? bio : 1;
            DataStore.selectTerrain(10 + zIdx);
            int off = zIdx * 8;
            bridgeY = DataStore.routes[off];
            exitY = DataStore.routes[off+1];
            lairX = DataStore.routes[off+2];
            lairY = DataStore.routes[off+3];
            DataStore.getFieldBldgSheet();
            worldW = 980;
            worldH = 540;
            int treeSpr = DataStore.zoneTree[zIdx] & 7;
            int wDiffBonus = (DataStore.worldDifficultyLv - 1) * 4;
            int recLv = (DataStore.zoneRecLv[zIdx] & 0xFF) + wDiffBonus;

            addBuilding(false, 7, 7, 46,  270, -3, -1, DataStore.zoneName[zIdx - 1]);
            addBuilding(false, 0, 1, 132, 205, -1, -1, "Trại nghỉ");
            addBuilding(false, 4, 5, 132, 342, UIRenderer.MENU_ROADMAP, -1, "Cổng Lộ trình");
            if (zIdx == 10 || zIdx == 15) {
                addBuilding(false, 2, 3, 214, 354, -5, -1, zIdx == 10 ? "Tiền đồn W2" : "Tiền đồn W3");
                addCollider(198, 338, 230, 356);
            }
            addCollider(116, 188, 148, 206);
            int archKind = zIdx < 10 ? 0 : (zIdx < 15 ? 3 : 4);
            addRoof(archKind, 488, bridgeY + 12, bridgeY + 20);
            addRoof(zIdx >= 15 ? 4 : 2, 132, 186, 202);

            int dLink = DataStore.zoneDungeonLink[zIdx];
            if (dLink >= 0 && dLink < DataStore.dungeonCount) {
                addBuilding(false, 2, 3, 705, 132, -10 - dLink, -1, DataStore.dungeonName[dLink]);
            }

            if (zIdx + 1 < DataStore.zoneCount) {
                boolean nextUnl = (DataStore.zoneUnlocked[zIdx + 1] != 0);
                if (nextUnl) DataStore.zoneInnerFogCleared[zIdx] = 1;
                addBuilding(false, nextUnl ? 7 : 6, nextUnl ? 7 : 6, 926, exitY, -2, -1, DataStore.zoneName[zIdx + 1]);
            }

            addProp(10, 485, 83,  0, -1);
            addProp(10, 490, 465, 0, -1);
            addProp(21, 505, bridgeY - 48, 0, -1);
            addProp(20, 505, bridgeY + 48, 0, -1);
            if (DataStore.zoneWorld[zIdx] >= 2) {
                addProp(11, 635, 175, 0, -1);
                addProp(11, 635, 385, 0, -1);
            }

            for (int t = 0; t < 12; t++) {
                int tk = (t % 3 == 1 && treeSpr == 0) ? 1 : treeSpr;
                addProp(tk, WORLD_TREE_XS[t] + (t * 37 + zIdx * 19) % 55 - 27, WORLD_TREE_YS[t] + (zIdx * 33 + t * 11) % 71 - 35, 30 + recLv * 4, -1);
            }
            for (int m = 0; m < 4; m++) {
                addProp((m & 1) == 0 ? 7 : 8, WORLD_MINE_XS[m] + zIdx * 21 % 51 - 25, WORLD_MINE_YS[m] + (zIdx * 17 + m * 37) % 93 - 46, 40 + recLv * 5, -1);
            }

            addProp(DataStore.zoneChestDone[zIdx] != 0 ? 13 : 12, DataStore.routes[off+6], DataStore.routes[off+7], 1, -1);

            int rescueHero = DataStore.zoneRescueHero[zIdx];
            if (rescueHero >= 0 && DataStore.zoneRescueDone[zIdx] == 0) {
                int cx = DataStore.routes[off+4];
                int cy = DataStore.routes[off+5];
                addProp(14, cx, cy, 1, rescueHero);
            }

            int e1 = DataStore.zoneEnemy1[zIdx] % DataStore.enemyCount;
            int e2 = DataStore.zoneEnemy2[zIdx] % DataStore.enemyCount;
            DataStore.getEnemySheet(e1);
            DataStore.getEnemySheet(e2);
            // Bốn nhóm, hai thủ lĩnh. Đặt lệch đường chính để có khoảng đi vòng.
            int e3 = (e2 + 1 + zIdx % 5) % DataStore.enemyCount;
            int e4 = (e1 + 7 + zIdx % 4) % DataStore.enemyCount;
            int pack = zIdx < 4 ? 4 : zIdx < 12 ? 5 : 6;
            for (int i = 0; i < pack * 4; i++) {
                int group = i / pack, n = i % pack;
                int ax = group == 0 ? 224 : group == 1 ? 410 : group == 2 ? 656 : 830;
                int ay = group == 0 ? 258 : group == 1 ? bridgeY : group == 2 ? (bridgeY + lairY) / 2 : lairY;
                int px = ax + (n % 3 - 1) * 47 + (zIdx * 9 + group * 17) % 27;
                int py = ay + (n / 3 * 2 - 1) * (30 + ((i * 29 + zIdx * 11) % 67));
                int type = n == 0 ? (group % 2 == 0 ? e3 : e4) : (i % 2 == 0 ? e1 : e2);
                spawnMob(i, type, false, px, py, recLv + group / 2);
                if (n == 0 && (group == 1 || group == 3)) {
                    elite[i] = true;
                    mobMaxHp[i] *= 2;
                    mobHp[i] = mobMaxHp[i];
                    mobAtk[i] += mobAtk[i] / 2;
                }
            }

            int bIdx = DataStore.zoneBossIdx[zIdx];
            if (bIdx >= 0 && bIdx < DataStore.bossCount) {
                spawnBoss(bIdx, lairX, lairY, recLv, DataStore.bossName[bIdx]);
            }

            if (entrySide == 2) {
                DataStore.zoneInnerFogCleared[zIdx] = 1;
                leaderX = 875;
            } else {
                leaderX = 92;
            }
            leaderY = entrySide == 2 ? exitY : 270;
            midlet.playBgm(DataStore.zoneWorld[zIdx] >= 2 ? 2 : 1);
        }

        for (int i = 0; i < 6; i++) {
            sqX[i] = leaderX + FORM_DX[i];
            sqY[i] = leaderY + FORM_DY[i];
            if (!walkable(sqX[i], sqY[i])) { sqX[i] = leaderX; sqY[i] = leaderY; }
        }
        syncSquadFromData();
        healEntireSquad();
        snapCameraImmediate();
        checkQuestAutoCompletion();
        getQuestShortText();
        showToast(DataStore.zoneName[zIdx], PixFont.COL_GOLD);
    }

    // -------------------------------------------------------------------------
    // CÁC CHẾ ĐỘ THÁCH THỨC ĐẤU TRƯỜNG & HẦM NGỤC TRÊN MAP PRE-PAINTED m8, m9, m7!
    // -------------------------------------------------------------------------
    public void startDungeonMode(int dIdx) {
        if (DataStore.scrolls <= 0) {
            showToast("Không đủ Cuộn hầm ngục", PixFont.COL_RED);
            return;
        }
        DataStore.scrolls--;
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 30;
        playMode = MODE_DUNGEON;
        activeDungeonIdx = dIdx;
        dungeonWave = 1;
        closeMenuToGameplay();
        int dMap = DataStore.dungeonBiome[dIdx] & 0xFF;
        if (dMap < 1 || dMap > 8) dMap = 8;
        int mw = (dMap >= 1 && dMap <= 6) ? 980 : 540;
        int mh = (dMap >= 1 && dMap <= 6) ? 540 : 380;
        setupArenaMap(dMap, mw, mh, true, false);
        spawnDungeonWave();
        midlet.playBgm(3);
        showToast(DataStore.dungeonName[dIdx] + " • 1/3", PixFont.COL_GOLD);
    }

    private void spawnDungeonWave() {
        int lv = (DataStore.dungeonLv[activeDungeonIdx] & 0xFF) + DataStore.dungeonDiff * 12;
        int e1 = DataStore.dungeonE1[activeDungeonIdx] % DataStore.enemyCount;
        int e2 = DataStore.dungeonE2[activeDungeonIdx] % DataStore.enemyCount;
        DataStore.getEnemySheet(e1);
        DataStore.getEnemySheet(e2);
        int baseX = (worldW > 600) ? 250 : 225;
        int cy = worldH / 2;
        for (int i = 0; i < 8; i++) {
            spawnMob(i, (i % 2 == 0) ? e1 : e2, false, baseX + (i % 4) * 64, cy - 82 + (i / 4) * 165, lv + dungeonWave * 2);
        }
        if (dungeonWave == 3) {
            int bIdx = DataStore.dungeonBoss[activeDungeonIdx] % DataStore.bossCount;
            spawnBoss(bIdx, baseX + 215, cy, lv + 5, DataStore.bossName[bIdx]);
            midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
        }
    }

    public void startDungeonRaidMode() {
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 30;
        playMode = MODE_RAID;
        dungeonWave = 1;
        raidAtkBonusPct = 0;
        raidCritBonus = 0;
        raidCdrPct = 0;
        raidDefPct = 0;
        closeMenuToGameplay();
        setupArenaMap(8, 540, 380, false, false);
        spawnRaidWave();
        midlet.playBgm(3);
        showToast("Đột kích hầm ngục • Tầng 1/3", PixFont.COL_GOLD);
    }

    private void spawnRaidWave() {
        int lv = DataStore.playerLv * 2 + dungeonWave * 5;
        int e1 = (dungeonWave * 3) % DataStore.enemyCount;
        int e2 = (dungeonWave * 3 + 2) % DataStore.enemyCount;
        DataStore.getEnemySheet(e1);
        DataStore.getEnemySheet(e2);
        for (int i = 0; i < 8; i++) {
            spawnMob(i, (i & 1) == 0 ? e1 : e2, false, 225 + (i % 4) * 62, 105 + (i / 4) * 165, lv);
        }
        if (dungeonWave == 3) {
            int bIdx = 12;
            spawnBoss(bIdx, 430, 190, lv + 4, DataStore.bossName[bIdx]);
            midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
        }
    }

    private void rollRaidBuffCards() {
        for (int c = 0; c < 3; c++) {
            int pick = (rng.nextInt() & 0x7FFFFFFF) % 6;
            for (int t = 0; t < 12; t++) {
                int cand = (rng.nextInt() & 0x7FFFFFFF) % 6;
                boolean dup = false;
                for (int p = 0; p < c; p++) if (UIRenderer.raidChoices[p] == cand) dup = true;
                if (!dup) { pick = cand; break; }
            }
            UIRenderer.raidChoices[c] = pick;
        }
        UIRenderer.raidCardCursor = pickBestRaidBuffSlot();
        autoRaidPickDelay = 36;
        menuState = UIRenderer.MENU_RAID_CARDS;
    }

    private int pickBestRaidBuffSlot() {
        int bestSlot = 0, bestScore = -1;
        int hpPct = getSquadHpPercent();
        for (int c = 0; c < 3; c++) {
            int b = UIRenderer.raidChoices[c] % 6;
            int sc = (b == 0) ? 90 : ((b == 1) ? 80 : ((b == 3) ? 75 : ((b == 4) ? 65 : (hpPct < 65 ? 100 : 40))));
            if (sc > bestScore) { bestScore = sc; bestSlot = c; }
        }
        return bestSlot;
    }

    public void startDarkTowerMode() {
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 25;
        playMode = MODE_TOWER;
        closeMenuToGameplay();
        int tType = DataStore.activeTowerType & 3;
        setupArenaMap(tType == 0 ? 8 : (tType == 1 ? 5 : (tType == 2 ? 6 : 4)), tType == 0 ? 540 : 980, tType == 0 ? 380 : 540, false, false);
        int fl = DataStore.getActiveTowerFloor();
        int lv = fl * 3;
        // Chuẩn TowerTrialChallengeInfoConfig Android gốc: đánh đội hình Anh Hùng Bóng Đêm (có tung chiêu)!
        int baseX = (worldW > 600) ? 280 : 255;
        int cy = worldH / 2;
        int oppCnt = (fl >= 10) ? 5 : 4;
        pvpRng.setSeed(fl * 65537L + tType * 997L + 13L);
        for (int i = 0; i < oppCnt; i++) {
            int botH = (pvpRng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
            if (tType > 0) {
                for (int tries = 0; tries < 24; tries++) {
                    int cand = (pvpRng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
                    if (DataStore.heroGroup[cand] == tType) { botH = cand; break; }
                }
            }
            DataStore.getHeroSheet(botH);
            spawnMob(i, botH, true, baseX + (i % 2) * 62, cy - 84 + (i / 2) * 76, lv);
            mobSkillCd[i] = 120 + i * 35;
        }
        if (fl % 3 == 0) {
            int bIdx = ((fl / 3) + tType * 3) % DataStore.bossCount;
            spawnBoss(bIdx, baseX + 165, cy, lv + 3, DataStore.bossName[bIdx]);
            midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
        }
        midlet.playBgm(3);
        showToast(UIRenderer.TOWER_NAMES[tType] + " • Tầng " + fl, PixFont.COL_GOLD);
    }

    public void startGoldenMimicMode() {
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 30;
        playMode = MODE_GOLDEN;
        raidTimerTicks = 3600; // 60 giây chuẩn ở 60 FPS!
        raidTotalDmg = 0L;
        closeMenuToGameplay();
        setupArenaMap(9, 540, 380, false, false); // m9.png: Sàn Đá Núi Tiền Vàng gốc!
        addProp(12, 200, 92,  0, -1);
        addProp(12, 355, 92,  0, -1);
        addProp(12, 200, 298, 0, -1);
        addProp(12, 355, 298, 0, -1);
        spawnBoss(10, 385, 190, DataStore.playerLv * 2 + 8, "Vua Quỷ Hòm Vàng");
        midlet.playBgm(3);
        midlet.playSfx(GuardianWarMIDlet.SFX_MIMIC_GOLD);
        showToast("Kho báu khổng lồ • 60 giây", PixFont.COL_GOLD);
    }

    public void startSpecialTrialMode(int mode) {
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 30;
        playMode = mode;
        dungeonWave = 1;
        closeMenuToGameplay();
        if (mode == MODE_DEFENSE) {
            setupArenaMap(0, 720, 520, false, false);
            addBuilding(true, 0, 0, 140, 260, -1, -1, "Cây ước nguyện");
            DataStore.getTownBldgSheet();
            defenseTreeMaxHp = 2200 + DataStore.playerLv * 260;
            defenseTreeHp = defenseTreeMaxHp;
            spawnDefenseWave();
            midlet.playBgm(3);
            showToast("Bảo vệ Caerleon • Đợt 1/3", PixFont.COL_GOLD);
            return;
        }
        setupArenaMap(8, 540, 380, false, false);
        int lv = DataStore.playerLv * 2 + 5;
        int e1 = (mode * 3) % DataStore.enemyCount;
        int e2 = (mode * 3 + 1) % DataStore.enemyCount;
        DataStore.getEnemySheet(e1);
        DataStore.getEnemySheet(e2);
        for (int i = 0; i < 8; i++) {
            spawnMob(i, (i & 1) == 0 ? e1 : e2, false, 260 + (i % 4) * 60, 100 + (i / 4) * 165, lv);
        }
        int bIdx = (mode == MODE_PET_DUNGEON) ? 3 : 14;
        spawnBoss(bIdx, 445, 190, lv + 3, DataStore.bossName[bIdx]);
        midlet.playBgm(3);
        showToast((mode == MODE_PET_DUNGEON) ? "Hầm ngục thú cưng" : "Kho báu nữ hoàng", PixFont.COL_GOLD);
    }

    private void spawnDefenseWave() {
        int lv = DataStore.playerLv * 2 + 3 + dungeonWave * 3;
        int e1 = (dungeonWave * 4) % DataStore.enemyCount;
        int e2 = (dungeonWave * 4 + 1) % DataStore.enemyCount;
        DataStore.getEnemySheet(e1);
        DataStore.getEnemySheet(e2);
        int cnt = 6 + dungeonWave * 2;
        if (cnt > 12) cnt = 12;
        for (int i = 0; i < cnt; i++) {
            spawnMob(i, (i & 1) == 0 ? e1 : e2, false, 410 + (i % 4) * 56, 155 + (i / 4) * 105, lv);
        }
        if (dungeonWave == 3) {
            spawnBoss(13, 560, 260, lv + 4, DataStore.bossName[13]);
            midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
        }
    }

    public void startWorldBossMode() {
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 35;
        playMode = MODE_WORLDBOSS;
        closeMenuToGameplay();
        raidTimerTicks = 2700; // 45 giây @ 60 FPS
        raidTotalDmg = 0L;
        int wb = DataStore.activeWorldBoss & 1;
        if (wb == 1) {
            setupArenaMap(6, 720, 360, true, false); // Đấu trường Bóng Tối cho Bạch tuộc bóng đêm
            spawnBoss(DataStore.DARK_OCTOPUS, 540, 185, 65, DataStore.bossName[DataStore.DARK_OCTOPUS]);
            bossMaxHp = 1200000;
            bossHp = bossMaxHp;
            midlet.playBgm(4);
            midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
            showToast("Trùm TG 2: Bạch tuộc bóng đêm • 45s", PixFont.COL_VIP);
        } else {
            setupArenaMap(7, 720, 360, true, true); // m7.png: Thánh Điện Lucifer!
            int bIdx = DataStore.LUCIFER;
            spawnBoss(bIdx, 540, 185, 55, "Ma Vương Lucifer");
            bossMaxHp = 600000;
            bossHp = bossMaxHp;
            midlet.playBgm(4);
            midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);
            showToast("Trùm thế giới Lucifer • 45 giây", PixFont.COL_RED);
        }
    }

    public void startPvpArenaMode(boolean harderOpponent) {
        DataStore.addDailyProg(4, 1);
        DataStore.addWeeklyProg(4, 1);
        DataStore.bpExp += 30;
        playMode = MODE_PVP;
        pvpMatchDmg = 0L;
        for (int i = 0; i < 6; i++) {
            pvpHeroDmg[i] = 0L;
            pvpHeroHeal[i] = 0L;
            pvpHeroIdSnap[i] = DataStore.squad[i];
        }
        closeMenuToGameplay();
        setupArenaMap(8, 540, 380, false, false); // m8.png: Vòng Đấu Trường Ngôi Sao Hoàng Gia!
        int oppLv = 5 + (DataStore.pvpRankPts - 900) / 35 + (harderOpponent ? 4 : 0);
        if (oppLv < 2) oppLv = 2;
        int sumSqLv = 0, sqCnt = 0;
        long sumSqAtk = 0L, sumSqHp = 0L;
        for (int i = 0; i < 6; i++) {
            int hi = DataStore.squad[i];
            if (hi >= 0 && hi < DataStore.heroCount && DataStore.heroLv[hi] > 0) {
                sumSqLv += DataStore.heroLv[hi];
                sumSqAtk += DataStore.getHeroAtk(hi);
                sumSqHp += DataStore.getHeroMaxHp(hi);
                sqCnt++;
            }
        }
        if (sqCnt > 0) {
            int avgLv = sumSqLv / sqCnt;
            int scaledLv = avgLv - 2 + (harderOpponent ? 4 : 0);
            if (scaledLv > oppLv) oppLv = scaledLv;
        }
        int avgAtk = sqCnt > 0 ? (int) (sumSqAtk / sqCnt) : 40;
        int avgHp = sqCnt > 0 ? (int) (sumSqHp / sqCnt) : 400;
        pvpRng.setSeed(UIRenderer.pvpOppSeed * 7919L + (harderOpponent ? 31L : 7L));
        for (int i = 0; i < 6; i++) {
            int botHero = ((pvpRng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount);
            DataStore.getHeroSheet(botHero);
            spawnMob(i, botHero, true, 380 + (i % 2) * 44, 115 + (i / 2) * 74, oppLv);
            long targetHp = (long) avgAtk * (harderOpponent ? 33L : 22L);
            if (DataStore.modNoCooldown) targetHp *= 4;
            if (targetHp > 4500000L) targetHp = 4500000L;
            if ((int) targetHp > mobMaxHp[i]) {
                mobMaxHp[i] = (int) targetHp;
                mobHp[i] = mobMaxHp[i];
            }
            long targetAtk = (long) avgHp / (harderOpponent ? 22L : 30L);
            if (targetAtk > 95000L) targetAtk = 95000L;
            if ((int) targetAtk > mobAtk[i]) mobAtk[i] = (int) targetAtk;
            mobSkillCd[i] = 35 + i * 18;
        }
        midlet.playBgm(3);
        showToast("Đấu trường Hoàng Gia 6v6", PixFont.COL_GOLD);
    }

    private void setupArenaMap(int mapId, int w, int h, boolean addBraziers, boolean isLuciferThrone) {
        clearTransientEntities();
        activeMapId = mapId;
        DataStore.selectTerrain(mapId);
        DataStore.getFieldBldgSheet();
        worldW = w;
        worldH = h;
        if (addBraziers) {
            addBuilding(false, 8, 9, 150, 82,     0, -1, null);
            addBuilding(false, 8, 9, w - 160, 82, 0, -1, null);
            addBuilding(false, 8, 9, 150, h - 32, 0, -1, null);
            addBuilding(false, 8, 9, w - 160, h - 32, 0, -1, null);
        }
        if (isLuciferThrone) {
            addBuilding(false, 11, 11, w - 64, h / 2, 0, -1, null);
        }
        leaderX = (playMode == MODE_DEFENSE) ? 200 : 108;
        leaderY = h / 2;
        for (int i = 0; i < 6; i++) {
            sqX[i] = leaderX + FORM_DX[i];
            sqY[i] = leaderY + FORM_DY[i];
        }
        syncSquadFromData();
        healEntireSquad();
        snapCameraImmediate();
    }

    private void spawnMob(int slot, int typeIdx, boolean isBotHero, int x, int y, int lv) {
        mobLevel[slot] = lv;
        elite[slot] = false;
        mobAlive[slot] = true;
        mobType[slot] = typeIdx;
        mobIsBotHero[slot] = isBotHero;
        mobX[slot] = x;
        mobY[slot] = y;
        mobHomeX[slot] = x;
        mobHomeY[slot] = y;
        mobMaxHp[slot] = isBotHero ? (360 + lv * 82) : (110 + lv * 48);
        mobHp[slot] = mobMaxHp[slot];
        mobAtk[slot] = isBotHero ? (22 + lv * 8) : (10 + lv * 5);
        mobAtkCd[slot] = 32 + (slot * 9);
        mobAtkAnim[slot] = 0;
        mobMoving[slot] = 0;
        mobRespawn[slot] = 0;
        mobHitFlash[slot] = 0;
        mobCurseT[slot] = 0;
        mobStunT[slot] = 0;
        mobFreezeT[slot] = 0;
        mobDotT[slot] = 0;
        mobDotKind[slot] = 0;
        mobSkillCd[slot] = 160 + slot * 24;
        mobFaceLeft[slot] = true;
    }

    private void spawnBoss(int bIdx, int x, int y, int lv, String title) {
        DataStore.getBossSheet(bIdx);
        bossAlive = true;
        bossIdx = bIdx;
        activeBossTitle = title;
        bossX = x;
        bossY = y;
        bossMaxHp = 1350 + lv * 410 + lv * lv * 18;
        bossHp = bossMaxHp;
        bossAtk = 26 + lv * 9;
        bossAtkCd = 70;
        bossAtkAnim = 0;
        bossMoving = 0;
        bossSkillCd = 165;
        bossRespawn = 0;
        bossHitFlash = 0;
        bossCurseT = 0;
        bossStunT = 0;
        bossStunCdT = 0;
        bossFreezeT = 0;
        bossDotT = 0;
        bossDotKind = 0;
        bossFaceLeft = true;
    }

    // =========================================================================
    // MÔ PHỎNG THỜI GIAN THỰC 60 FPS (DI CHUYỂN MƯỢT + DUAL SKILL 1 & SKILL 2 + RƠI ĐỒ!)
    // =========================================================================
    private int getInnerFogBridgeWoodReq(int zIdx) {
        if (zIdx <= 0) return 0;
        if (zIdx == 1) return 5;
        int base = DataStore.zoneFogWood[zIdx] & 0xFFFF;
        return base > 10 ? (base / 2) : 8;
    }

    private void updateGameplay60Hz() {
        if (comboTimer > 0) {
            comboTimer--;
            if (comboTimer == 0) comboCount = 0;
        }
        if (skillShoutCd > 0) skillShoutCd--;
        if (bridgeClearing > 0) bridgeClearing--;
        if (exitClearing > 0) exitClearing--;
        if ((tickCount & 31) == 0 && playMode == MODE_WORLD) {
            checkQuestAutoCompletion();
        }

        int activeDirs = heldDirs;
        if (activeDirs != 0) {
            manualSteerHoldTicks = 75;
        } else if (manualSteerHoldTicks > 0) {
            manualSteerHoldTicks--;
        } else if (DataStore.modAutoFarmMode > 0 && playMode != MODE_TUTORIAL) {
            activeDirs = computeAutoFarmDirs();
        }

        int dx = 0, dy = 0;
        if ((activeDirs & BIT_LEFT) != 0) dx -= 1;
        if ((activeDirs & BIT_RIGHT) != 0) dx += 1;
        if ((activeDirs & BIT_UP) != 0) dy -= 1;
        if ((activeDirs & BIT_DOWN) != 0) dy += 1;

        squadMoving = (dx != 0 || dy != 0);
        if (squadMoving) {
            // Ở 60 FPS: 2px/tick (~120px/s) siêu mượt, Tốc độ x2 = 4px/tick (~240px/s), Pet Rab tăng nhẹ tốc chạy!
            boolean petSpd = DataStore.hasPetSpeedBonus();
            int spd = DataStore.modFastSpeed ? 4 : ((((tickCount & (petSpd ? 1 : 3)) == 0) ? 3 : 2));
            if (teamHasteTicks > 0 && (tickCount & 1) == 0) spd++;
            if (dx != 0 && dy != 0 && spd > 2) {
                spd = (spd * 3) / 4;
            }
            if (dx < 0) leaderFaceLeft = true;
            else if (dx > 0) leaderFaceLeft = false;

            int nextX = leaderX + dx * spd;
            int nextY = leaderY + dy * spd;

            if (playMode == MODE_WORLD) {
                if (!walkable(nextX, leaderY)) nextX = leaderX;
                if (!walkable(nextX, nextY)) nextY = leaderY;
            }
            leaderX = nextX;
            leaderY = nextY;
            if (leaderX < 28) leaderX = 28;
            if (leaderX > worldW - 28) leaderX = worldW - 28;
            if (leaderY < 44) leaderY = 44;
            if (leaderY > worldH - 22) leaderY = worldH - 22;

            if (playMode == MODE_WORLD) {
                checkAutoGateTransition(dx, dy);
            }
        }
        if (campHealCd > 0) campHealCd--;
        updateSmoothCamera();

        // Giải cứu 2 đồng đội & kích hoạt cao trào Lucifer tại Lâu Đài Bóng Tối!
        if (playMode == MODE_TUTORIAL) {
            for (int p = 0; p < propCount; p++) {
                if (propKind[p] == 14 && propRespawn[p] == 0 && approxDist(leaderX, leaderY, propX[p], propY[p]) <= 56) {
                    if (tutKeys > 0) {
                        tutKeys--;
                        tutRescued++;
                        propRespawn[p] = 999999;
                        int rh = propExtra[p];
                        if (rh >= 0 && tutRescued + 1 < 6) {
                            int slot = tutRescued + 1;
                            sqHeroIdx[slot] = rh;
                            sqMaxHp[slot] = 2200;
                            sqHp[slot] = 2200;
                            sqX[slot] = propX[p];
                            sqY[slot] = propY[p];
                            DataStore.getHeroSheet(rh);
                            spawnVfx(10, propX[p], propY[p] - 12, 0xFFE048);
                            midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                            clearDialogue();
                            pushDialogue(false, rh, DataStore.heroName[rh], "Cảm ơn bạn đã giúp tôi!");
                        }
                    } else if (tickCount % 55 == 0) {
                        spawnFloat(propX[p], propY[p] - 42, "Cần chìa khóa", PixFont.COL_RED);
                    }
                }
            }
            if (approxDist(leaderX, leaderY, bossX, bossY) <= 108) {
                triggerTutorialLuciferClimax();
                return;
            }
        }

        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        int aliveHeroes = 0;
        tickStatusEffects(lim);
        if (teamHasteTicks > 0) teamHasteTicks--;
        if (ghostTicks > 0) ghostTicks--;
        if (bossTextTicks > 0 && --bossTextTicks == 0) flushBossText();
        updateWaves();
        boolean refresh = tickCount % 8 == 0;
        for (int s = 0; s < lim; s++) if (target[s] >= 0 && !aliveTarget(target[s])) refresh = true;
        if (refresh) pickTargets(lim);
        boolean anyThreatNear = (findNearestEnemyForHero(leaderX, leaderY, 168) != -1);
        if (anyThreatNear) {
            outOfCombatTicks = 0;
        } else {
            outOfCombatTicks++;
            int reviveTicks = 360 - (DataStore.stBranch2Lv[5] & 0xFF) * 20;
            if (reviveTicks < 160) reviveTicks = 160;
            if (outOfCombatTicks >= reviveTicks) {
                outOfCombatTicks = reviveTicks - 110;
                for (int s = 0; s < lim; s++) {
                    if (sqHeroIdx[s] >= 0 && sqHp[s] <= 0 && sqMaxHp[s] > 0) {
                        sqHp[s] = (sqMaxHp[s] * 45) / 100;
                        if (sqHp[s] < 1) sqHp[s] = 1;
                        sqX[s] = leaderX + FORM_DX[s];
                        sqY[s] = leaderY + FORM_DY[s];
                        spawnVfx(4, sqX[s], sqY[s] - 10, 0x58FF98);
                    }
                }
            }
        }

        for (int s = 0; s < lim; s++) {
            int hi = sqHeroIdx[s];
            if (hi < 0 || sqHp[s] <= 0) continue;
            aliveHeroes++;
            if (haste[s] > 0) haste[s]--;
            if (castPause[s] > 0) castPause[s]--;
            if (sqAtkCd[s] > 0) sqAtkCd[s]--;
            if (sqSkill1Cd[s] > 0) sqSkill1Cd[s]--;
            if (sqSkill2Cd[s] > 0) sqSkill2Cd[s]--;
            if (sqAtkAnimTick[s] > 0) sqAtkAnimTick[s]--;

            int formX = leaderX + FORM_DX[s];
            int formY = leaderY + FORM_DY[s];

            int id = target[s];
            boolean follow = !aliveTarget(id) || approxDist(leaderX, leaderY, sqX[s], sqY[s]) > 175;
            if (!follow && squadMoving && approxDist(leaderX,leaderY,targetX(id),targetY(id)) > 116) follow = true;
            if (follow) {
                movePointTowards(s, formX, formY, DataStore.modFastSpeed ? 6 : 4);
                sqFaceLeft[s] = leaderFaceLeft;
                sqAnimFrame[s] = squadMoving ? 2 + (((tickCount+s*3)>>2)%3)
                        : chopAnimTick > 0 ? 5 + (((tickCount+s*2)>>2)%3) : ((tickCount>>4)&1);
            } else {
                int targetCode = id;
                int tx = targetX(id), ty = targetY(id);
                int reach = (DataStore.heroRange[hi] & 65535) + (id == 999 ? 25 : 0);
                boolean ranged = DataStore.heroIsRanged[hi] != 0;
                int dist = approxDist(sqX[s], sqY[s], tx, ty);
                sqFaceLeft[s] = tx < sqX[s];
                if ((tickCount+s)%8 == 0 || aimTarget[s] != id) {
                    aimPoint[s] = nextCombatPoint(s,tx,ty,reach,ranged);
                    aimTarget[s] = id;
                }
                int point = aimPoint[s];
                int ax = point == 0 ? tx : point >> 16, ay = point == 0 ? ty : point & 65535;
                if (dist > reach || (point != 0 && approxDist(sqX[s],sqY[s],ax,ay) > 4)) {
                    movePointTowards(s, ax, ay, DataStore.modFastSpeed ? 5 : 3);
                    sqAnimFrame[s] = 2 + (((tickCount+s*3)>>2)%3);
                } else sqAnimFrame[s] = (tickCount>>4)&1;
                if (dist <= reach) {
                    boolean hasActiveSk2 = hi != 53 && (DataStore.heroLv[hi] >= 10 || playMode == MODE_TUTORIAL) && (DataStore.heroSk2Passive[hi] == 0);
                    if (castPause[s] == 0 && sqSkill1Cd[s] <= 0 && hi != 1 && hi != 3) {
                        castHeroActiveSkill(s, hi, false, targetCode, tx, ty);
                        int cd = (DataStore.heroSk1Cd[hi] & 0xFFFF) * 2; // quy đổi sang 60Hz
                        if (raidCdrPct > 0) cd = (cd * (100 - raidCdrPct)) / 100;
                        sqSkill1Cd[s] = DataStore.modNoCooldown ? 28 : (cd < 75 ? 75 : cd);
                        castPause[s] = DataStore.modNoCooldown ? 6 : 14;
                        sqAtkCd[s] = 23;
                        sqAtkAnimTick[s] = 18;
                    } else if (castPause[s] == 0 && hasActiveSk2 && sqSkill2Cd[s] <= 0) {
                        castHeroActiveSkill(s, hi, true, targetCode, tx, ty);
                        int cd2 = (DataStore.heroSk2Cd[hi] & 0xFFFF) * 2;
                        if (raidCdrPct > 0) cd2 = (cd2 * (100 - raidCdrPct)) / 100;
                        sqSkill2Cd[s] = DataStore.modNoCooldown ? 36 : (cd2 < 100 ? 100 : cd2);
                        castPause[s] = DataStore.modNoCooldown ? 6 : 14;
                        sqAtkCd[s] = 23;
                        sqAtkAnimTick[s] = 18;
                    } else if (sqAtkCd[s] <= 0) {
                        performHeroBasicAttack(s, hi, targetCode, tx, ty);
                        int baseCd = (DataStore.heroIsRanged[hi] != 0) ? 38 : 32;
                        int asp = DataStore.getSquadAtkSpdPct() + (haste[s] > 0 ? 30 : 0) + (teamAtkT > 0 ? 15 : 0) + (sqRageT[s] > 0 ? 35 : 0);
                        int finCd = (baseCd * 100) / asp;
                        sqAtkCd[s] = finCd < 14 ? 14 : finCd;
                        sqAtkAnimTick[s] = 14;
                    }
                    if (sqAtkAnimTick[s] > 0) sqAnimFrame[s] = 5 + (((18 - sqAtkAnimTick[s]) >> 1) % 3);
                }
            }
        }

        if (aliveHeroes == 0) {
            handleSquadWipe();
            return;
        }

        if (DataStore.activePet >= 0 && DataStore.activePet < DataStore.petCount && playMode != MODE_TUTORIAL) {
            int ap = DataStore.activePet;
            int pLv = DataStore.petLv[ap] & 0xFF;
            int pAwk = DataStore.petAwaken[ap] & 0xFF;
            if (petSkillCd > 0) petSkillCd--;
            if (petShootCd > 0) petShootCd--;
            int pt = (petSkillCd <= 0 || petShootCd <= 0) ? findNearestEnemyForHero(leaderX, leaderY, 155) : -1;
            if (pt != -1) {
                int tx = (pt == 999) ? bossX : mobX[pt];
                int ty = (pt == 999) ? bossY : mobY[pt];
                int lAtk = DataStore.getHeroAtk(sqHeroIdx[0] >= 0 ? sqHeroIdx[0] : 0);
                int petDmg = (22 + pLv * 12 + pAwk * 32) + (lAtk * (45 + pLv * 3 + pAwk * 8)) / 100;
                if (DataStore.modDmgMult > 1) petDmg = (DataStore.modDmgMult >= 999) ? 999999 : (petDmg * DataStore.modDmgMult);
                if (petSkillCd <= 0) {
                    castPetActiveSkill(ap, pt, tx, ty, petDmg);
                    int baseCd = 280 - pAwk * 20;
                    petSkillCd = DataStore.modNoCooldown ? 72 : (baseCd < 160 ? 160 : baseCd);
                    petShootCd = 42;
                } else if (petShootCd <= 0) {
                    spawnProjectile(true, 5, leaderX, leaderY - 18, tx, ty - 12, petDmg, false);
                    petShootCd = 54;
                }
            }
        }
        updateSummons60Hz();

        if (chopAnimTick > 0) chopAnimTick--;
        if (!squadMoving && playMode == MODE_WORLD) {
            updateGatheringAndTownBuilding60Hz();
        } else if (playMode == MODE_WORLD) {
            updatePassiveCampHeal();
        }

        updateMonstersAndBoss60Hz();
        updateAoeTelegraphs();
        updateProjectiles();
        updateDropsAndFloats();
        updateSpecialArenaRules();
    }

    private boolean walkable(int x, int y) {
        if (playMode != MODE_WORLD) return true;
        int z = DataStore.currentZone;
        if (z != 0) {
            if (x >= 525 && x <= 591 && (y < bridgeY - 32 || y > bridgeY + 32)) return false;
            if (x > 523 && DataStore.zoneInnerFogCleared[z] == 0) return false;
            if (y < 62 || y > 476) return false;
        } else {
            if (y < 104 && (x < 315 || x > 405)) return false;
            if (y > 450 || x < 92 || x > 628) return false;
            for (int i = 0; i < bldgCount; i++) {
                if (bldgAction[i] == -4) continue;
                int dx = x - bldgX[i], dy = y - bldgY[i];
                if (dx > -26 && dx < 26 && dy >= -24 && dy <= 6) return false;
            }
        }
        for (int c = 0; c < colliderCount; c++) {
            if (x >= colX1[c] && x <= colX2[c] && y >= colY1[c] && y <= colY2[c]) return false;
        }
        return true;
    }

    private boolean crossRiver(int x, int tx) {
        return playMode == MODE_WORLD && DataStore.currentZone != 0 &&
               ((x <= 591 && tx > 591) || (x >= 525 && tx < 525));
    }

    private void movePointTowards(int slot, int tx, int ty, int step) {
        if (crossRiver(sqX[slot], tx)) {
            ty = bridgeY;
            if (sqY[slot] < bridgeY - 30 || sqY[slot] > bridgeY + 30) tx = sqX[slot];
        }
        int dx = tx - sqX[slot], dy = ty - sqY[slot];
        int x = sqX[slot] + (dx > step ? step : dx < -step ? -step : dx);
        int y = sqY[slot] + (dy > step ? step : dy < -step ? -step : dy);
        if (walkable(x, sqY[slot])) sqX[slot] = x;
        if (walkable(sqX[slot], y)) sqY[slot] = y;
        if (approxDist(sqX[slot], sqY[slot], leaderX, leaderY) > 195 && playMode == MODE_WORLD) {
            sqX[slot] = leaderX;
            sqY[slot] = leaderY;
        }
    }

    private static int approxDist(int x1, int y1, int x2, int y2) {
        int dx = x1 - x2; if (dx < 0) dx = -dx;
        int dy = y1 - y2; if (dy < 0) dy = -dy;
        return (dx > dy) ? (dx + (dy >> 1)) : (dy + (dx >> 1));
    }

    private boolean aliveTarget(int id) {
        return id == 999 ? bossAlive : id >= 0 && id < MAX_MOBS && mobAlive[id];
    }

    private int targetX(int id) { return id == 999 ? bossX : mobX[id]; }
    private int targetY(int id) { return id == 999 ? bossY : mobY[id]; }

    // Chọn lại theo đợt, không duyệt cả bãi cho từng tướng ở mỗi khung.
    private void pickTargets(int lim) {
        for (int i = 0; i <= MAX_MOBS; i++) assigned[i] = 0;
        int z = DataStore.currentZone;
        boolean sealed = playMode == MODE_WORLD && z > 0 && DataStore.zoneInnerFogCleared[z] == 0;
        for (int s = 0; s < lim; s++) {
            int hi = sqHeroIdx[s];
            if (hi < 0 || sqHp[s] <= 0) { target[s] = -1; continue; }
            int best = -1, score = 10000;
            for (int i = 0; i <= MAX_MOBS; i++) {
                int id = i == MAX_MOBS ? 999 : i;
                if (!aliveTarget(id)) continue;
                int x = targetX(id), y = targetY(id);
                if (sealed && x > 523) continue;
                if (approxDist(leaderX, leaderY, x, y) > 166) continue;
                int d = approxDist(sqX[s], sqY[s], x, y);
                if (d > 202) continue;
                int cost = d + 75 * assigned[i] - (id == target[s] ? 32 : 0);
                if (id != 999 && elite[id]) cost -= 16;
                if (id != 999 && DataStore.heroIsRanged[hi] != 0 && mobHp[id] < mobMaxHp[id] / 3) cost -= 18;
                if (cost < score) { score = cost; best = id; }
            }
            target[s] = best;
            if (best >= 0) assigned[best == 999 ? MAX_MOBS : best]++;
        }
    }

    private int nextCombatPoint(int s, int x, int y, int reach, boolean ranged) {
        if (target[s] == 999) {
            int radius = ranged ? reach - 9 : reach - 3;
            int px = x + RING_X[s] * radius / 100;
            int py = y + RING_Y[s] * radius / 100;
            if (px >= 15 && px <= worldW-15 && py >= 45 && py < worldH-12 &&
                    walkable(px,py) && approxDist(leaderX,leaderY,px,py) <= 177) return (px<<16)|py;
        }
        int best = 0, score = 99999;
        for (int p = 0; p < 6; p++) {
            int a = (s + p) % 6;
            int tx = ranged ? x + (leaderX <= x ? -1 : 1) * (reach - 14 - (a % 2) * 16) : x + ARC_X[a] * (reach - 4) / 40;
            int ty = ranged ? y + (a * 24 - 60) : y + ARC_Y[a] * (reach - 4) / 40;
            if (tx < 15 || ty < 38 || tx >= worldW - 14 || ty >= worldH - 9 || !walkable(tx,ty)) continue;
            if (approxDist(x,y,tx,ty) > reach || approxDist(leaderX,leaderY,tx,ty) > 180) continue;
            int cost = approxDist(sqX[s], sqY[s], tx, ty) + p * 3;
            for (int k = 0; k < 6; k++) {
                if (s == k || sqHp[k] <= 0 || sqHeroIdx[k] < 0) continue;
                int sep = approxDist(tx,ty,sqX[k],sqY[k]);
                if (sep < 35) cost += (35 - sep) * 5;
            }
            if (cost < score) { best = (tx << 16) | ty; score = cost; }
        }
        return best;
    }

    private int findNearestEnemyForHero(int hx, int hy, int maxDist) {
        int z = DataStore.currentZone;
        boolean blockEast = (playMode == MODE_WORLD && !DataStore.isTownZone(z) && DataStore.zoneInnerFogCleared[z] == 0);
        int bestCode = -1, bestD = maxDist;
        if (bossAlive && (!blockEast || bossX <= 550)) {
            int d = approxDist(hx, hy, bossX, bossY);
            if (d <= bestD) { bestD = d; bestCode = 999; }
        }
        for (int i = 0; i < MAX_MOBS; i++) {
            if (!mobAlive[i] || (blockEast && mobX[i] > 550)) continue;
            int d = approxDist(hx, hy, mobX[i], mobY[i]);
            if (d < bestD) { bestD = d; bestCode = i; }
        }
        return bestCode;
    }

    private final boolean[] tmpCrit = new boolean[1];

    private int computeRollDamage(int hIdx, int pctScale, boolean forceCrit, boolean[] outCrit) {
        int atk = (playMode == MODE_TUTORIAL) ? 260 : DataStore.getHeroAtk(hIdx);
        if (raidAtkBonusPct > 0) atk += (atk * raidAtkBonusPct) / 100;
        if (teamAtkT > 0) atk += (atk * 25) / 100;
        if (rollSlot >= 0 && rollSlot < 6 && sqRageT[rollSlot] > 0) atk += (atk * 40) / 100;
        if (playMode == MODE_PVP && DataStore.pvpStatueLv > 0) atk += (atk * DataStore.pvpStatueLv * 8) / 100;
        int pvpBuff = (playMode == MODE_PVP && rollSlot >= 0 && rollSlot < 6) ? DataStore.getPvpSlotBuff(rollSlot) : -1;
        if (pvpBuff == 0) atk += (atk * 20) / 100;
        else if (pvpBuff == 5) atk += (atk * 15) / 100;
        if (playMode == MODE_TOWER && DataStore.activeTowerType > 0 && DataStore.heroGroup[hIdx] == DataStore.activeTowerType) {
            atk += (atk * 35) / 100;
        }
        int dmg = (int) (((long) atk * pctScale) / 100L);
        if (dmg < 1) dmg = 1;
        int critRate = DataStore.getHeroCrit(hIdx) + raidCritBonus + (teamCritBuffT > 0 ? 25 : 0) + (pvpBuff == 1 ? 15 : 0);
        boolean crit = forceCrit || (((rng.nextInt() & 0x7FFFFFFF) % 100) < critRate);
        int critMult = DataStore.getSquadCritDmgPct() + (teamCritBuffT > 0 ? 30 : 0) + (pvpBuff == 2 ? 35 : 0);
        if (crit) dmg = (int) (((long) dmg * critMult) / 100L);
        if (DataStore.modDmgMult > 1 && playMode != MODE_TUTORIAL) {
            long m = (long) dmg * DataStore.modDmgMult;
            dmg = (DataStore.modDmgMult >= 999 || m > 999999L) ? 999999 : (int) m;
        }
        outCrit[0] = crit;
        return dmg;
    }

    private void performHeroBasicAttack(int slot, int hIdx, int targetCode, int tx, int ty) {
        rollSlot = slot;
        if (hIdx == 2 && healWeakest(8,slot)) return;
        int dmg = computeRollDamage(hIdx, 100, false, tmpCrit);
        if (DataStore.heroIsRanged[hIdx] != 0) {
            int pSpr = (DataStore.heroGroup[hIdx] == 2) ? ((hIdx & 1) == 0 ? 1 : 3) : 0;
            spawnProjectile(true, pSpr, sqX[slot], sqY[slot] - 15, tx, ty - 15, dmg, tmpCrit[0]);
            if (lastProjIdx >= 0) prjOwner[lastProjIdx] = slot;
            midlet.playSfx(GuardianWarMIDlet.SFX_BOW_SHOT);
        } else {
            spawnVfx(0, tx, ty - 16, 0xFFE468);
            midlet.playSfx(GuardianWarMIDlet.SFX_HIT);
            damageEnemyTarget(slot, targetCode, dmg, tmpCrit[0]);
        }
    }

    /**
     * Thi triển KỸ NĂNG 1 hoặc KỸ NĂNG 2 thật của cả 56 Anh Hùng kèm 12 dải VFX 6-frame 52x52 (/vfx/fx00..11.png) & SFX WAV gốc!
     */
    private void castHeroActiveSkill(int slot, int hIdx, boolean isSkill2, int targetCode, int tx, int ty) {
        int vfxId = (isSkill2 ? DataStore.heroSk2Vfx[hIdx] : DataStore.heroSk1Vfx[hIdx]) & 0xFF;
        if (vfxId >= DataStore.VFX_STRIP_COUNT) vfxId = vfxId % 12;
         // 12 = Mưa hoa hồng: đánh như mưa tên, hình riêng
        int skFx = isSkill2 ? DataStore.heroSk2Fx[hIdx] : DataStore.heroSk1Fx[hIdx];
        rollSlot = slot;
        // Kích buff bản thân & đồng đội TRƯỚC khi gây sát thương (để Hút máu / Cuồng nộ / Công đội có tác dụng ngay!)
        applySkillStatusEffect(slot, hIdx, skFx);
        boolean isHitFx = (skFx == DataStore.FX_CURSE || skFx == DataStore.FX_STUN || skFx == DataStore.FX_EXECUTE
            || skFx == DataStore.FX_BURN || skFx == DataStore.FX_POISON || skFx == DataStore.FX_BLEED || skFx == DataStore.FX_FREEZE);
        pendingHitFx = isHitFx ? skFx : 0;
        castSlotForProj = slot;
        castSkillBehaviour(slot, hIdx, isSkill2, skFx, targetCode, tx, ty, vfxId);
        pendingHitFx = 0;
        castSlotForProj = -1;
    }

    private int castSlotForProj = -1;
    private int lastProjIdx = -1;

    // ---------------------------------------------------------------------
    // 17 HIỆU ỨNG TRẠNG THÁI, TRIỆU HỒI ĐỆ & 15 CHIÊU CHỦ ĐỘNG THÚ CƯNG
    // ---------------------------------------------------------------------
    private void grantTeamShield(int pctMaxHp) {
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim; s++) {
            if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                int sh = (sqMaxHp[s] * pctMaxHp) / 100;
                if (sh < 40) sh = 40;
                if (sh > sqShield[s]) sqShield[s] = sh;
            }
        }
    }

    private void spawnSummonUnit(byte kind, int heroIdx, int x, int y, int atk, int lifeTicks) {
        int slot = -1, minLife = Integer.MAX_VALUE;
        for (int i = 0; i < MAX_SUMMONS; i++) {
            if (sumLife[i] <= 0) { slot = i; break; }
            if (sumLife[i] < minLife) { minLife = sumLife[i]; slot = i; }
        }
        if (slot < 0) return;
        sumKind[slot] = kind;
        sumHeroIdx[slot] = heroIdx;
        sumX[slot] = x;
        sumY[slot] = y;
        sumAtk[slot] = atk < 15 ? 15 : atk;
        sumLife[slot] = lifeTicks;
        sumCd[slot] = 18;
    }

    private void updateSummons60Hz() {
        for (int i = 0; i < MAX_SUMMONS; i++) {
            if (sumLife[i] <= 0) continue;
            sumLife[i]--;
            if (sumCd[i] > 0) sumCd[i]--;
            int tc = findNearestEnemyForHero(sumX[i], sumY[i], 220);
            if (tc != -1) {
                int tx = (tc == 999) ? bossX : mobX[tc];
                int ty = (tc == 999) ? bossY : mobY[tc];
                if (approxDist(sumX[i], sumY[i], tx, ty) > 28) {
                    if (sumHeroIdx[i] != 38) stepEntityTowards(sumX, sumY, i, tx, ty, 2);
                    else if (sumCd[i] <= 0) {
                        sumCd[i] = 45;
                        spawnProjectile(true,3,sumX[i],sumY[i]-12,tx,ty-12,sumAtk[i],false);
                    }
                } else if (sumCd[i] <= 0) {
                    sumCd[i] = 34;
                    int d = sumAtk[i];
                    if (DataStore.modDmgMult > 1 && playMode != MODE_TUTORIAL) {
                        d = (DataStore.modDmgMult >= 999) ? 999999 : (d * DataStore.modDmgMult);
                    }
                    spawnVfx(sumKind[i] == 1 ? 10 : 0, sumX[i], sumY[i] - 14, sumKind[i] == 2 ? 0x68D8FF : 0xFFE468);
                    damageEnemyTarget(-1, tc, d, false);
                }
            } else {
                stepEntityTowards(sumX, sumY, i, leaderX + ((i & 1) == 0 ? -24 : 24), leaderY + 14, 2);
            }
        }
    }

    private void castPetActiveSkill(int petIdx, int targetCode, int tx, int ty, int petDmg) {
        if (petIdx < 0 || petIdx >= DataStore.PET_ACT_NAMES.length) return;
        int vfx = DataStore.PET_ACT_VFX[petIdx] & 0xFF;
        if (skillShoutCd <= 0) {
            skillLabel = DataStore.PET_ACT_NAMES[petIdx];
            skillShoutCd = 34;
        }
        int skDmg = (petDmg * 185) / 100;
        switch (petIdx) {
            case 0: // Flame Wing: Cầu lửa + Thiêu đốt
                pendingHitFx = DataStore.FX_BURN;
                spawnVfx(3, tx, ty - 16, 0xFF6820);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_FIRE);
                for (int k = -1; k <= 1; k++) spawnProjectile(true, 1, leaderX, leaderY - 18, tx + k * 18, ty - 12 + k * 8, skDmg, false);
                pendingHitFx = 0;
                break;
            case 1: // Speed: Bật Khiên cả đội
                grantTeamShield(28);
                spawnVfx(10, leaderX, leaderY - 12, 0x68E8FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_HEAL);
                spawnFloat(leaderX, leaderY - 58, "KHIÊN ĐỘI", PixFont.COL_BLUE);
                break;
            case 2: // Lucky: Đòn chí mạng (+25% CM, +30% ST CM cả đội)
                teamCritBuffT = 360;
                spawnVfx(10, leaderX, leaderY - 12, 0xFFE048);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_HEAL);
                spawnFloat(leaderX, leaderY - 58, "CHÍ MẠNG+", PixFont.COL_GOLD);
                break;
            case 3: // Cyber: Tia laser AoE + Choáng
                pendingHitFx = DataStore.FX_STUN;
                spawnVfx(8, tx, ty - 16, 0x48D8FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_LASER);
                damageEnemiesInRadius(-1, tx, ty, 58, skDmg, false);
                pendingHitFx = 0;
                break;
            case 4: // Shadowwing: Chia sẻ sự sống (hồi đội + Nguyền địch)
                pendingHitFx = DataStore.FX_CURSE;
                spawnVfx(4, leaderX, leaderY - 14, 0xD068FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_DARK);
                healLivingSquadPct(18);
                damageEnemiesInRadius(-1, tx, ty, 60, skDmg, false);
                pendingHitFx = 0;
                break;
            case 5: // Slimy: Chia nhỏ (triệu hồi 2 đệ Slime!)
                spawnVfx(10, leaderX, leaderY - 12, 0x58E8FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_ICE);
                spawnSummonUnit((byte) 2, 0, leaderX - 20, leaderY + 10, petDmg, 360);
                spawnSummonUnit((byte) 2, 0, leaderX + 20, leaderY + 10, petDmg, 360);
                break;
            case 6: // Big: Sóng xung kích địa chấn AoE rộng
                spawnVfx(9, tx, ty - 16, 0xFFE068);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_EARTH);
                damageEnemiesInRadius(-1, tx, ty, 74, (skDmg * 120) / 100, false);
                break;
            case 7: // Rab: Hồi máu theo giây cả đội
                teamHotT = 300;
                healLivingSquadPct(16);
                spawnVfx(4, leaderX, leaderY - 14, 0x58FF98);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_HEAL);
                break;
            case 8: // Spidy: Lưới nhện (Làm chậm diện rộng)
                pendingHitFx = DataStore.FX_FREEZE;
                spawnVfx(6, tx, ty - 14, 0xA8F0FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_ICE);
                damageEnemiesInRadius(-1, tx, ty, 70, skDmg, false);
                pendingHitFx = 0;
                break;
            case 9: // Brave: Pháo mạnh + Choáng
                pendingHitFx = DataStore.FX_STUN;
                spawnVfx(8, tx, ty - 16, 0xFF9838);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_FIRE);
                damageEnemyTarget(-1, targetCode, (skDmg * 135) / 100, true);
                pendingHitFx = 0;
                break;
            case 10: // Digger: Địa chấn + Giáp đội
                teamDefT = 300;
                spawnVfx(9, tx, ty - 14, 0xE8B848);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_EARTH);
                damageEnemiesInRadius(-1, tx, ty, 64, skDmg, false);
                break;
            case 11: // Jag: Chảy máu toàn vùng
                pendingHitFx = DataStore.FX_BLEED;
                spawnVfx(7, tx, ty - 14, 0xFF4050);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_DARK);
                damageEnemiesInRadius(-1, tx, ty, 68, skDmg, false);
                pendingHitFx = 0;
                break;
            case 12: // Arctic Wing: Đóng băng toàn vùng!
                pendingHitFx = DataStore.FX_FREEZE;
                spawnVfx(6, tx, ty - 14, 0x80F0FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_ICE);
                damageEnemiesInRadius(-1, tx, ty, 72, skDmg, false);
                pendingHitFx = 0;
                break;
            case 13: // Grilled: Thiêu đốt toàn vùng!
                pendingHitFx = DataStore.FX_BURN;
                spawnVfx(3, tx, ty - 16, 0xFF5820);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_FIRE);
                damageEnemiesInRadius(-1, tx, ty, 72, skDmg, false);
                pendingHitFx = 0;
                break;
            default: // 14 Thunder Lion: Giật sét + Choáng toàn vùng!
                pendingHitFx = DataStore.FX_STUN;
                spawnVfx(5, tx, ty - 16, 0x70E0FF);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_THUNDER);
                damageEnemiesInRadius(-1, tx, ty, 74, (skDmg * 125) / 100, true);
                pendingHitFx = 0;
                break;
        }
    }

    private void healLivingSquadPct(int pct) {
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim; s++) {
            if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                int h = (sqMaxHp[s] * pct) / 100;
                if (h < 25) h = 25;
                int before = sqHp[s];
                sqHp[s] += h;
                if (sqHp[s] > sqMaxHp[s]) sqHp[s] = sqMaxHp[s];
                if (playMode == MODE_PVP && rollSlot >= 0 && rollSlot < 6) pvpHeroHeal[rollSlot] += (sqHp[s] - before);
            }
        }
    }

    private void applySkillStatusEffect(int slot, int hIdx, int fx) {
        switch (fx) {
            case DataStore.FX_TAUNT:
                sqTauntT[slot] = 240;
                if (!DataStore.modNoCooldown) spawnFloat(sqX[slot], sqY[slot] - 54, "KHIÊU KHÍCH", PixFont.COL_RED);
                break;
            case DataStore.FX_TEAM_DEF:
                teamDefT = 360;
                if (!DataStore.modNoCooldown) spawnFloat(leaderX, leaderY - 54, "GIÁP +30%", PixFont.COL_BLUE);
                break;
            case DataStore.FX_TEAM_ATK:
                teamAtkT = 360;
                if (!DataStore.modNoCooldown) spawnFloat(leaderX, leaderY - 54, "CÔNG +25%", PixFont.COL_GOLD);
                break;
            case DataStore.FX_TEAM_HOT:
                teamHotT = 300;
                if (!DataStore.modNoCooldown) spawnFloat(leaderX, leaderY - 54, "HỒI MÁU", PixFont.COL_GREEN);
                break;
            case DataStore.FX_LIFESTEAL:
                sqLifeT[slot] = 360;
                if (!DataStore.modNoCooldown) spawnFloat(sqX[slot], sqY[slot] - 54, "HÚT MÁU", PixFont.COL_RED);
                break;
            case DataStore.FX_RAGE:
                sqRageT[slot] = 360;
                if (!DataStore.modNoCooldown) spawnFloat(sqX[slot], sqY[slot] - 54, "CUỒNG NỘ", PixFont.COL_GOLD);
                break;
            case DataStore.FX_SHIELD:
                grantTeamShield(30);
                spawnFloat(sqX[slot], sqY[slot] - 54, "KHIÊN CHẮN", PixFont.COL_BLUE);
                break;
            case DataStore.FX_CLEANSE:
                teamCleanseT = 240;
                healLivingSquadPct(18);
                if (!DataStore.modNoCooldown) spawnFloat(leaderX, leaderY - 54, "THANH TẨY", PixFont.COL_GREEN);
                break;
            case DataStore.FX_SUMMON: {
                int sAtk = (DataStore.getHeroAtk(hIdx) * 75) / 100;
                byte k = (hIdx == 48) ? (byte) 1 : ((hIdx == 35) ? (byte) 3 : (byte) 0);
                spawnSummonUnit(k, hIdx, sqX[slot] + 18, sqY[slot], sAtk, 420);
                if (hIdx == 48) {
                    spawnSummonUnit((byte) 1,hIdx,sqX[slot]-18,sqY[slot]+8,sAtk,420);
                    spawnSummonUnit((byte) 1,hIdx,sqX[slot],sqY[slot]-22,sAtk,420);
                }
                if (!DataStore.modNoCooldown) spawnFloat(sqX[slot], sqY[slot] - 54, "TRIỆU HỒI", PixFont.COL_PURPLE);
                break;
            }
            case DataStore.FX_REVIVE: {
                int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
                for (int i = 0; i < lim; i++) {
                    if (sqHeroIdx[i] >= 0 && sqHp[i] <= 0 && sqMaxHp[i] > 0) {
                        sqHp[i] = (sqMaxHp[i] * 55) / 100;
                        sqX[i] = leaderX + FORM_DX[i];
                        sqY[i] = leaderY + FORM_DY[i];
                        spawnFloat(sqX[i], sqY[i] - 52, "TÁI SINH!", PixFont.COL_GOLD);
                        break; // hồi sinh 1 đồng đội (55% máu) chuẩn Kitsune Mako Android gốc!
                    }
                }
                break;
            }
        }
    }

    private void tickStatusEffects(int lim) {
        if (teamDefT > 0) teamDefT--;
        if (teamAtkT > 0) teamAtkT--;
        if (teamCleanseT > 0) teamCleanseT--;
        if (teamCritBuffT > 0) teamCritBuffT--;
        if (bossCurseT > 0) bossCurseT--;
        if (bossStunCdT > 0) bossStunCdT--;
        if (bossFreezeT > 0) bossFreezeT--;
        if (bossDotT > 0 && bossAlive) {
            bossDotT--;
            if ((bossDotT % 30) == 0 && bossDotDmg > 0) {
                int d = bossDotDmg;
                bossHp -= d;
                bossHitFlash = 2;
                if (playMode == MODE_WORLDBOSS) {
                    raidTotalDmg += d;
                    int rec = raidTotalDmg > DataStore.MAX_RESOURCE ? DataStore.MAX_RESOURCE : (int) raidTotalDmg;
                    if ((DataStore.activeWorldBoss & 1) == 0) {
                        if (rec > DataStore.bestWorldBossDmg) DataStore.bestWorldBossDmg = rec;
                    } else {
                        if (rec > DataStore.bestWorldBoss2Dmg) DataStore.bestWorldBoss2Dmg = rec;
                    }
                }
                int dc = (bossDotKind == 1) ? PixFont.COL_GOLD : ((bossDotKind == 2) ? PixFont.COL_GREEN : PixFont.COL_RED);
                spawnFloat(bossX, bossY - 56, PixFont.fmtNum(d), dc);
                if (bossHp <= 0) onBossDefeated();
            }
            if (bossDotT == 0) bossDotKind = 0;
        }
        if (teamHotT > 0) {
            teamHotT--;
            if (teamHotT % 30 == 0) {
                for (int s = 0; s < lim; s++) {
                    if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                        int heal = sqMaxHp[s] / 25; // 4% máu tối đa mỗi 0.5 giây, ~40% trong 5 giây
                        if (heal < 1) heal = 1;
                        int before = sqHp[s];
                        sqHp[s] += heal;
                        if (sqHp[s] > sqMaxHp[s]) sqHp[s] = sqMaxHp[s];
                        if (playMode == MODE_PVP) pvpHeroHeal[s] += (sqHp[s] - before);
                    }
                }
            }
        }
        for (int s = 0; s < 6; s++) {
            if (sqTauntT[s] > 0) sqTauntT[s]--;
            if (sqLifeT[s] > 0) sqLifeT[s]--;
            if (sqRageT[s] > 0) sqRageT[s]--;
        }
        for (int i = 0; i < MAX_MOBS; i++) {
            if (mobCurseT[i] > 0) mobCurseT[i]--;
            if (mobFreezeT[i] > 0) mobFreezeT[i]--;
            if (mobDotT[i] > 0 && mobAlive[i]) {
                mobDotT[i]--;
                if ((mobDotT[i] % 30) == 0 && mobDotDmg[i] > 0) {
                    int d = mobDotDmg[i];
                    mobHp[i] -= d;
                    mobHitFlash[i] = 2;
                    int dc = (mobDotKind[i] == 1) ? PixFont.COL_GOLD : ((mobDotKind[i] == 2) ? PixFont.COL_GREEN : PixFont.COL_RED);
                    spawnFloat(mobX[i], mobY[i] - 32, PixFont.fmtNum(d), dc);
                    if (mobHp[i] <= 0) onMobDefeated(i);
                }
                if (mobDotT[i] == 0) mobDotKind[i] = 0;
            }
        }
    }

    /** Áp hiệu ứng lên mục tiêu vừa trúng đòn; trả về sát thương sau Nguyền / Kết liễu. */
    private int applyHitFx(int code, int dmg) {
        boolean boss = (code == 999);
        int hp = boss ? bossHp : mobHp[code];
        int mx = boss ? bossMaxHp : mobMaxHp[code];
        if ((boss ? bossCurseT : mobCurseT[code]) > 0) dmg += (dmg * 3) / 10;
        switch (pendingHitFx) {
            case DataStore.FX_EXECUTE:
                if (mx > 0 && (long) hp * 100 < (long) mx * 35) {
                    dmg = (dmg * 5) / 2;
                    spawnFloat(boss ? bossX : mobX[code], (boss ? bossY - 66 : mobY[code] - 42), "KẾT LIỄU", PixFont.COL_RED);
                }
                break;
            case DataStore.FX_CURSE:
                if (boss) bossCurseT = 300; else mobCurseT[code] = 300;
                break;
            case DataStore.FX_STUN:
                if (boss) { if (bossStunCdT <= 0) { bossStunT = 45; bossStunCdT = 240; } }   // trùm: choáng 0.75s, miễn 4s
                else mobStunT[code] = 90;
                break;
            case DataStore.FX_FREEZE:
                if (boss) bossFreezeT = 150; else mobFreezeT[code] = 210;
                break;
            case DataStore.FX_BURN:
            case DataStore.FX_POISON:
            case DataStore.FX_BLEED: {
                byte dk = (byte) (pendingHitFx == DataStore.FX_BURN ? 1 : (pendingHitFx == DataStore.FX_POISON ? 2 : 3));
                int tickD = dmg / 6;
                if (tickD < 8) tickD = 8;
                if (boss) { bossDotT = 240; bossDotDmg = tickD; bossDotKind = dk; }
                else { mobDotT[code] = 240; mobDotDmg[code] = tickD; mobDotKind[code] = dk; }
                break;
            }
        }
        return dmg;
    }

    // Mỗi tướng giữ hai dải riêng. Chỉ nạp hình cho đội đang chơi.
    private final Image[] spells = new Image[6];
    private final int[] spellOwner = {-1,-1,-1,-1,-1,-1};
    private final int[] waveCount = new int[6], waveTimer = new int[6], waveSkill = new int[6];
    private final int[] wavePower = new int[6], waveX = new int[6], waveY = new int[6];
    private final int[] waveTarget = new int[6], waveFx = new int[6];
    private final int[] streak = new int[6];
    private int skillRequested, skillShown, lostVfx;
    private final int[] sig = new int[MAX_VFX], startX = new int[MAX_VFX], startY = new int[MAX_VFX];
    private final Image[] sigSheet = new Image[MAX_VFX];

    private void prepareSpells(int slot, int h) {
        if (spellOwner[slot] == h) return;
        spells[slot] = null;
        spellOwner[slot] = -1;
        if (h < 0) return;
        try {
            spells[slot] = Image.createImage("/land/s" + h + ".png");
            spellOwner[slot] = h;
        } catch (java.io.IOException ex) { ex.printStackTrace(); }
    }

    private void signatureFx(int id, int slot, int x, int y) {
        skillRequested++;
        prepareSpells(slot,id >> 1);
        int at = -1;
        for (int i = 0; i < MAX_VFX; i++) {
            if (vfxLife[i] <= 0) { at = i; break; }
        }
        if (at < 0) { lostVfx++; return; }
        int h = id >> 1;
        int life = (id & 1) == 1 ? 28 : 22;
        sig[at] = id + 1;
        sigSheet[at] = spells[slot];
        if (sigSheet[at] != null) skillShown++;
        vfxLife[at] = vfxMaxLife[at] = life;
        // Từng đòn chạm một hướng khác trên thân trùm, vẫn nối với chính người ra chiêu.
        if (target[slot] == 999 && bossAlive && approxDist(x,y+17,bossX,bossY) <= 18) {
            x = bossX + RING_X[slot]*29/100;
            y = bossY - 30 + RING_Y[slot]*35/100;
        }
        vfxX[at] = x;
        vfxY[at] = y;
        startX[at] = sqX[slot];
        startY[at] = sqY[slot] - 17;
        vfxStripId[at] = (id & 1) == 0 ? DataStore.heroSk1Vfx[h] : DataStore.heroSk2Vfx[h];
    }

    private void drawSpell(Graphics g,int i,int cx,int cy) {
        int age = vfxMaxLife[i] - vfxLife[i], f = age * 8 / vfxMaxLife[i];
        int id = sig[i]-1;
        int sx = startX[i]-cx, sy = startY[i]-cy;
        int x = vfxX[i]-cx, y = vfxY[i]-cy;
        int dx = x-sx, dy = y-sy;
        if (f < 3 && dx*dx+dy*dy > 900) {
            int px = sx + dx*(f+1)/3, py = sy + dy*(f+1)/3;
            int hue = DataStore.heroGroup[id>>1] == 1 ? 0xFFBE47 : DataStore.heroGroup[id>>1] == 2 ? 0x85DEFF : 0x93FF95;
            g.setColor(hue);
            g.drawLine(sx,sy+1,px,py+1);
            g.setColor(0xFFFFEA);
            g.drawLine(sx,sy,px,py);
            x = px; y = py;
        }
        if (x < -27 || x > 347 || y < -9 || y > 250) return;
        if (sigSheet[i] != null) {
            g.drawRegion(sigSheet[i], f*52,(id & 1)*52,52,52,dx<0 ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE,
                    x-26,y-26,Graphics.TOP | Graphics.LEFT);
        } else {
            Image fallback = DataStore.getVfxStrip(vfxStripId[i]);
            if (fallback != null) g.drawRegion(fallback,(f*6/8)*52,0,52,52,0,x-26,y-26,Graphics.TOP | Graphics.LEFT);
        }
    }

    private boolean healWeakest(int pct,int slot) {
        int low = 100, who = -1;
        for (int s=0;s<6;s++) {
            if (sqHp[s] <= 0 || sqMaxHp[s] <= 0 || sqHeroIdx[s] < 0) continue;
            int ratio = (int)((long)sqHp[s]*100 / sqMaxHp[s]);
            if (ratio < low) { low = ratio; who = s; }
        }
        if (who < 0) return false;
        int before = sqHp[who];
        int hp = sqHp[who] + sqMaxHp[who]*pct/100;
        sqHp[who] = hp > sqMaxHp[who] ? sqMaxHp[who] : hp;
        if (playMode == MODE_PVP && slot >= 0 && slot < 6) pvpHeroHeal[slot] += (sqHp[who] - before);
        spawnVfx(4,sqX[who],sqY[who]-12,0x63FF9A);
        return true;
    }

    private void encourage(int slot,int friends) {
        teamHasteTicks = 300;
        int used = 1 << slot;
        haste[slot] = 300;
        while (friends-- > 0) {
            int near = -1, dist = 9999;
            for (int s=0;s<6;s++) {
                if ((used & (1 << s)) != 0 || sqHp[s] <= 0 || sqHeroIdx[s] < 0) continue;
                int d = approxDist(sqX[s],sqY[s],sqX[slot],sqY[slot]);
                if (d < dist) { near = s; dist = d; }
            }
            if (near < 0) break;
            used |= 1 << near;
            haste[near] = 300;
            spawnVfx(10,sqX[near],sqY[near]-22,0xFFDA56);
        }
    }

    private void burst(int s,int id,int targetCode,int x,int y,int power,int repeats,int status) {
        waveX[s] = x;
        waveY[s] = y;
        wavePower[s] = power;
        waveCount[s] = repeats;
        waveSkill[s] = id;
        waveTarget[s] = targetCode;
        waveFx[s] = status;
        waveTimer[s] = id == 90 ? 2 : 8;
    }

    private void updateWaves() {
        for (int s=0;s<6;s++) {
            if (waveCount[s] <= 0 || --waveTimer[s] > 0) continue;
            int id = waveSkill[s], code = waveTarget[s], x = waveX[s], y = waveY[s];
            waveTimer[s] = id == 90 ? 2 : 8;
            waveCount[s]--;
            if (id == 90 || id == 20 || id == 30 || id == 66 || id == 54 || id == 84) {
                if (!aliveTarget(code) || id == 90) code = findNearestEnemyForHero(x,y,160);
                if (code < 0) continue;
                x = targetX(code); y = targetY(code);
            }
            int offset = waveCount[s] % 2 == 0 ? -10 : 10;
            signatureFx(id,s,x + offset,y-16);
            pendingHitFx = waveFx[s];
            damageEnemiesInRadius(s,x,y, id == 29 || id == 81 || id == 87 ? 70 : 42,wavePower[s],false);
            pendingHitFx = 0;
        }
    }

    private void strikeLine(int slot,int tx,int ty,int dmg,boolean crit,int halfWidth) {
        int x=sqX[slot], y=sqY[slot], dx=tx-x, dy=ty-y;
        int len=approxDist(x,y,tx,ty);
        if (len < 2) { damageEnemiesInRadius(slot,tx,ty,halfWidth,dmg,crit); return; }
        for (int i=0;i<=MAX_MOBS;i++) {
            int code=i==MAX_MOBS ? 999 : i;
            if (!aliveTarget(code)) continue;
            int a=targetX(code)-x,b=targetY(code)-y;
            int cross=a*dy-b*dx;
            if (a*dx+b*dy < 0 || cross > halfWidth*len || cross < -halfWidth*len ||
                    approxDist(x,y,x+a,y+b)>176) continue;
            damageEnemyTarget(slot,code,dmg,crit);
        }
    }

    private void forkHits(int slot,int id,int first,int n,int dmg,boolean crit) {
        int hit=0, x=sqX[slot],y=sqY[slot];
        for (int j=0;j<n;j++) {
            int best=-1,dist=183;
            for (int i=0;i<=MAX_MOBS;i++) {
                if ((hit & (1<<i))!=0) continue;
                int code=i==MAX_MOBS?999:i;
                if (!aliveTarget(code)) continue;
                int d=approxDist(x,y,targetX(code),targetY(code));
                if (code==first) d=0;
                if (d < dist) {best=i;dist=d;}
            }
            if (best < 0) return;
            hit |= 1<<best;
            int code=best==MAX_MOBS?999:best;
            if (j>0) signatureFx(id,slot,targetX(code),targetY(code)-16);
            damageEnemyTarget(slot,code,dmg,crit);
        }
    }

    private void castSkillBehaviour(int slot,int hIdx,boolean isSkill2,int skFx,int targetCode,int tx,int ty,int vfxId) {
        int id = hIdx*2 + (isSkill2 ? 1 : 0);
        int x = sqX[slot], y = sqY[slot];
        int scale = (isSkill2 ? 285 : 225) + DataStore.getHeroSkillPowerBonusPct(hIdx);
        int dmg = computeRollDamage(hIdx,scale,id == 31 || id == 104,tmpCrit);
        boolean crit = tmpCrit[0];
        int sfx = SKILL_AUDIO[vfxId];
        midlet.playSfx(sfx);
        if (skillShoutCd <= 0) {
            skillLabel = isSkill2 ? DataStore.heroSkill2Name[hIdx] : DataStore.heroSkill1Name[hIdx];
            skillShoutCd = 39;
        }
        boolean self = skFx == DataStore.FX_TEAM_ATK || skFx == DataStore.FX_TEAM_HOT ||
            skFx == DataStore.FX_REVIVE || skFx == DataStore.FX_TEAM_DEF || id == 47 || id == 35 ||
            id == 77 || id == 96 || id == 109 || id == 15 || id == 10;
        signatureFx(id,slot,self ? x : tx,(self ? y : ty)-17);
        if (id == 1 || id == 33 || id == 89 || id == 99) { encourage(slot,id==99?2:3); return; }
        switch (id) {
            case 2: case 6: return; // Gỗ và khoáng kích hoạt khi thu thập.
            case 4: case 10: healWeakest(32,slot); return;
            case 5: case 32: case 43: healLivingSquadPct(19); return;
            case 15: teamCritBuffT=300; return;
            case 22: healWeakest(23,slot); break;
            case 23: case 47: case 75: case 77: case 96: case 109: return;
            case 25: sqTauntT[slot]=210; break;
            case 35: grantTeamShield(14); return;
            case 42: healWeakest(35,slot); return;
            case 45: healLivingSquadPct(12); break;
            case 8: case 36: forkHits(slot,id,targetCode,2,dmg,crit);return;
            case 38: case 60: case 69: forkHits(slot,id,targetCode,3,dmg,crit);return;
            case 94: forkHits(slot,id,targetCode,5,dmg,crit);return;
            case 16: case 40: case 79: case 82:
                strikeLine(slot,tx,ty,dmg,crit,56);return;
            case 18: case 28: case 46: case 48: case 68: case 74: case 100: case 104:
                strikeLine(slot,tx,ty,dmg,crit,22);return;
            case 20: case 30: case 50: case 54: case 66: case 84: case 90: {
                int n=id==90?10:id==30?4:id==84?2:3;
                dmg=dmg*2/n;
                burst(slot,id,targetCode,tx,ty,dmg,n-1,skFx);
                break;
            }
            case 29: case 59: case 81: case 87:
                burst(slot,id,targetCode,tx,ty,dmg/2,2,DataStore.FX_FREEZE);
                dmg/=2;
                break;
            case 72: case 73:
                burst(slot,id,targetCode,x,y,dmg/2,1,skFx);
                strikeLine(slot,tx,ty,dmg,crit,30);return;
            case 78: case 95: case 101:
                burst(slot,id,targetCode,tx,ty,dmg,1,skFx);return;
            case 97: pendingHitFx=DataStore.FX_STUN; break;
            case 98: burst(slot,id,targetCode,tx,ty,dmg/2,1,skFx);break;
            case 102:
                pendingHitFx=DataStore.FX_POISON;
                damageEnemiesInRadius(slot,tx,ty,58,dmg/4,false);
                pendingHitFx=DataStore.FX_STUN;break;
            case 105:
                if (++streak[slot] >= 3) { streak[slot]=0;dmg*=2; }
                break;
            case 108: grantTeamShield(20);break;
            case 0: case 3: case 12: case 31: case 34: case 86:
                damageEnemyTarget(slot,targetCode,dmg,crit);return;
        }
        int rad = isSkill2 ? 73 : 51;
        if (id==13 || id==19 || id==41 || id==67 || id==85 || id==92 || id==111) {
            tx=x;ty=y;rad=104;
        }
        damageEnemiesInRadius(slot,tx,ty,rad,dmg,crit);
    }

    private static final int[] SKILL_AUDIO = {9,20,10,11,19,12,16,17,13,18,19,17,17};
    private String skillLabel;


    private void damageEnemiesInRadius(int attackerSlot, int cx, int cy, int rad, int dmg, boolean crit) {
        if (bossAlive && approxDist(cx, cy, bossX, bossY) <= rad + 18) damageEnemyTarget(attackerSlot, 999, dmg, crit);
        for (int i = 0; i < MAX_MOBS; i++) {
            if (mobAlive[i] && approxDist(cx, cy, mobX[i], mobY[i]) <= rad) damageEnemyTarget(attackerSlot, i, dmg, crit);
        }
    }

    private void damageEnemyTarget(int attackerSlot, int code, int dmg, boolean crit) {
        if (!aliveTarget(code)) return;
        if (playMode == MODE_WORLD && DataStore.currentZone > 0 &&
                DataStore.zoneInnerFogCleared[DataStore.currentZone] == 0 && targetX(code) > 523) return;
        dmg = applyHitFx(code, dmg);
        // Hút máu từ Cuồng sát / Bầy quỷ dơi (30% sát thương, tối đa 15% máu mỗi đòn)
        if (attackerSlot >= 0 && attackerSlot < 6 && sqLifeT[attackerSlot] > 0 && sqHp[attackerSlot] > 0) {
            long lh = ((long) dmg * 3) / 10;
            int cap = sqMaxHp[attackerSlot] * 15 / 100;
            int heal = (int) (lh > cap ? cap : lh);
            int before = sqHp[attackerSlot];
            sqHp[attackerSlot] += heal;
            if (sqHp[attackerSlot] > sqMaxHp[attackerSlot]) sqHp[attackerSlot] = sqMaxHp[attackerSlot];
            if (playMode == MODE_PVP) pvpHeroHeal[attackerSlot] += (sqHp[attackerSlot] - before);
        }
        // Hút máu từ dòng phụ Trang bị, Nội tại Pet & Ô Buff Hút máu PvP (+10%)!
        int lsPct = DataStore.getSquadLifestealPct();
        if (playMode == MODE_PVP && attackerSlot >= 0 && attackerSlot < 6 && DataStore.getPvpSlotBuff(attackerSlot) == 3) {
            lsPct += 10;
        }
        if (lsPct > 0 && attackerSlot >= 0 && attackerSlot < 6 && sqHp[attackerSlot] > 0) {
            long lh = ((long) dmg * lsPct) / 200L;
            int heal = lh > sqMaxHp[attackerSlot] ? sqMaxHp[attackerSlot] : (int) lh;
            if (heal > 0) {
                int before = sqHp[attackerSlot];
                sqHp[attackerSlot] += heal;
                if (sqHp[attackerSlot] > sqMaxHp[attackerSlot]) sqHp[attackerSlot] = sqMaxHp[attackerSlot];
                if (playMode == MODE_PVP) pvpHeroHeal[attackerSlot] += (sqHp[attackerSlot] - before);
            }
        }
        if (playMode == MODE_PVP) {
            pvpMatchDmg += dmg;
            if (attackerSlot >= 0 && attackerSlot < 6) pvpHeroDmg[attackerSlot] += dmg;
        }

        if (code == 999) {
            if (!bossAlive) return;
            if (playMode == MODE_TUTORIAL) {
                triggerTutorialLuciferClimax();
                return;
            }
            bossHp -= dmg;
            bossHitFlash = 4;
            if (playMode == MODE_WORLDBOSS) {
                raidTotalDmg += dmg;
                int rec = raidTotalDmg > DataStore.MAX_RESOURCE ? DataStore.MAX_RESOURCE : (int) raidTotalDmg;
                if ((DataStore.activeWorldBoss & 1) == 0) {
                    if (rec > DataStore.bestWorldBossDmg) DataStore.bestWorldBossDmg = rec;
                } else {
                    if (rec > DataStore.bestWorldBoss2Dmg) DataStore.bestWorldBoss2Dmg = rec;
                }
            }
            if (playMode == MODE_GOLDEN) {
                spawnDrop(0, 160 + DataStore.playerLv * 28, bossX + ((rng.nextInt() & 31) - 16), bossY + ((rng.nextInt() & 15) - 8));
            }
            bossTextDamage = DataStore.clampAdd(bossTextDamage,dmg);
            bossTextCrit |= crit;
            if (bossTextTicks == 0) bossTextTicks = 10;
            if (bossHp <= 0) onBossDefeated();
        } else if (code >= 0 && code < MAX_MOBS && mobAlive[code]) {
            mobHp[code] -= dmg;
            mobHitFlash[code] = 4;
            spawnFloat(mobX[code], mobY[code] - 28, (crit ? "★" : "") + PixFont.fmtNum(dmg), crit ? PixFont.COL_GOLD : PixFont.COL_WHITE);
            if (mobHp[code] <= 0) onMobDefeated(code);
        }
    }

    private void onMobDefeated(int idx) {
        mobAlive[idx] = false;
        mobHp[idx] = mobDotT[idx] = mobStunT[idx] = mobDotDmg[idx] = 0;
        mobDotKind[idx] = 0;
        mobRespawn[idx] = (playMode == MODE_WORLD) ? (elite[idx] ? 1620 : 540) : 0;
        if (playMode == MODE_WORLD) {
            int z = DataStore.currentZone;
            if (DataStore.zoneKills[z] < 100) DataStore.zoneKills[z]++;
            if (elite[idx]) DataStore.zoneElites[z] |= (byte)(idx < 12 ? 1 : 2);
        }
        spawnVfx(0, mobX[idx], mobY[idx] - 12, 0xFFFFFF);

        if (playMode == MODE_TUTORIAL) {
            spawnDrop(12, 1, mobX[idx], mobY[idx]);
            return;
        }

        DataStore.totalKills++;
        DataStore.addDailyProg(0, 1);
        DataStore.addWeeklyProg(0, 1);
        DataStore.bpExp += 4;
        comboCount++;
        comboTimer = 240;
        int comboBonusPct = (comboCount >= 3) ? (comboCount * 2 > 50 ? 50 : comboCount * 2) : 0;

        int baseExp = 14 + mobLevel[idx] * 3;
        if (elite[idx]) baseExp = baseExp * 5 / 2;
        boolean lvUp = DataStore.addPlayerExp((baseExp * (100 + comboBonusPct)) / 100);
        if (lvUp) {
            midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
            spawnVfx(10, leaderX, leaderY - 16, 0xFFE048);
            showToast("LÊN CẤP TÀI KHOẢN Lv." + DataStore.playerLv + "!", PixFont.COL_GOLD);
        }
        advanceQuest(QTYPE_KILL, 1);

        if (playMode != MODE_PVP) {
            int wBonus = 100 + (playMode == MODE_WORLD ? (DataStore.worldDifficultyLv - 1) * 25 : 0) + comboBonusPct;
            int mult = (DataStore.getResourceDropMultPct() * wBonus) / 100;
            int lv = mobLevel[idx];
            if (elite[idx]) mult *= 2;
            int goldDrop = ((15 + lv * 5) * mult) / 100;
            int luckyG = DataStore.getPetPassiveDropChancePct(DataStore.PPAS_GOLD);
            if (luckyG > 0) goldDrop += (goldDrop * luckyG) / 100;
            int meatDrop = ((4 + lv * 2) * mult) / 100;
            int braveM = DataStore.getPetPassiveDropChancePct(DataStore.PPAS_MEAT);
            if (braveM > 0 && ((rng.nextInt() & 0x7FFFFFFF) % 100) < braveM) meatDrop *= 2;
            spawnDrop(0, goldDrop, mobX[idx] - 6, mobY[idx]);
            spawnDrop(2, meatDrop, mobX[idx] + 6, mobY[idx]);
            int rRoll = (rng.nextInt() & 0x7FFFFFFF) % 100;
            if (elite[idx]) {
                int chance = DataStore.zoneWorld[DataStore.currentZone] == 1 ? 40 : 60;
                if (rRoll < chance) spawnDrop(rRoll < 4 ? 104 : rRoll < 15 ? 103 : 102, 1, mobX[idx], mobY[idx]-6);
                else spawnDrop(11, 1 + lv / 15, mobX[idx], mobY[idx]-6);
            } else if (rRoll < 18) {
                // 18% Rơi Rương Trang Bị thật xuống đất!
                int eqRar = (rRoll < 2) ? 3 : ((rRoll < 6) ? 2 : ((rRoll < 12) ? 1 : 0));
                spawnDrop(100 + eqRar, 1, mobX[idx], mobY[idx] - 6);
            } else if (rRoll < 34) {
                spawnDrop(1, 10 + lv, mobX[idx], mobY[idx] - 6);
            }
        }
    }

    private void flushBossText() {
        if (bossTextDamage > 0) {
            spawnFloat(bossX, bossY - 62, (bossTextCrit ? "★" : "") + PixFont.fmtNum(bossTextDamage),
                    bossTextCrit ? PixFont.COL_GOLD : PixFont.COL_WHITE);
        }
        bossTextDamage = bossTextTicks = 0;
        bossTextCrit = false;
    }

    private void onBossDefeated() {
        if (playMode == MODE_WORLDBOSS) {
            // Một trận chỉ trao một phần thưởng khi kết thúc. Giữ trùm tại chỗ.
            bossHp = bossMaxHp;
            bossHitFlash = 4;
            return;
        }
        flushBossText();
        bossAlive = false;
        bossHp = 0;
        spawnVfx(3,  bossX, bossY - 22, 0xFFE048);
        spawnVfx(10, bossX, bossY - 14, 0xFF5838);
        triggerScreenShake(14);
        midlet.playSfx(GuardianWarMIDlet.SFX_BOSS_ROAR);

        DataStore.totalKills++;
        DataStore.addDailyProg(0, 1);
        DataStore.addWeeklyProg(0, 1);
        DataStore.addWeeklyProg(1, 1);
        DataStore.bpExp += 35;
        if (DataStore.addPlayerExp(90 + (DataStore.zoneRecLv[DataStore.currentZone] & 0xFF) * 12)) {
            midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
        }
        advanceQuest(QTYPE_BOSS, 1);

        // Đại Boss luôn rơi 100% Trang Bị Phẩm Chất Cao (Sử thi / Huyền thoại / Thần thoại) + Đá Cường Hóa!
        int bossRar = (DataStore.worldDifficultyLv >= 4 || playMode != MODE_WORLD) ? (((rng.nextInt() & 3) == 0) ? 4 : 3) : (((rng.nextInt() & 1) == 0) ? 3 : 2);
        spawnDrop(100 + bossRar, 1, bossX, bossY - 4);

        if (playMode == MODE_WORLD) {
            int z = DataStore.currentZone;
            bossRespawn = 1200;
            boolean firstClear = (DataStore.zoneBossCleared[z] == 0);
            DataStore.zoneBossCleared[z] = 1;
            checkQuestAutoCompletion();
            int lv = DataStore.zoneRecLv[z] & 0xFF;
            int mult = DataStore.getResourceDropMultPct();
            spawnDrop(0, ((260 + lv * 70) * mult) / 100, bossX - 16, bossY);
            spawnDrop(2, ((65 + lv * 22) * mult) / 100, bossX + 16, bossY);
            spawnDrop(1, firstClear ? (160 + lv * 10) : 55, bossX, bossY - 14);
            spawnDrop(5, 1, bossX - 10, bossY + 10);
            DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 4 + lv / 6);
            if (lv >= 16) spawnDrop(11, 6 + lv / 4, bossX + 10, bossY + 10);
            showToast("Đã diệt " + DataStore.bossName[bossIdx] + "!", PixFont.COL_GOLD);
        }
    }

    // =========================================================================
    // XÂY DỰNG CÔNG TRÌNH LÀNG CAERLEON, ĐỐN GỖ, ĐÀO ĐÁ, MỞ SƯƠNG MÙ & GIẢI CỨU
    // =========================================================================
    private void updatePassiveCampHeal() {
        int bonus = 6 - (DataStore.stBranch2Lv[5] & 0xFF) / 3;
        if (bonus < 3) bonus = 3;
        for (int b = 0; b < bldgCount; b++) {
            if (bldgAction[b] == -1 && approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 66) {
                if ((tickCount & 15) == 0) {
                    int maxS = DataStore.maxSquadSlots();
                    for (int s = 0; s < maxS; s++) {
                        if (sqHeroIdx[s] >= 0 && sqHp[s] < sqMaxHp[s]) {
                            boolean wasDead = (sqHp[s] <= 0);
                            sqHp[s] += (sqMaxHp[s] / bonus) + 20;
                            if (sqHp[s] > sqMaxHp[s]) sqHp[s] = sqMaxHp[s];
                            if (wasDead) { sqX[s] = leaderX + FORM_DX[s]; sqY[s] = leaderY + FORM_DY[s]; }
                        }
                    }
                }
            }
        }
    }

    private void updateGatheringAndTownBuilding60Hz() {
        updatePassiveCampHeal();
        int z = DataStore.currentZone;

        // 1. LỘ TRÌNH XÂY DỰNG CÔNG TRÌNH TẠI LÀNG CAERLEON (WorldBuildingConfig)!
        if (DataStore.isTownZone(z)) {
            for (int b = 0; b < bldgCount; b++) {
                int rmSlot = bldgRoadmapSlot[b];
                if (rmSlot >= 4 && rmSlot < 8 && (rmSlot == 4 || DataStore.townBldgBuilt[4] != 0) && DataStore.townBldgBuilt[rmSlot] == 0) {
                    if (approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 58) {
                        int req = DataStore.TOWN_BLDG_WOOD_REQ[rmSlot];
                        int need = req - DataStore.townBldgWoodFed[rmSlot];
                        if (need > 0 && DataStore.wood > 0 && (tickCount % 6 == 0)) {
                            int step = (need > 3 && DataStore.wood >= 3) ? 3 : 1;
                            DataStore.wood -= step;
                            DataStore.townBldgWoodFed[rmSlot] += (short) step;
                            need -= step;
                            spawnVfx(9, bldgX[b], bldgY[b] - 18, 0xFFE068);
                        }
                        if (need <= 0) {
                            DataStore.townBldgBuilt[rmSlot] = 1;
                            DataStore.totalBuilds++;
                            spawnVfx(9,  bldgX[b], bldgY[b] - 20, 0xFFE468);
                            spawnVfx(10, bldgX[b], bldgY[b] - 28, 0x58FF98);
                            triggerScreenShake(9);
                            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                            advanceQuest(QTYPE_BUILD, 1);
                            DataStore.saveGame();
                            showToast("Hoàn thành xây: " + bldgLabel[b] + "!", PixFont.COL_GOLD);
                        } else if (DataStore.wood == 0 && (tickCount % 60 == 0)) {
                            spawnFloat(bldgX[b], bldgY[b] - 54, "Cần " + need + " Gỗ", PixFont.COL_RED);
                        }
                    }
                }
            }
        }

        // 2. Xóa Sương mù Cầu sông giữa vùng
        if (!DataStore.isTownZone(z) && DataStore.zoneInnerFogCleared[z] == 0) {
            if (approxDist(leaderX, leaderY, 530, bridgeY) <= 58) {
                int req = getInnerFogBridgeWoodReq(z);
                int need = req - DataStore.zoneInnerWoodFed[z];
                if (need > 0 && DataStore.wood > 0 && (tickCount % 6 == 0)) {
                    int step = 4 + req / 12;
                    if (step > need) step = need;
                    if (step > DataStore.wood) step = DataStore.wood;
                    DataStore.wood -= step;
                    DataStore.zoneInnerWoodFed[z] += (short) step;
                    need -= step;
                    spawnVfx(10, 558, bridgeY - 5, 0xC868FF);
                }
                if (need <= 0) {
                    DataStore.zoneInnerFogCleared[z] = 1;
                    bridgeClearing = FOG_OPEN_TICKS;
                    spawnVfx(10, 558, bridgeY - 5, 0x58F8FF);
                    midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                    advanceQuest(QTYPE_FOG, 1);
                    DataStore.saveGame();
                    showToast("Đã giải phong ấn sương mù!", PixFont.COL_GOLD);
                } else if (DataStore.wood == 0 && (tickCount % 60 == 0)) {
                    spawnFloat(507, bridgeY - 32, "Không đủ Gỗ", PixFont.COL_RED);
                }
            }
        }

        // 3. Mở Cổng sang Vùng kế tiếp
        if (!DataStore.isTownZone(z) && z + 1 < DataStore.zoneCount && DataStore.zoneUnlocked[z + 1] == 0) {
            for (int b = 0; b < bldgCount; b++) {
                if (bldgAction[b] == -2 && approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 62) {
                    if (DataStore.zoneBossCleared[z] == 0) {
                        if (toastTicks == 0) showToast("Hạ trùm để mở cổng", PixFont.COL_GOLD);
                        break;
                    }
                    int needW = (DataStore.zoneFogWood[z + 1] & 0xFFFF) - DataStore.zoneWoodFed[z + 1];
                    if (needW > 0 && DataStore.wood > 0 && (tickCount % 5 == 0)) {
                        int step = 8 + (DataStore.zoneFogWood[z+1] & 65535) / 12;
                        if (step > needW) step = needW;
                        if (step > DataStore.wood) step = DataStore.wood;
                        DataStore.wood -= step;
                        DataStore.zoneWoodFed[z + 1] += (short) step;
                        needW -= step;
                    }
                    if (needW <= 0) {
                        DataStore.zoneUnlocked[z + 1] = 1;
                        exitClearing = FOG_OPEN_TICKS;
                        bldgSpr0[b] = 7;
                        bldgSpr1[b] = 7;
                        spawnVfx(10, bldgX[b], bldgY[b] - 14, 0x58F8FF);
                        midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                        advanceQuest(QTYPE_FOG, 1);
                        DataStore.saveGame();
                        showToast("Mở vùng mới: " + DataStore.zoneName[z + 1], PixFont.COL_GOLD);
                    }
                }
            }
        }

        // 4. Rương kho báu, Giải cứu Tướng trong lồng, Chặt cây & Đào mỏ
        for (int p = 0; p < propCount; p++) {
            if (propShake[p] > 0) propShake[p]--;
            if (propRespawn[p] > 0) {
                propRespawn[p]--;
                if (propRespawn[p] == 0) propHp[p] = propMaxHp[p];
                continue;
            }
            int kind = propKind[p];
            if (propMaxHp[p] <= 0 || kind == 13) continue;
            if (approxDist(leaderX, leaderY, propX[p], propY[p]) > 54) continue;

            if (kind == 12) {
                propKind[p] = 13;
                DataStore.zoneChestDone[z] = 1;
                checkQuestAutoCompletion();
                int lv = DataStore.zoneRecLv[z] & 0xFF;
                int cGold = 400 + lv * 100;
                int lPct = DataStore.getPetPassiveDropChancePct(DataStore.PPAS_GOLD);
                if (lPct > 0) cGold += (cGold * lPct) / 100;
                spawnDrop(0, cGold, propX[p] - 8, propY[p]);
                spawnDrop(1, 90 + lv * 10, propX[p] + 8, propY[p]);
                spawnDrop(102, 1, propX[p], propY[p] - 8); // Rương rơi Trang bị Sử thi+!
                midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
                showToast("Mở rương báu vật!", PixFont.COL_GOLD);
            } else if (kind == 14) {
                int reqMeat = DataStore.zoneRescueMeat[z] & 0xFFFF;
                if (DataStore.meat < reqMeat) {
                    if (tickCount % 60 == 0) spawnFloat(propX[p], propY[p] - 42, "Cần " + reqMeat + " Thịt", PixFont.COL_RED);
                    continue;
                }
                DataStore.meat -= reqMeat;
                int hIdx = propExtra[p];
                DataStore.zoneRescueDone[z] = 1;
                propRespawn[p] = 999999;
                if (hIdx >= 0 && hIdx < DataStore.heroCount) {
                    if (DataStore.heroLv[hIdx] == 0) {
                        DataStore.heroLv[hIdx] = 1;
                        DataStore.addHeroShards(hIdx, 10);
                        DataStore.addHeroToSquadIfRoom(hIdx);
                        syncSquadFromData();
                        healEntireSquad();
                    } else {
                        DataStore.addHeroShards(hIdx, 35);
                    }
                    spawnVfx(10, propX[p], propY[p] - 14, 0xFFE048);
                    midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                    advanceQuest(QTYPE_RESCUE, 1);
                    DataStore.saveGame();
                    showToast("Giải cứu: " + DataStore.heroName[hIdx], PixFont.COL_GOLD);
                }
            } else if ((kind <= 5 || kind == 7 || kind == 8) && findNearestEnemyForHero(leaderX, leaderY, 85) == -1) {
                chopAnimTick = 14;
                int interval = DataStore.modFastSpeed ? 9 : 18;
                if ((tickCount % interval) == 0) {
                    int baseChop = (10 + DataStore.maxSquadSlots() * 4) * DataStore.getGatherPowerBonusPct() / 100;
                    if (DataStore.isInSquad(kind <= 5 ? 1 : 3)) baseChop += baseChop / 2;
                    propHp[p] -= baseChop;
                    propShake[p] = 7;
                    midlet.playSfx(GuardianWarMIDlet.SFX_HIT);
                    boolean isWood = (kind <= 5);
                    if (propHp[p] <= 0) {
                        propRespawn[p] = 600;
                        int mult = DataStore.getResourceDropMultPct();
                        int amt = ((isWood ? 6 : 4) * mult) / 100;
                        int petDup = DataStore.getPetPassiveDropChancePct(isWood ? DataStore.PPAS_WOOD : DataStore.PPAS_CRYSTAL);
                        if (petDup > 0 && ((rng.nextInt() & 0x7FFFFFFF) % 100) < petDup) amt *= 2;
                        spawnDrop(isWood ? 3 : 4, amt, propX[p], propY[p]);
                        DataStore.totalChops++;
                        DataStore.addDailyProg(1, amt);
                        DataStore.addWeeklyProg(2, amt);
                        DataStore.bpExp += 5;
                        DataStore.addPlayerExp(6);
                        advanceQuest(QTYPE_CHOP, amt);
                    }
                }
            }
        }
    }

    private boolean canLeaveTown() {
        if (DataStore.townBldgBuilt[4] != 0) return true;
        if (toastTicks == 0) showToast("Xây Lò rèn trước", PixFont.COL_GOLD);
        return false;
    }

    private void checkAutoGateTransition(int dx, int dy) {
        int z = DataStore.currentZone;
        for (int b = 0; b < bldgCount; b++) {
            int act = bldgAction[b];
            if (act >= -1 || act <= -10) continue;
            if (approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 34) {
                if (act == -2 && exitClearing > 0 && DataStore.modAutoFarmMode==2 && heldDirs==0) continue;
                if (act == -2 && DataStore.modAutoFarmMode == 2 && heldDirs == 0 &&
                    (DataStore.zoneBossCleared[z] == 0 || DataStore.zoneElites[z] != 3 ||
                     DataStore.zoneChestDone[z] == 0 || DataStore.zoneRescueDone[z] == 0)) continue;
                if (act == -4 && dy < 0 && z + 1 < DataStore.zoneCount) {
                    if (!canLeaveTown()) return;
                    DataStore.zoneUnlocked[z + 1] = 1;
                    loadWorldZone(z + 1, 0);
                    return;
                } else if (act == -3 && dx < 0 && z > 0) {
                    loadWorldZone(z - 1, DataStore.isTownZone(z - 1) ? 1 : 2);
                    return;
                } else if (act == -2 && dx > 0 && z + 1 < DataStore.zoneCount && DataStore.zoneUnlocked[z + 1] != 0) {
                    loadWorldZone(z + 1, 0);
                    return;
                }
            }
        }
    }

    // =========================================================================
    // AI QUÁI VẬT 36x36 & ĐẠI BOSS 72x72 Ở 60 FPS
    // =========================================================================
    private void updateMonstersAndBoss60Hz() {
        int z = DataStore.currentZone;
        boolean blockEast = (playMode == MODE_WORLD && !DataStore.isTownZone(z) && DataStore.zoneInnerFogCleared[z] == 0);

        for (int i = 0; i < MAX_MOBS; i++) {
            if (mobHitFlash[i] > 0) mobHitFlash[i]--;
            if (!mobAlive[i]) {
                if (mobRespawn[i] > 0) {
                    mobRespawn[i]--;
                    if (mobRespawn[i] == 0 && playMode == MODE_WORLD) {
                        mobAlive[i] = true;
                        mobX[i] = mobHomeX[i];
                        mobY[i] = mobHomeY[i];
                        mobHp[i] = mobMaxHp[i];
                        mobAtkCd[i] = 32;
                        mobSkillCd[i] = 100;
                        mobHitFlash[i] = mobMoving[i] = mobAtkAnim[i] = 0;
                        mobStunT[i] = mobCurseT[i] = mobFreezeT[i] = 0;
                        mobDotT[i] = mobDotDmg[i] = mobDotKind[i] = 0;
                    }
                }
                continue;
            }
            if (mobAtkCd[i] > 0) mobAtkCd[i]--;
            if (mobAtkAnim[i] > 0) mobAtkAnim[i]--;
            if ((mobIsBotHero[i] || elite[i]) && mobSkillCd[i] > 0) mobSkillCd[i]--;
            mobMoving[i] = 0;
            if (mobStunT[i] > 0) { mobStunT[i]--; continue; }   // Choáng: đứng yên
            if (blockEast && mobX[i] > 550) continue;
            if (playMode == MODE_WORLD && approxDist(leaderX, leaderY, mobX[i], mobY[i]) > 340) continue;
            boolean chilled = (mobFreezeT[i] > 0);

            int aggro = (playMode == MODE_WORLD || playMode == MODE_TUTORIAL) ? 142 : (playMode == MODE_DEFENSE ? 115 : 460);
            int heroSlot = findEnemyTargetSlot(mobX[i], mobY[i], aggro);
            if (heroSlot >= 0) {
                int tx = sqX[heroSlot], ty = sqY[heroSlot];
                mobFaceLeft[i] = (tx < mobX[i]);
                boolean isRng = mobIsBotHero[i] ? (DataStore.heroIsRanged[mobType[i]] != 0) : (DataStore.enemyIsRanged[mobType[i]] != 0);
                int reach = isRng ? 80 : 28;
                if (approxDist(mobX[i], mobY[i], tx, ty) > reach) {
                    if (!chilled || (tickCount & 1) == 0) stepEntityTowards(mobX, mobY, i, tx, ty, 1);
                    mobMoving[i] = 1;
                } else if (elite[i] && mobSkillCd[i] <= 0) {
                    mobSkillCd[i] = 210;
                    mobAtkAnim[i] = 20;
                    spawnAoeCircle(tx, ty, 34, 57, mobAtk[i] * 2);
                } else if (mobIsBotHero[i] && mobSkillCd[i] <= 0) {
                    // Tướng địch trong Đấu trường PvP 6v6 & 4 Tháp Thử Thách tung Chiêu 1 thật kèm VFX + SFX!
                    int bh = mobType[i];
                    int bvfx = DataStore.heroSk1Vfx[bh] & 0xFF;
                    if (bvfx >= DataStore.VFX_STRIP_COUNT) bvfx = 0;
                    mobSkillCd[i] = chilled ? 340 : 220;
                    mobAtkCd[i] = 52;
                    mobAtkAnim[i] = 20;
                    spawnVfx(bvfx, tx, ty - 16, 0xFF5848);
                    midlet.playSfx(GuardianWarMIDlet.SFX_SK_DARK);
                    if (bvfx == 4 || bvfx == 10) {
                        int healM = mobMaxHp[i] / 5;
                        for (int k = 0; k < MAX_MOBS; k++) {
                            if (mobAlive[k] && mobIsBotHero[k]) {
                                mobHp[k] += healM;
                                if (mobHp[k] > mobMaxHp[k]) mobHp[k] = mobMaxHp[k];
                            }
                        }
                    } else {
                        int sd = (mobAtk[i] * 165) / 100;
                        damageHeroSlot(heroSlot, sd);
                    }
                } else if (mobAtkCd[i] <= 0) {
                    int cd = isRng ? 72 : 58;
                    mobAtkCd[i] = chilled ? (cd + (cd >> 1)) : cd;
                    mobAtkAnim[i] = 16;
                    if (isRng) spawnProjectile(false, 4, mobX[i], mobY[i] - 12, tx, ty - 12, mobAtk[i], false);
                    else damageHeroSlot(heroSlot, mobAtk[i]);
                }
            } else if (playMode == MODE_DEFENSE && defenseTreeHp > 0) {
                // Chế độ Bảo vệ Caerleon: quái tiến đánh Cây Ước Nguyện (140, 260) nếu người chơi không chặn!
                mobFaceLeft[i] = (140 < mobX[i]);
                if (approxDist(mobX[i], mobY[i], 140, 260) > 46) {
                    if (!chilled || (tickCount & 1) == 0) stepEntityTowards(mobX, mobY, i, 140, 260, 1);
                    mobMoving[i] = 1;
                } else if (mobAtkCd[i] <= 0) {
                    mobAtkCd[i] = chilled ? 90 : 60;
                    mobAtkAnim[i] = 16;
                    if (!DataStore.modGodMode) {
                        defenseTreeHp -= mobAtk[i];
                        spawnFloat(140, 212, "-" + mobAtk[i], PixFont.COL_RED);
                        if (defenseTreeHp <= 0) {
                            defenseTreeHp = 0;
                            loadWorldZone(0, 0);
                            showToast("Cây Ước Nguyện đã gục ngã!", PixFont.COL_RED);
                            return;
                        }
                    }
                }
            } else if (playMode == MODE_WORLD && approxDist(mobX[i], mobY[i], mobHomeX[i], mobHomeY[i]) > 4) {
                stepEntityTowards(mobX, mobY, i, mobHomeX[i], mobHomeY[i], 1);
                mobMoving[i] = 1;
            }
        }

        if (bossHitFlash > 0) bossHitFlash--;
        if (!bossAlive) {
            if (bossRespawn > 0) {
                bossRespawn--;
                if (bossRespawn == 0 && playMode == MODE_WORLD) {
                    int bIdx = DataStore.zoneBossIdx[z];
                    int recLv = (DataStore.zoneRecLv[z] & 0xFF) + (DataStore.worldDifficultyLv - 1) * 4;
                    if (bIdx >= 0) spawnBoss(bIdx, lairX, lairY, recLv, DataStore.bossName[bIdx]);
                }
            }
            return;
        }
        if ((blockEast && bossX > 550) || playMode == MODE_TUTORIAL) return;

        if (bossAtkCd > 0) bossAtkCd--;
        if (bossAtkAnim > 0) bossAtkAnim--;
        bossMoving = 0;
        if (bossStunT > 0) { bossStunT--; return; }
        if (bossSkillCd > 0) bossSkillCd--;

        if (playMode == MODE_GOLDEN) {
            if ((tickCount & 31) == 0) {
                int rx = 180 + ((rng.nextInt() & 0x7FFFFFFF) % 240);
                int ry = 95 + ((rng.nextInt() & 0x7FFFFFFF) % 175);
                bossFaceLeft = (rx < bossX);
                if (rx > bossX) bossX += 10; else bossX -= 10;
                if (ry > bossY) bossY += 8; else bossY -= 8;
                bossMoving = 1;
            }
            return;
        }

        int hSlot = findEnemyTargetSlot(bossX, bossY, playMode == MODE_WORLD ? 200 : 480);
        boolean bossChilled = (bossFreezeT > 0);
        if (hSlot >= 0) {
            int tx = sqX[hSlot], ty = sqY[hSlot];
            bossFaceLeft = (tx < bossX);
            if (approxDist(bossX, bossY, tx, ty) > 62) {
                if (!bossChilled || (tickCount & 1) == 0) {
                    if (crossRiver(bossX, tx)) {
                        ty = bridgeY;
                        if (bossY < bridgeY - 30 || bossY > bridgeY + 30) tx = bossX;
                    }
                    if (tx > bossX + 1) bossX += 1; else if (tx < bossX - 1) bossX -= 1;
                    int ny = bossY + (ty > bossY ? 1 : ty < bossY ? -1 : 0);
                    if (walkable(bossX, ny)) bossY = ny;
                }
                bossMoving = 1;
            } else if (bossAtkCd <= 0) {
                bossAtkCd = bossChilled ? 92 : 62;
                bossAtkAnim = 20;
                damageHeroSlot(hSlot, bossAtk);
            }

            if (bossSkillCd <= 0) {
                bossSkillCd = 200;
                bossAtkAnim = 24;
                int style = DataStore.bossAoeStyle[bossIdx] & 3;
                if (bossIdx == 16) {
                    for (int i=0;i<3;i++) spawnAoeCircle(leaderX+48*(i-1),leaderY,33,48+22*i,bossAtk*2);
                    spawnVfx(10,bossX,bossY-32,0xFFEC84);
                } else if (bossIdx == 17) {
                    for (int i=0;i<5;i++) spawnAoeCircle(leaderX+(i-2)*38,leaderY+(i%2==0?21:-21),28,58+i*9,bossAtk*2);
                    spawnVfx(1,bossX,bossY-10,0xFFA845);
                } else if (bossIdx == 18) {
                    for (int i=-2;i<=2;i++) spawnProjectile(false,4,bossX,bossY-24,tx,ty-15+i*24,bossAtk,false);
                    spawnAoeCircle(tx,ty,51,75,bossAtk*2);
                } else if (bossIdx == 19) {
                    spawnAoeCircle(bossX,bossY,84,90,bossAtk*3);
                    triggerScreenShake(8);
                } else if (bossIdx == DataStore.DARK_OCTOPUS) {
                    // Bạch tuộc bóng đêm (World Boss 2): Impale + GroundQuake + SummonTentacle + EnergyBurst!
                    spawnAoeCircle(leaderX, leaderY, 44, 64, bossAtk * 2);
                    spawnAoeCircle(bossX - 58, bossY - 28, 36, 74, (bossAtk * 5) / 2);
                    spawnAoeCircle(bossX - 58, bossY + 28, 36, 74, (bossAtk * 5) / 2);
                    for (int a = -1; a <= 1; a++) {
                        spawnProjectile(false, 4, bossX, bossY - 20, tx, ty + a * 34, bossAtk, false);
                    }
                    spawnVfx(7, bossX, bossY - 24, 0xB858FF);
                    // Triệu hồi tối đa 2 Xúc tu bóng đêm phụ chiến
                    int aliveTent = 0;
                    for (int m = 0; m < 4; m++) if (mobAlive[m]) aliveTent++;
                    if (aliveTent < 2) {
                        for (int m = 0; m < 2; m++) {
                            if (!mobAlive[m]) {
                                spawnMob(m, 17 % DataStore.enemyCount, false, bossX - 68, bossY + (m == 0 ? -42 : 42), 45);
                                spawnVfx(7, mobX[m], mobY[m] - 12, 0x70E8FF);
                            }
                        }
                    }
                    triggerScreenShake(7);
                } else if (style == 1) {
                    spawnAoeCircle(leaderX, leaderY, 38, 76, bossAtk * 2);
                    spawnAoeCircle(leaderX - 46, leaderY + 24, 30, 84, (bossAtk * 3) / 2);
                    spawnAoeCircle(leaderX + 46, leaderY - 24, 30, 84, (bossAtk * 3) / 2);
                } else if (style == 3) {
                    spawnAoeCircle(bossX, bossY, 50, 72, bossAtk * 2);
                    for (int a = 0; a < 6; a++) {
                        spawnProjectile(false, 4, bossX, bossY - 22, bossX + ((a % 3) - 1) * 86, bossY + ((a < 3) ? -66 : 66), bossAtk, false);
                    }
                } else {
                    spawnAoeCircle(leaderX, leaderY, 46, 80, (bossAtk * 5) / 2);
                }
            }
        }
    }

    private void stepEntityTowards(int[] xs, int[] ys, int idx, int tx, int ty, int spd) {
        boolean actor = xs == mobX || xs == sumX;
        if (actor && crossRiver(xs[idx], tx)) {
            ty = bridgeY;
            if (ys[idx] < bridgeY - 30 || ys[idx] > bridgeY + 30) tx = xs[idx];
        }
        int ox = xs[idx], oy = ys[idx];
        if (tx > xs[idx] + spd) xs[idx] += spd; else if (tx < xs[idx] - spd) xs[idx] -= spd;
        if (ty > ys[idx] + spd) ys[idx] += spd; else if (ty < ys[idx] - spd) ys[idx] -= spd;
        if (actor && !walkable(xs[idx], ys[idx])) {
            xs[idx] = ox;
            ys[idx] = oy;
        }
    }

    /** Quái / trùm chọn mục tiêu: ưu tiên tướng đang Khiêu khích trong tầm (+60px), nếu không thì tướng gần nhất. */
    private int findEnemyTargetSlot(int ex, int ey, int maxD) {
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        int best = -1, bestD = maxD + 60;
        for (int s = 0; s < lim; s++) {
            if (sqTauntT[s] > 0 && sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                int d = approxDist(ex, ey, sqX[s], sqY[s]);
                if (d < bestD) { bestD = d; best = s; }
            }
        }
        return (best >= 0) ? best : findNearestLivingHeroSlot(ex, ey, maxD);
    }

    private int findNearestLivingHeroSlot(int ex, int ey, int maxD) {
        int best = -1, bestD = maxD;
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim; s++) {
            if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                int d = approxDist(ex, ey, sqX[s], sqY[s]);
                if (d < bestD) { bestD = d; best = s; }
            }
        }
        return best;
    }

    private void damageHeroSlot(int slot, int dmg) {
        if (DataStore.modGodMode || playMode == MODE_TUTORIAL || (sqHeroIdx[slot] == 53 && ghostTicks > 0)) return;
        if (sqHp[slot] <= 0) return;
        // Né tránh từ dòng phụ Trang bị (%Né tránh)!
        int evPct = DataStore.getSquadEvasionPct();
        if (evPct > 0 && ((rng.nextInt() & 0x7FFFFFFF) % 100) < evPct) {
            spawnFloat(sqX[slot], sqY[slot] - 28, "NÉ!", PixFont.COL_BLUE);
            return;
        }
        if (raidDefPct > 0) dmg = (dmg * (100 - raidDefPct)) / 100;
        int petRed = DataStore.getSquadDmgReductionPct();
        if (petRed > 0) dmg = (dmg * (100 - petRed)) / 100;
        if (teamDefT > 0) dmg = (dmg * 70) / 100;          // Giáp cả đội
        if (teamCleanseT > 0) dmg = (dmg * 80) / 100;      // Thanh tẩy kháng hiệu ứng
        if (sqTauntT[slot] > 0) dmg = (dmg * 70) / 100;    // Tướng đang Khiêu khích chịu đòn giỏi hơn
        if (playMode == MODE_PVP) {
            int pb = DataStore.getPvpSlotBuff(slot);
            if (pb == 4) dmg = (dmg * 80) / 100;
            else if (pb == 5) dmg = (dmg * 85) / 100;
        }
        if (dmg < 1) dmg = 1;
        // Khiên chắn hấp thụ sát thương trước khi trừ Máu!
        if (sqShield[slot] > 0) {
            if (sqShield[slot] >= dmg) {
                sqShield[slot] -= dmg;
                spawnFloat(sqX[slot], sqY[slot] - 28, "CHẮN", PixFont.COL_BLUE);
                return;
            } else {
                dmg -= sqShield[slot];
                sqShield[slot] = 0;
            }
        }
        sqHp[slot] -= dmg;
        if (sqHp[slot] <= 0 && sqHeroIdx[slot] == 53 && DataStore.heroLv[53] >= 10 && sqSkill2Cd[slot] == 0) {
            ghostTicks = 180;
            sqHp[slot] = sqMaxHp[slot] / 5;
            sqSkill2Cd[slot] = 1500;
            signatureFx(107, slot, sqX[slot], sqY[slot]-16);
        }
        if (sqHp[slot] < 0) sqHp[slot] = 0;
        spawnFloat(sqX[slot], sqY[slot] - 28, "-" + dmg, PixFont.COL_RED);
    }

    private void spawnAoeCircle(int x, int y, int rad, int ticks, int dmg) {
        for (int i = 0; i < MAX_AOE; i++) {
            if (aoeTimer[i] <= 0) {
                aoeX[i] = x; aoeY[i] = y; aoeRadius[i] = rad;
                aoeTimer[i] = ticks; aoeMaxTimer[i] = ticks; aoeDmg[i] = dmg;
                return;
            }
        }
    }

    private void updateAoeTelegraphs() {
        int maxS = DataStore.maxSquadSlots();
        for (int i = 0; i < MAX_AOE; i++) {
            if (aoeTimer[i] <= 0) continue;
            aoeTimer[i]--;
            if (aoeTimer[i] == 0) {
                spawnVfx(bossIdx == DataStore.LUCIFER ? 11 : 3, aoeX[i], aoeY[i] - 10, 0xFF3828);
                triggerScreenShake(7);
                midlet.playSfx(GuardianWarMIDlet.SFX_SK_FIRE);
                for (int s = 0; s < maxS; s++) {
                    if (sqHeroIdx[s] >= 0 && sqHp[s] > 0 && approxDist(sqX[s], sqY[s], aoeX[i], aoeY[i]) <= aoeRadius[i]) {
                        damageHeroSlot(s, aoeDmg[i]);
                    }
                }
            }
        }
    }

    private void spawnProjectile(boolean fromPlayer, int sprIdx, int sx, int sy, int tx, int ty, int dmg, boolean crit) {
        lastProjIdx = -1;
        for (int i = 0; i < MAX_PROJS; i++) {
            if (!prjActive[i]) {
                lastProjIdx = i;
                prjFx[i] = fromPlayer ? pendingHitFx : 0;
                prjOwner[i] = (castSlotForProj >= 0) ? castSlotForProj : -1;
                int dx = tx - sx, dy = ty - sy;
                int d = approxDist(sx, sy, tx, ty);
                if (d < 4) d = 4;
                int spd = fromPlayer ? 5 : 3;
                prjActive[i] = true; prjFromPlayer[i] = fromPlayer; prjSpr[i] = sprIdx & 7;
                prjX[i] = sx; prjY[i] = sy;
                prjVx[i] = (dx * spd) / d; prjVy[i] = (dy * spd) / d;
                if (prjVx[i] == 0 && prjVy[i] == 0) prjVx[i] = spd;
                prjDmg[i] = dmg; prjCrit[i] = crit; prjLife[i] = 52;
                return;
            }
        }
    }

    private void updateProjectiles() {
        for (int i = 0; i < MAX_PROJS; i++) {
            if (!prjActive[i]) continue;
            prjX[i] += prjVx[i];
            prjY[i] += prjVy[i];
            prjLife[i]--;
            if (prjLife[i] <= 0) { prjActive[i] = false; continue; }
            if (prjFromPlayer[i]) {
                if (playMode == MODE_WORLD && DataStore.currentZone > 0 &&
                        DataStore.zoneInnerFogCleared[DataStore.currentZone] == 0 && prjX[i] > 523) {
                    prjActive[i] = false;
                    continue;
                }
                pendingHitFx = prjFx[i];
                if (bossAlive && approxDist(prjX[i], prjY[i], bossX, bossY - 20) <= 30) {
                    prjActive[i] = false;
                    damageEnemyTarget(prjOwner[i], 999, prjDmg[i], prjCrit[i]);
                    pendingHitFx = 0;
                    continue;
                }
                for (int m = 0; m < MAX_MOBS; m++) {
                    if (mobAlive[m] && approxDist(prjX[i], prjY[i], mobX[m], mobY[m] - 12) <= 18) {
                        prjActive[i] = false;
                        damageEnemyTarget(prjOwner[i], m, prjDmg[i], prjCrit[i]);
                        break;
                    }
                }
                pendingHitFx = 0;
            } else {
                int hs = findNearestLivingHeroSlot(prjX[i], prjY[i] + 10, 16);
                if (hs >= 0) { prjActive[i] = false; damageHeroSlot(hs, prjDmg[i]); }
            }
        }
    }

    private void spawnVfx(int stripId, int x, int y, int ringCol) {
        int id = (stripId >= 0 && stripId < DataStore.VFX_STRIP_COUNT) ? stripId : 0;
        DataStore.getVfxStrip(id);
        for (int i = 0; i < MAX_VFX; i++) {
            if (vfxLife[i] <= 0) {
                sig[i] = 0;
                vfxStripId[i] = id;
                vfxX[i] = x;
                vfxY[i] = y;
                vfxRingCol[i] = ringCol;
                vfxMaxLife[i] = 18;
                vfxLife[i] = 18;
                return;
            }
        }
    }

    private void spawnDrop(int iconIdx, int amount, int x, int y) {
        if (amount <= 0) return;
        for (int i = 0; i < MAX_DROPS; i++) {
            if (drpLife[i] <= 0) {
                drpIcon[i] = iconIdx; drpAmount[i] = amount; drpX[i] = x; drpY[i] = y; drpLife[i] = 320;
                return;
            }
        }
        grantDropPayload(iconIdx, amount);
    }

    private void grantDropPayload(int iconIdx, int amt) {
        if (iconIdx >= 100 && iconIdx <= 104) {
            int rar = iconIdx - 100;
            grantRandomDroppedEquipment(rar, true);
            return;
        }
        switch (iconIdx) {
            case 0: DataStore.gold = DataStore.clampAdd(DataStore.gold, amt); break;
            case 1: DataStore.gems = DataStore.clampAdd(DataStore.gems, amt); break;
            case 2: DataStore.meat = DataStore.clampAdd(DataStore.meat, amt); break;
            case 3: DataStore.wood = DataStore.clampAdd(DataStore.wood, amt); break;
            case 4: DataStore.crystal = DataStore.clampAdd(DataStore.crystal, amt); break;
            case 5: DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, amt); break;
            case 7: DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, amt); break;
            case 10: DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, amt); break;
            case 11: DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, amt); break;
            case 12:
                if (playMode == MODE_TUTORIAL) tutKeys += amt;
                else DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, amt);
                break;
        }
    }

    public void grantRandomDroppedEquipment(int rar, boolean notify) {
        if (rar < 0) rar = 0;
        if (rar > 4) rar = 4;
        int slot = (rng.nextInt() & 0x7FFFFFFF) % 7;
        int eqId;
        if (slot == 6) {
            int ri = (rar >= 3) ? (2 + (rng.nextInt() & 1)) : (rng.nextInt() & 1);
            eqId = 36 + ri;
        } else {
            int minTier = (rar >= 4) ? 4 : ((rar >= 2) ? 2 : 0);
            int maxTier = (rar >= 3) ? 5 : (rar + 2);
            if (maxTier > 5) maxTier = 5;
            int tier = minTier + ((rng.nextInt() & 0x7FFFFFFF) % (maxTier - minTier + 1));
            eqId = slot * 6 + tier;
        }
        int subT = (rng.nextInt() & 0x7FFFFFFF) % 5;
        int subV = 3 + rar * 4 + ((rng.nextInt() & 0x7FFFFFFF) % 4);
        int res = DataStore.addDroppedEquipmentToBag(eqId, rar, subT, subV);
        midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
        if (notify) {
            if (res >= 0) {
                showToast("Nhặt: " + DataStore.eqName[eqId] + " [" + UIRenderer.RARITY_NAMES[rar] + "]", PixFont.rarityColor(rar));
            } else {
                showToast("Tách +" + (80 + rar * 90) + " Vàng +" + (1 + rar) + " Đá CH", PixFont.COL_GREEN);
            }
        }
    }

    private void spawnFloat(int x, int y, String txt, int col) {
        int adjX = x;
        int adjY = y;
        // Chống đè chữ chiến đấu 100%: tự đẩy dòng mới lên trên & lệch ngang nhẹ nếu trùng tọa độ chữ đang bay!
        for (int pass = 0; pass < 5; pass++) {
            boolean hit = false;
            for (int j = 0; j < MAX_FLOATS; j++) {
                if (fltLife[j] > 10) {
                    int dx = fltX[j] - adjX; if (dx < 0) dx = -dx;
                    int dy = fltY[j] - adjY; if (dy < 0) dy = -dy;
                    if (dx < 45 && dy < 13) {
                        adjX = x + ((pass & 1) == 0 ? 1 : -1) * (32 + (pass >> 1)*18);
                        adjY = y - (pass >> 1)*14;
                        hit = true;
                        break;
                    }
                }
            }
            if (!hit) break;
        }
        for (int i = 0; i < MAX_FLOATS; i++) {
            if (fltLife[i] <= 0) {
                fltX[i] = adjX; fltY[i] = adjY; fltTxt[i] = txt; fltCol[i] = col; fltLife[i] = 34;
                return;
            }
        }
    }

    private void updateDropsAndFloats() {
        for (int i = 0; i < MAX_VFX; i++) {
            if (vfxLife[i] > 0 && --vfxLife[i] == 0) sigSheet[i] = null;
        }
        for (int i = 0; i < MAX_FLOATS; i++) {
            if (fltLife[i] > 0) {
                fltLife[i]--;
                if ((fltLife[i] & 1) == 0) fltY[i] -= 1;
            }
        }
        for (int i = 0; i < MAX_DROPS; i++) {
            if (drpLife[i] <= 0) continue;
            drpLife[i]--;
            int d = approxDist(drpX[i], drpY[i], leaderX, leaderY);
            if (d <= 92 || drpLife[i] < 80) {
                stepEntityTowards(drpX, drpY, i, leaderX, leaderY, 5);
                if (d <= 15 || drpLife[i] <= 1) {
                    grantDropPayload(drpIcon[i], drpAmount[i]);
                    drpLife[i] = 0;
                }
            }
        }
    }

    private void updateSpecialArenaRules() {
        if (playMode == MODE_WORLD || playMode == MODE_TUTORIAL) return;

        if (playMode == MODE_WORLDBOSS) {
            raidTimerTicks--;
            if (raidTimerTicks <= 0) finishWorldBossRaid();
            return;
        }
        if (playMode == MODE_GOLDEN) {
            raidTimerTicks--;
            if (raidTimerTicks <= 0 || !bossAlive) {
                collectAllRemainingDrops();
                int bonusGold = 4200 + DataStore.playerLv * 350;
                DataStore.gold = DataStore.clampAdd(DataStore.gold, bonusGold);
                DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 12);
                if (DataStore.modAutoFarmMode > 0 && DataStore.autoEquipBestFromBag(true) > 0) syncSquadFromData();
                DataStore.saveGame();
                if (DataStore.modAutoFarmMode == 3) {
                    startDarkTowerMode();
                    showToast("Kho báu +" + PixFont.fmtNum(bonusGold) + "V -> Leo Tháp!", PixFont.COL_GOLD);
                } else {
                    loadWorldZone(DataStore.currentZone, 0);
                    showToast("Kho báu: +" + PixFont.fmtNum(bonusGold) + " Vàng +12 Đá CH", PixFont.COL_GOLD);
                }
            }
            return;
        }

        boolean anyEnemy = bossAlive;
        if (!anyEnemy) {
            for (int i = 0; i < MAX_MOBS; i++) if (mobAlive[i]) { anyEnemy = true; break; }
        }
        if (anyEnemy) return;

        collectAllRemainingDrops();
        if (DataStore.modAutoFarmMode > 0 && DataStore.autoEquipBestFromBag(true) > 0) {
            syncSquadFromData();
        }

        if (playMode == MODE_DUNGEON) {
            if (dungeonWave < 3) {
                dungeonWave++;
                spawnDungeonWave();
                showToast(DataStore.dungeonName[activeDungeonIdx] + " • " + dungeonWave + "/3", PixFont.COL_GOLD);
            } else {
                int mult = 1 + DataStore.dungeonDiff;
                int lv = DataStore.dungeonLv[activeDungeonIdx] & 0xFF;
                DataStore.gold = DataStore.clampAdd(DataStore.gold, (1200 + lv * 180) * mult);
                DataStore.meat = DataStore.clampAdd(DataStore.meat, (350 + lv * 60) * mult);
                DataStore.gems = DataStore.clampAdd(DataStore.gems, 150 * mult);
                grantRandomDroppedEquipment(DataStore.dungeonDiff >= 2 ? 3 : 2, false);
                DataStore.saveGame();
                if (DataStore.modAutoFarmMode == 3) {
                    if (DataStore.scrolls > 0) startDungeonMode(activeDungeonIdx);
                    else startDungeonRaidMode();
                } else {
                    loadWorldZone(DataStore.currentZone, 0);
                    showToast("VƯỢT HẦM NGỤC THÀNH CÔNG!", PixFont.COL_GOLD);
                }
            }
        } else if (playMode == MODE_RAID) {
            if (dungeonWave < 3) {
                dungeonWave++;
                rollRaidBuffCards();
            } else {
                DataStore.gems = DataStore.clampAdd(DataStore.gems, 320);
                DataStore.gold = DataStore.clampAdd(DataStore.gold, 4500);
                DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 18);
                grantRandomDroppedEquipment(3, false);
                DataStore.saveGame();
                if (DataStore.modAutoFarmMode == 3) {
                    startDarkTowerMode();
                    showToast("Xong Đột kích -> Tự leo Tháp!", PixFont.COL_GOLD);
                } else {
                    loadWorldZone(0, 0);
                    showToast("Hoàn thành Đột kích hầm ngục!", PixFont.COL_GOLD);
                }
            }
        } else if (playMode == MODE_TOWER) {
            int fl = DataStore.getActiveTowerFloor();
            int tType = DataStore.activeTowerType & 3;
            DataStore.advanceActiveTowerFloor();
            DataStore.gems = DataStore.clampAdd(DataStore.gems, 90 + fl * 20);
            DataStore.crystal = DataStore.clampAdd(DataStore.crystal, 15 + fl * 4);
            int rndHero = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
            if (tType > 0) {
                for (int tries = 0; tries < 24; tries++) {
                    int c = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
                    if (DataStore.heroGroup[c] == tType) { rndHero = c; break; }
                }
            }
            DataStore.addHeroShards(rndHero, 15);
            DataStore.saveGame();
            if (DataStore.modAutoFarmMode == 3 && (fl % 4 == 0)) {
                startDungeonRaidMode();
                showToast("Tháp Tầng " + fl + " xong -> Cày Đột kích!", PixFont.COL_GOLD);
            } else {
                startDarkTowerMode();
                showToast("Vượt " + UIRenderer.TOWER_NAMES[tType] + " Tầng " + fl + "!", PixFont.COL_GOLD);
            }
        } else if (playMode == MODE_PET_DUNGEON) {
            DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, 6);
            DataStore.crystal = DataStore.clampAdd(DataStore.crystal, 45);
            DataStore.saveGame();
            if (DataStore.modAutoFarmMode == 3) startSpecialTrialMode(MODE_PET_DUNGEON);
            else { loadWorldZone(0, 0); showToast("+6 Trứng thú cưng!", PixFont.COL_GOLD); }
        } else if (playMode == MODE_COL_DUNGEON) {
            int rndC = (rng.nextInt() & 0x7FFFFFFF) % DataStore.colCount;
            if (DataStore.colLv[rndC] < 5) { DataStore.colLv[rndC]++; DataStore.markStatsDirty(); }
            DataStore.crystal = DataStore.clampAdd(DataStore.crystal, 60);
            DataStore.saveGame();
            if (DataStore.modAutoFarmMode == 3) startSpecialTrialMode(MODE_COL_DUNGEON);
            else { loadWorldZone(0, 0); showToast("Cổ vật: " + DataStore.colName[rndC] + " +1★", PixFont.COL_GOLD); }
        } else if (playMode == MODE_DEFENSE) {
            if (dungeonWave < 3) {
                dungeonWave++;
                spawnDefenseWave();
                showToast("Bảo vệ Caerleon • Đợt " + dungeonWave + "/3", PixFont.COL_GOLD);
            } else {
                DataStore.gold = DataStore.clampAdd(DataStore.gold, 4200);
                DataStore.gems = DataStore.clampAdd(DataStore.gems, 260);
                DataStore.wood = DataStore.clampAdd(DataStore.wood, 200);
                DataStore.saveGame();
                if (DataStore.modAutoFarmMode == 3) startSpecialTrialMode(MODE_DEFENSE);
                else { loadWorldZone(0, 0); showToast("Bảo vệ Caerleon 3/3 thắng lợi!", PixFont.COL_GOLD); }
            }
        } else if (playMode == MODE_PVP) {
            pvpLastWon = true;
            pvpLastMedals = 15;
            pvpLastPts = 35;
            if (DataStore.pvpRankPts < 99999) DataStore.pvpRankPts += 35;
            DataStore.pvpMedals = DataStore.clampAdd(DataStore.pvpMedals, 15);
            DataStore.gems = DataStore.clampAdd(DataStore.gems, 180);
            DataStore.gold = DataStore.clampAdd(DataStore.gold, 2200);
            int ka = DataStore.findHeroByOrigId(1048);
            if (ka >= 0) DataStore.addHeroShards(ka, 15);
            DataStore.saveGame();
            if (DataStore.modAutoFarmMode == 3) { UIRenderer.pvpOppSeed++; startPvpArenaMode(false); }
            else {
                UIRenderer.preparePvpStatsStrings(this);
                loadWorldZone(0, 0);
                toastTicks = 0;
                menuState = UIRenderer.MENU_PVP_STATS;
            }
        }
    }

    private void applyRaidCardChoice(int slot) {
        int bIdx = UIRenderer.raidChoices[slot] % 6;
        switch (bIdx) {
            case 0: raidAtkBonusPct += 25; break;
            case 1: raidCritBonus += 15; break;
            case 2: healLivingSquadPct(60); break;
            case 3: raidCdrPct = (raidCdrPct + 25 > 60) ? 60 : (raidCdrPct + 25); break;
            case 4: raidDefPct = (raidDefPct + 25 > 60) ? 60 : (raidDefPct + 25); break;
            case 5:
                healEntireSquad();
                raidDefPct = (raidDefPct + 15 > 60) ? 60 : (raidDefPct + 15);
                break;
        }
        midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
        closeMenuToGameplay();
        spawnRaidWave();
        showToast("Đột kích hầm ngục • Tầng " + dungeonWave + "/3", PixFont.COL_GOLD);
    }

    private void finishWorldBossRaid() {
        long clamped = raidTotalDmg > 50000000L ? 50000000L : (raidTotalDmg < 0L ? 0L : raidTotalDmg);
        int bonusGem = 130 + (int) (clamped / 1500L);
        if (bonusGem > 1500) bonusGem = 1500;
        int badges = 8 + (int) (clamped / 25000L);
        if ((DataStore.activeWorldBoss & 1) == 1) badges = (badges * 5) / 4;
        if (badges > 150) badges = 150;
        String rank = (clamped >= 400000L) ? "SSS" : ((clamped >= 150000L) ? "SS" : ((clamped >= 50000L) ? "S" : "A"));
        int bonusGold = 1800 + (int) (clamped / 25L);
        if (bonusGold > 500000) bonusGold = 500000;
        DataStore.gold = DataStore.clampAdd(DataStore.gold, bonusGold);
        DataStore.gems = DataStore.clampAdd(DataStore.gems, bonusGem);
        DataStore.bossBadges = DataStore.clampAdd(DataStore.bossBadges, badges);
        DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 10);
        collectAllRemainingDrops();
        DataStore.saveGame();
        loadWorldZone(0, 0);
        showToast("Hạng " + rank + " • +" + badges + " HH Boss +" + bonusGem + " KC", PixFont.COL_GOLD);
    }

    private void handleSquadWipe() {
        if (playMode == MODE_WORLDBOSS && raidTotalDmg > 0) {
            finishWorldBossRaid();
            return;
        }
        if (playMode == MODE_PVP) {
            pvpLastWon = false;
            pvpLastMedals = 5;
            pvpLastPts = 0;
            DataStore.pvpMedals = DataStore.clampAdd(DataStore.pvpMedals, 5);
            DataStore.saveGame();
            UIRenderer.preparePvpStatsStrings(this);
            loadWorldZone(0, 0);
            toastTicks = 0;
            menuState = UIRenderer.MENU_PVP_STATS;
            return;
        }
        loadWorldZone(0, 0);
        showToast("Hồi sinh tại Cây ước nguyện", PixFont.COL_RED);
    }

    private void snapCameraImmediate() {
        camX = leaderX - (SCREEN_W >> 1);
        camY = leaderY - (SCREEN_H >> 1);
        clampCamera();
    }

    private void updateSmoothCamera() {
        int tx = leaderX - (SCREEN_W >> 1);
        int ty = leaderY - (SCREEN_H >> 1);
        if (bossAlive && playMode != MODE_TUTORIAL && approxDist(leaderX,leaderY,bossX,bossY) <= 143) {
            tx += (bossX-leaderX)*2/3;
            ty += (bossY-leaderY)*2/3 - 20;
        }
        camX += (tx - camX + (tx >= camX ? 2 : -2)) / 3;
        camY += (ty - camY + (ty >= camY ? 2 : -2)) / 3;
        clampCamera();
    }

    private void clampCamera() {
        if (camX < 0) camX = 0;
        if (camY < 0) camY = 0;
        if (camX > worldW - SCREEN_W) camX = worldW - SCREEN_W;
        if (camY > worldH - SCREEN_H) camY = worldH - SCREEN_H;
    }

    private void checkQuestAutoCompletion() {
        if (playMode != MODE_WORLD) return;
        int z = DataStore.currentZone;
        int count = DataStore.townBldgBuilt[4] != 0 ? 1 : 0;
        for (int i=1;i<DataStore.zoneCount;i++) {
            if (DataStore.zoneKills[i] >= huntGoal(i)) count++;
            if (DataStore.zoneInnerFogCleared[i] != 0) count++;
            if (DataStore.zoneChestDone[i] != 0) count++;
            if (DataStore.zoneRescueDone[i] != 0) count++;
            if (DataStore.zoneBossCleared[i] != 0) count++;
            if ((DataStore.zoneElites[i]&1) != 0) count++;
            if (i >= 9 && (DataStore.zoneElites[i]&2) != 0) count++;
        }
        DataStore.questIdx = count;
        DataStore.questProgress = z > 0 && DataStore.zoneKills[z] < huntGoal(z) ? DataStore.zoneKills[z] : 0;
        if (count <= DataStore.storyPaid) return;
        int gems=0, gold=0;
        while (DataStore.storyPaid < count) {
            int n = ++DataStore.storyPaid;
            gems += 100 + n*8;
            gold += 450 + n*90;
            DataStore.meat = DataStore.clampAdd(DataStore.meat,25+n*4);
            DataStore.luckyTokens = DataStore.clampAdd(DataStore.luckyTokens,1);
            DataStore.bpExp += 40;
            DataStore.addPlayerExp(45+n*5);
        }
        DataStore.gems = DataStore.clampAdd(DataStore.gems,gems);
        DataStore.gold = DataStore.clampAdd(DataStore.gold,gold);
        midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
        questBannerReward = "+" + gems + " KC  +" + PixFont.fmtNum(gold) + " Vàng";
        getQuestShortText();
        questBannerTicks = QUEST_BANNER_TICKS;
    }

    // =========================================================================
    // TRÍ TUỆ NHÂN TẠO AUTO FARM AFK 60 FPS (TREO SĂN QUÁI / LEO 20 VÙNG / CÀY PHÓ BẢN!)
    // =========================================================================
    private int steerTowardsPoint(int tx, int ty, int stopDist) {
        int dx = tx - leaderX;
        int dy = ty - leaderY;
        if (approxDist(leaderX, leaderY, tx, ty) <= stopDist) return 0;
        int z = DataStore.currentZone;
        if (crossRiver(leaderX, tx)) {
            if (leaderY < bridgeY - 12) return BIT_DOWN;
            if (leaderY > bridgeY + 12) return BIT_UP;
            return tx > leaderX ? BIT_RIGHT : BIT_LEFT;
        }
        if (playMode == MODE_WORLD && z == 0) {
            if (ty < 100 && leaderY > 130) {
                if (leaderX < 348) return BIT_RIGHT;
                if (leaderX > 372) return BIT_LEFT;
            }
            if (dy < -8 && !walkable(leaderX,leaderY-4)) return leaderX < 360 ? BIT_RIGHT : BIT_LEFT;
            if (dy > 8 && !walkable(leaderX,leaderY+4)) return leaderX < 360 ? BIT_RIGHT : BIT_LEFT;
            if (dx < -8 && !walkable(leaderX-4,leaderY)) return leaderY < 260 ? BIT_DOWN : BIT_UP;
            if (dx > 8 && !walkable(leaderX+4,leaderY)) return leaderY < 260 ? BIT_DOWN : BIT_UP;
        }
        int dirs = 0;
        if (dx > 8) dirs |= BIT_RIGHT;
        else if (dx < -8) dirs |= BIT_LEFT;
        if (dy > 8) dirs |= BIT_DOWN;
        else if (dy < -8) dirs |= BIT_UP;
        return dirs;
    }

    private int computeAutoFarmDirs() {
        // 1. Ưu tiên sinh tồn số 1: Tự động né vòng đỏ AoE của Đại Boss!
        for (int i = 0; i < MAX_AOE; i++) {
            if (aoeTimer[i] > 0 && approxDist(leaderX, leaderY, aoeX[i], aoeY[i]) <= aoeRadius[i] + 18) {
                int out = 0;
                out |= (leaderX >= aoeX[i]) ? BIT_RIGHT : BIT_LEFT;
                out |= (leaderY >= aoeY[i]) ? BIT_DOWN : BIT_UP;
                return out;
            }
        }

        // Định kỳ tự mặc trang bị rơi mạnh hơn & thu hoạch Mỏ tự động khi treo máy!
        autoEquipTick++;
        if (autoEquipTick >= 120) {
            autoEquipTick = 0;
            if (DataStore.autoEquipBestFromBag(true) > 0) syncSquadFromData();
            if (DataStore.storedMineGold >= 300 || DataStore.storedMineCrystal >= 20) {
                DataStore.gold = DataStore.clampAdd(DataStore.gold, DataStore.storedMineGold);
                DataStore.crystal = DataStore.clampAdd(DataStore.crystal, DataStore.storedMineCrystal);
                DataStore.storedMineGold = 0;
                DataStore.storedMineCrystal = 0;
            }
        }

        // 2. Chế độ 3 (Auto Phó Bản & Tháp) khi đang đứng ngoài Thế giới mở -> tự động vào Tháp / Đột kích ngay!
        if (playMode == MODE_WORLD && DataStore.modAutoFarmMode == 3) {
            if (autoFarmArmTicks > 0) return 0; // đang lướt qua chế độ bằng Phím 7: chờ 2 giây mới tự vào Tháp
            autoFarmEnteredChallenge = true;
            startDarkTowerMode();
            return 0;
        }

        // 3. Đang ở trong Phó Bản / Hầm Ngục / Đột Kích / Tháp / Kho Báu / Đấu Trường:
        if (playMode != MODE_WORLD) {
            for (int d = 0; d < MAX_DROPS; d++) {
                if (drpLife[d] > 0 && drpIcon[d] >= 100) {
                    return steerTowardsPoint(drpX[d], drpY[d], 10);
                }
            }
            int code = findNearestEnemyForHero(leaderX, leaderY, 9999);
            if (code != -1) {
                int tx = (code == 999) ? bossX : mobX[code];
                int ty = (code == 999) ? bossY : mobY[code];
                return steerTowardsPoint(tx, ty, 64);
            }
            return 0;
        }

        // 4. Đang ở Làng Caerleon / Làng Thế giới mở:
        int z = DataStore.currentZone;
        if (DataStore.isTownZone(z)) {
            if (DataStore.townBldgBuilt[4] == 0 && DataStore.wood + DataStore.townBldgWoodFed[4] < DataStore.TOWN_BLDG_WOOD_REQ[4]) {
                for (int p=0;p<propCount;p++) if (propKind[p]<=5 && propRespawn[p]==0)
                    return steerTowardsPoint(propX[p],propY[p],35);
            }
            for (int b = 0; b < bldgCount; b++) {
                int rm = bldgRoadmapSlot[b];
                if (rm == 4 && DataStore.townBldgBuilt[4] == 0) {
                    int need = DataStore.TOWN_BLDG_WOOD_REQ[rm] - DataStore.townBldgWoodFed[rm];
                    if (DataStore.wood >= need) {
                        return steerTowardsPoint(bldgX[b], bldgY[b], 32);
                    }
                }
            }
            // Đi thẳng lên cổng Bắc ra chiến trường săn quái!
            if (approxDist(leaderX, leaderY, 360, 44) <= 38) return BIT_UP;
            return steerTowardsPoint(360, 40, 12);
        }

        // 5. Đang trên Chiến trường Thế giới mở (Mode 1: Săn Quái & Gỗ | Mode 2: Leo 20 Vùng):
        if (getSquadHpPercent() < 36 && !DataStore.modGodMode) {
            return steerTowardsPoint(132, 205, 28);
        }

        boolean fogOpen = (DataStore.zoneInnerFogCleared[z] != 0);

        // Nhặt Rương trang bị rơi trên đất
        for (int d = 0; d < MAX_DROPS; d++) {
            if (drpLife[d] > 0 && (fogOpen || drpX[d] <= 534) && approxDist(leaderX, leaderY, drpX[d], drpY[d]) <= 150) {
                return steerTowardsPoint(drpX[d], drpY[d], 10);
            }
        }

        // Mở Rương báu vùng & Giải cứu Tướng bị nhốt nếu đủ Thịt
        for (int p = 0; p < propCount; p++) {
            if (propRespawn[p] > 0 || (!fogOpen && propX[p] > 534)) continue;
            if (propKind[p] == 12) {
                return steerTowardsPoint(propX[p], propY[p], 28);
            }
            if (propKind[p] == 14 && DataStore.meat >= (DataStore.zoneRescueMeat[z] & 0xFFFF)) {
                return steerTowardsPoint(propX[p], propY[p], 30);
            }
        }

        // Tự nộp Gỗ mở Cầu sương mù giữa bản đồ nếu đủ Gỗ
        if (!fogOpen) {
            int needInner = getInnerFogBridgeWoodReq(z) - DataStore.zoneInnerWoodFed[z];
            if (DataStore.wood >= needInner) {
                return steerTowardsPoint(518, bridgeY, 16);
            }
        }

        // Ở Mode 2 (Leo 20 Vùng): mở khóa cổng Đông & tự bước sang vùng tiếp theo khi đã hạ Boss vùng!
        if (DataStore.modAutoFarmMode == 2 && fogOpen && z + 1 < DataStore.zoneCount) {
            if (DataStore.zoneUnlocked[z + 1] == 0) {
                int needEast = (DataStore.zoneFogWood[z + 1] & 0xFFFF) - DataStore.zoneWoodFed[z + 1];
                if (DataStore.wood >= needEast && DataStore.zoneBossCleared[z] != 0) {
                    return steerTowardsPoint(916, exitY, 24);
                }
            } else if (DataStore.zoneBossCleared[z] != 0 &&
                       DataStore.zoneElites[z] == 3 && DataStore.zoneChestDone[z] != 0 &&
                       DataStore.zoneRescueDone[z] != 0 && DataStore.zoneKills[z] >= huntGoal(z)) {
                if (exitClearing > 0) return 0;
                if (approxDist(leaderX,leaderY,926,exitY) <= 28) return BIT_RIGHT;
                return steerTowardsPoint(921, exitY, 6);
            }
        }

        // Săn Quái vật hoặc Đại Boss gần nhất: dừng ở tầm 66px để cả 6 tướng xả Skill 1 + Skill 2!
        boolean needWood = DataStore.modAutoFarmMode == 2 && (!fogOpen ||
                (z+1 < DataStore.zoneCount && DataStore.zoneUnlocked[z+1] == 0 &&
                DataStore.wood + DataStore.zoneWoodFed[z+1] < (DataStore.zoneFogWood[z+1] & 65535)));
        if (needWood) {
            int tree = -1, best = 9999;
            for (int p = 0; p < propCount; p++) {
                if (propKind[p] > 5 || propRespawn[p] > 0 || (!fogOpen && propX[p] > 523)) continue;
                int d = approxDist(leaderX, leaderY, propX[p], propY[p]);
                if (d < best) { tree = p; best = d; }
            }
            if (tree >= 0) return steerTowardsPoint(propX[tree], propY[tree], 35);
        }
        if (DataStore.modAutoFarmMode == 2) {
            for (int i=0;i<MAX_MOBS;i++) {
                if (elite[i] && mobAlive[i] && (mobX[i] < 525 || fogOpen) &&
                        (DataStore.zoneElites[z] & (i < 12 ? 1 : 2)) == 0) {
                    return steerTowardsPoint(mobX[i],mobY[i],62);
                }
            }
        }
        if (fogOpen && DataStore.modAutoFarmMode == 2 && bossAlive && DataStore.zoneBossCleared[z] == 0)
            return steerTowardsPoint(bossX, bossY, 72);
        int enemyCode = findNearestEnemyForHero(leaderX, leaderY, 9999);
        if (enemyCode != -1) {
            int tx = (enemyCode == 999) ? bossX : mobX[enemyCode];
            int ty = (enemyCode == 999) ? bossY : mobY[enemyCode];
            return steerTowardsPoint(tx, ty, 66);
        }

        // Trong lúc chờ Quái hồi sinh -> tự chạy tới chặt Cây lấy Gỗ & đào Mỏ lấy Đá lục bảo!
        int bestP = -1, bestD = 99999;
        for (int p = 0; p < propCount; p++) {
            int pk = propKind[p];
            if (propRespawn[p] == 0 && (pk <= 5 || pk == 7 || pk == 8)) {
                if (!fogOpen && propX[p] > 532) continue;
                int d = approxDist(leaderX, leaderY, propX[p], propY[p]);
                if (d < bestD) { bestD = d; bestP = p; }
            }
        }
        if (bestP >= 0) {
            return steerTowardsPoint(propX[bestP], propY[bestP], 34);
        }
        return 0;
    }

    // =========================================================================
    // CHUỖI NHIỆM VỤ LỘ TRÌNH CHÍNH TUYẾN (STORYQUESTCONFIG + WORLDBUILDINGCONFIG)
    // =========================================================================
    private static final int Q_ELITE = 8, Q_CHEST = 9, Q_NEXT = 10, Q_END = 11;
    private static int huntGoal(int z) { return 3 + z / 3; }

    private int getActiveQuestType() {
        int z = DataStore.currentZone;
        if (DataStore.questIdx >= 126) return Q_END;
        if (DataStore.townBldgBuilt[4] == 0) return QTYPE_BUILD;
        if (z == 0) return Q_NEXT;
        if (DataStore.zoneKills[z] < huntGoal(z)) return QTYPE_KILL;
        if ((DataStore.zoneElites[z]&1) == 0) return Q_ELITE;
        if (DataStore.zoneInnerFogCleared[z] == 0) return QTYPE_FOG;
        if (DataStore.zoneRescueDone[z] == 0) return QTYPE_RESCUE;
        if (DataStore.zoneChestDone[z] == 0) return Q_CHEST;
        if (z >= 9 && (DataStore.zoneElites[z]&2) == 0) return Q_ELITE;
        if (DataStore.zoneBossCleared[z] == 0) return QTYPE_BOSS;
        return Q_NEXT;
    }

    private int getActiveQuestGoal() {
        return getActiveQuestType() == QTYPE_KILL ? huntGoal(DataStore.currentZone) : 1;
    }

    public void advanceQuest(int qType, int delta) {
        if (playMode == MODE_WORLD) checkQuestAutoCompletion();
    }

    private static final int QUEST_BANNER_TICKS = 92;
    private int questBannerTicks;
    private String questBannerReward = "";

    /** Tiến độ nhiệm vụ hiện tại 0..1000 cho thanh tiến độ HUD. */
    public int getQuestProgressPermille() {
        if (playMode != MODE_WORLD) return 0;
        int g = getActiveQuestGoal();
        if (g <= 0) return 0;
        int p = DataStore.questProgress;
        if (p >= g) return 1000;
        return (p * 1000) / g;
    }

    private void drawQuestBanner(Graphics g) {
        if (questBannerTicks <= 0) return;
        int el = QUEST_BANNER_TICKS - questBannerTicks;
        int y = 204 + (el < 8 ? 8-el : 0);
        UIRenderer.drawWoodWindow(g, 5, y, 214, 19);
        PixFont.drawCenterClipped(g, questBannerReward, 112, y+2, 206, PixFont.COL_GOLD);
    }

    private int cacheQuestKey = -1;
    private String strQuestShort = "";

    public String getQuestShortText() {
        if (playMode != MODE_WORLD && playMode != MODE_TUTORIAL)
            return playMode == MODE_DEFENSE ? "Giữ cây ước nguyện" : playMode == MODE_PVP ? "Đấu đội 6v6" :
                    playMode == MODE_WORLDBOSS ? "Đánh trùm" : "Hạ hết đối thủ";
        int t = getActiveQuestType();
        int g = getActiveQuestGoal();
        int key = (DataStore.currentZone << 24) | (DataStore.questIdx << 16) | (DataStore.questProgress << 8) | t;
        if (key == cacheQuestKey && strQuestShort.length() > 0) {
            return strQuestShort;
        }
        cacheQuestKey = key;
        String p = " " + DataStore.questProgress + "/" + g;
        String res;
        switch (t) {
            case QTYPE_BUILD:   res = "Xây Lò rèn tại Làng"; break;
            case Q_ELITE: res = "Hạ quái tinh anh"; break;
            case Q_CHEST: res = "Tìm rương"; break;
            case Q_NEXT: res = DataStore.currentZone == DataStore.zoneCount-1 ? "Còn mốc ở vùng cũ" : "Qua cổng tiếp"; break;
            case Q_END: res = "Hoàn thành 126/126"; break;
            case QTYPE_KILL:    res = "Tiêu diệt quái" + p; break;
            case QTYPE_RESCUE:  res = "Giải cứu đồng đội" + p; break;
            case QTYPE_CHOP:    res = "Thu thập Gỗ" + p; break;
            case QTYPE_FOG:     res = "Giải ấn sương mù"; break;
            case QTYPE_BOSS:    res = "Tiêu diệt trùm" + p; break;
            case QTYPE_GACHA:   res = "Chiêu mộ tướng" + p; break;
            default:            res = "Nâng cấp tướng" + p; break;
        }
        strQuestShort = res;
        lastQuestBannerText = res;
        return res;
    }

    private boolean getQuestTargetWorldPos(int[] outXY) {
        if (playMode == MODE_TUTORIAL) {
            if (tutRescued < 2) {
                for (int p = 0; p < propCount; p++) {
                    if (propKind[p] == 14 && propRespawn[p] == 0) {
                        if (tutKeys > 0) { outXY[0] = propX[p]; outXY[1] = propY[p]; return true; }
                        break;
                    }
                }
                int code = findNearestEnemyForHero(leaderX, leaderY, 9999);
                if (code >= 0 && code < MAX_MOBS) { outXY[0] = mobX[code]; outXY[1] = mobY[code]; return true; }
            }
            outXY[0] = bossX; outXY[1] = bossY;
            return true;
        }

        if (playMode != MODE_WORLD) return false;
        int z = DataStore.currentZone;
        int qt = getActiveQuestType();
        if (z > 0 && DataStore.zoneInnerFogCleared[z] == 0 && (qt == QTYPE_RESCUE || qt == Q_CHEST || qt == QTYPE_FOG)) {
            outXY[0]=523; outXY[1]=bridgeY; return true;
        }

        if (DataStore.isTownZone(z)) {
            if (qt == QTYPE_BUILD) {
                for (int b = 0; b < bldgCount; b++) {
                    int rm = bldgRoadmapSlot[b];
                    if (rm >= 4 && DataStore.townBldgBuilt[rm] == 0) {
                        outXY[0] = bldgX[b]; outXY[1] = bldgY[b]; return true;
                    }
                }
            }
            if (qt == QTYPE_GACHA) { outXY[0] = 208; outXY[1] = 255; return true; }
            if (qt == QTYPE_UPGRADE) return false; // Nâng cấp tướng nằm trong Menu -> Anh hùng, không trỏ nhầm vào Sự kiện
            outXY[0] = 360; outXY[1] = 48;
            return true;
        }

        switch (qt) {
            case QTYPE_BUILD:
                outXY[0] = 46; outXY[1] = 270; return true;
            case Q_END: return false;
            case Q_NEXT:
                if (z+1 >= DataStore.zoneCount) return false;
                outXY[0] = 926; outXY[1] = exitY; return true;
            case Q_CHEST:
                outXY[0] = DataStore.routes[z*8+6]; outXY[1] = DataStore.routes[z*8+7]; return true;
            case Q_ELITE:
                for (int i=0;i<MAX_MOBS;i++) if (elite[i] && mobAlive[i] &&
                        (DataStore.zoneElites[z] & (i < 12 ? 1 : 2)) == 0) {
                    outXY[0] = mobX[i]; outXY[1] = mobY[i]; return true;
                }
                return false;
            case QTYPE_RESCUE:
                for (int p = 0; p < propCount; p++) {
                    if (propKind[p] == 14 && propRespawn[p] == 0) { outXY[0] = propX[p]; outXY[1] = propY[p]; return true; }
                }
                break;
            case QTYPE_CHOP: {
                int bestP = -1, bestD = 99999;
                for (int p = 0; p < propCount; p++) {
                    if (propKind[p] <= 5 && propRespawn[p] == 0) {
                        if (DataStore.zoneInnerFogCleared[z] == 0 && propX[p] > 530) continue;
                        int d = approxDist(leaderX, leaderY, propX[p], propY[p]);
                        if (d < bestD) { bestD = d; bestP = p; }
                    }
                }
                if (bestP >= 0) { outXY[0] = propX[bestP]; outXY[1] = propY[bestP]; return true; }
                break;
            }
            case QTYPE_FOG:
                if (DataStore.zoneInnerFogCleared[z] == 0) { outXY[0] = 555; outXY[1] = bridgeY; return true; }
                if (z + 1 < DataStore.zoneCount && DataStore.zoneUnlocked[z + 1] == 0) { outXY[0] = 926; outXY[1] = exitY; return true; }
                break;
            case QTYPE_BOSS:
                if (DataStore.zoneInnerFogCleared[z] == 0) { outXY[0] = 555; outXY[1] = bridgeY; return true; }
                if (bossAlive) { outXY[0] = bossX; outXY[1] = bossY; return true; }
                break;
            case QTYPE_KILL: {
                int code = findNearestEnemyForHero(leaderX, leaderY, 9999);
                if (code >= 0 && code < MAX_MOBS) { outXY[0] = mobX[code]; outXY[1] = mobY[code]; return true; }
                break;
            }
        }
        return false;
    }

    private final int[] tmpTargetXY = new int[2];

    private static int computeDir8(int dx, int dy) {
        int adx = dx < 0 ? -dx : dx;
        int ady = dy < 0 ? -dy : dy;
        if (adx > ady * 2) return (dx >= 0) ? 0 : 4;
        if (ady > adx * 2) return (dy >= 0) ? 2 : 6;
        if (dx >= 0) return (dy >= 0) ? 1 : 7;
        return (dy >= 0) ? 3 : 5;
    }

    private int cacheLocMode = -1, cacheLocArg1 = -1, cacheLocArg2 = -1;
    private String strLocTitle = "";
    private int cacheBossHpHud = -1;
    private String cacheBossTitleRef = null;
    private String strBossHud = "";

    public String getBossHudText() {
        if (bossHp != cacheBossHpHud || activeBossTitle != cacheBossTitleRef) {
            cacheBossHpHud = bossHp;
            cacheBossTitleRef = activeBossTitle;
            strBossHud = activeBossTitle + " (" + PixFont.fmtNum(bossHp) + ")";
        }
        return strBossHud;
    }

    public String getModeLocationTitle() {
        int a1 = 0, a2 = 0;
        switch (playMode) {
            case MODE_DUNGEON:   a1 = activeDungeonIdx; a2 = dungeonWave; break;
            case MODE_RAID:
            case MODE_DEFENSE:   a1 = dungeonWave; break;
            case MODE_TOWER:     a1 = DataStore.getActiveTowerFloor(); a2 = DataStore.activeTowerType & 3; break;
            case MODE_GOLDEN:
            case MODE_WORLDBOSS: a1 = raidTimerTicks / 60; a2 = DataStore.activeWorldBoss & 1; break;
            default:             a1 = DataStore.currentZone; break;
        }
        if (playMode == cacheLocMode && a1 == cacheLocArg1 && a2 == cacheLocArg2 && strLocTitle.length() > 0) {
            return strLocTitle;
        }
        cacheLocMode = playMode;
        cacheLocArg1 = a1;
        cacheLocArg2 = a2;
        switch (playMode) {
            case MODE_DUNGEON:     strLocTitle = DataStore.dungeonName[activeDungeonIdx] + " " + dungeonWave + "/3"; break;
            case MODE_RAID:        strLocTitle = "Đột kích " + dungeonWave + "/3"; break;
            case MODE_TOWER:       strLocTitle = UIRenderer.TOWER_SHORT_NAMES[DataStore.activeTowerType & 3] + " T." + DataStore.getActiveTowerFloor(); break;
            case MODE_GOLDEN:      strLocTitle = "Kho báu " + a1 + "s"; break;
            case MODE_PET_DUNGEON: strLocTitle = "Hầm ngục thú cưng"; break;
            case MODE_COL_DUNGEON: strLocTitle = "Kho báu nữ hoàng"; break;
            case MODE_DEFENSE:     strLocTitle = "Bảo vệ Làng " + dungeonWave + "/3"; break;
            case MODE_WORLDBOSS:   strLocTitle = ((DataStore.activeWorldBoss & 1) == 1 ? "Bạch tuộc " : "Lucifer ") + a1 + "s"; break;
            case MODE_PVP:         strLocTitle = "Đấu trường 6v6"; break;
            default:               strLocTitle = DataStore.zoneName[DataStore.currentZone]; break;
        }
        return strLocTitle;
    }

    public int getDefenseTreeHpPercent() {
        if (defenseTreeMaxHp <= 0 || defenseTreeHp <= 0) return 0;
        int pct = (int) (((long) defenseTreeHp * 100L) / defenseTreeMaxHp);
        return pct < 1 ? 1 : (pct > 100 ? 100 : pct);
    }

    public String getContextPrompt() {
        if (playMode == MODE_WORLD) {
            for (int b = 0; b < bldgCount; b++) {
                if (bldgAction[b] != 0 && bldgLabel[b] != null && approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 56) {
                    int rm = bldgRoadmapSlot[b];
                    if (rm >= 4 && DataStore.townBldgBuilt[rm] == 0) {
                        return bldgBuildLabel[b];
                    }
                    return bldgLabel[b];
                }
            }
        }
        return null;
    }

    // =========================================================================
    // KẾT XUẤT ĐỒ HỌA 60 FPS TRÊN MAP PRE-PAINTED 16-BIT + BÓNG ĐỔ + 12 VFX ĐA FRAME!
    // =========================================================================
    private void renderFrame(Graphics g) {
        g.setClip(0, 0, SCREEN_W, SCREEN_H);
        boolean useSoftBarToast = (toastTicks > 0 && toastText != null && (appState == STATE_TITLE || menuState != UIRenderer.MENU_NONE || dlgActive));
        UIRenderer.activeSoftToastText = useSoftBarToast ? toastText : null;
        UIRenderer.activeSoftToastCol = toastColor;

        if (appState == STATE_TITLE) {
            UIRenderer.drawTitleScreen(g, titleCursor, tickCount);
            if (menuState == UIRenderer.MENU_HELP) {
                UIRenderer.drawActiveMenu(g, UIRenderer.MENU_HELP, this, tickCount);
            }
            UIRenderer.activeSoftToastText = null;
            return;
        }

        if (menuState != UIRenderer.MENU_NONE && menuState != UIRenderer.MENU_SETTINGS
                && menuState != UIRenderer.MENU_MOD && menuState != UIRenderer.MENU_HELP && menuState != UIRenderer.MENU_RAID_CARDS) {
            UIRenderer.drawActiveMenu(g, menuState, this, tickCount);
            UIRenderer.activeSoftToastText = null;
            return;
        }

        // Giới hạn vùng cắt thế giới đúng khung chơi (y=18..224): bỏ 14.2% overdraw sau thanh tiền & thanh mềm, chống tràn mép HUD!
        g.setClip(0, 18, SCREEN_W, 206);

        int shX = (camShakeTicks > 0) ? (((tickCount & 1) == 0 ? 2 : -2)) : 0;
        int shY = (camShakeTicks > 0) ? (((tickCount & 2) == 0 ? 2 : -2)) : 0;
        int viewCamX = camX - shX;
        int viewCamY = camY - shY;
        if (viewCamX < 0) viewCamX = 0;
        if (viewCamX > worldW - SCREEN_W) viewCamX = worldW - SCREEN_W;

        DataStore.drawTerrain(g,viewCamX,viewCamY,worldW,worldH);

        int lScreenX = leaderX - viewCamX;
        int lScreenY = leaderY - viewCamY;
        g.setColor(0x58F898);
        g.drawArc(lScreenX - 28, lScreenY - 11, 56, 24, 0, 360);

        for (int i = 0; i < MAX_AOE; i++) {
            if (aoeTimer[i] <= 0) continue;
            int ax = aoeX[i] - viewCamX, ay = aoeY[i] - viewCamY, r = aoeRadius[i];
            int hr = r >> 1;
            if (ax + r < 0 || ax - r > SCREEN_W || ay + hr < 18 || ay - hr > 226) continue;
            int innerR = (r * (aoeMaxTimer[i] - aoeTimer[i])) / aoeMaxTimer[i];
            g.setColor(0x8E1818);
            g.fillArc(ax - innerR, ay - (innerR >> 1), innerR * 2, innerR, 0, 360);
            g.setColor(((tickCount & 2) == 0) ? 0xFF3828 : 0xFFE048);
            g.drawArc(ax - r, ay - hr, r * 2, r, 0, 360);
        }

        // Y-Sorting chiều sâu 2.5D cho toàn bộ Công trình, NPC Làng, Cảnh quan, Quái, Boss & Đội hình 6 Anh hùng!
        int sc = 0;
        for (int b = 0; b < bldgCount && sc < 124; b++) {
            int sx = bldgX[b] - viewCamX, sy = bldgY[b] - viewCamY;
            if (sx > -56 && sx < 376 && sy > -36 && sy < 280) {
                sortKey[sc] = bldgY[b];
                sortRef[sc++] = (1 << 8) | b;
            }
        }
        for (int rf = 0; rf < roofCount && sc < 124; rf++) {
            int req = roofReqBldg[rf];
            if (req >= 4 && DataStore.townBldgBuilt[req] == 0) continue;
            int sx = roofX[rf] - viewCamX, sy = roofY[rf] - viewCamY;
            if (sx > -48 && sx < 368 && sy > -16 && sy < 288) {
                sortKey[sc] = roofSortY[rf];
                sortRef[sc++] = (7 << 8) | rf;
            }
        }
        for (int n = 0; n < npcCount && sc < 124; n++) {
            int rm = npcLinkSlot[n];
            if (rm >= 4 && DataStore.townBldgBuilt[rm] == 0) continue;
            int sx = npcX[n] - viewCamX, sy = npcY[n] - viewCamY;
            if (sx > -36 && sx < 356 && sy > -16 && sy < 265) {
                sortKey[sc] = npcY[n];
                sortRef[sc++] = (6 << 8) | n;
            }
        }
        for (int p = 0; p < propCount && sc < 124; p++) {
            if (propRespawn[p] > 90000) continue;
            int sx = propX[p] - viewCamX, sy = propY[p] - viewCamY;
            if (sx > -44 && sx < 364 && sy > -24 && sy < 274) {
                sortKey[sc] = propY[p];
                sortRef[sc++] = (2 << 8) | p;
            }
        }
        for (int m = 0; m < MAX_MOBS && sc < 124; m++) {
            if (!mobAlive[m]) continue;
            int sx = mobX[m] - viewCamX, sy = mobY[m] - viewCamY;
            if (sx > -40 && sx < 360 && sy > -20 && sy < 270) {
                sortKey[sc] = mobY[m];
                sortRef[sc++] = (3 << 8) | m;
            }
        }
        if (bossAlive && sc < 124) {
            int bsx = bossX - viewCamX, bsy = bossY - viewCamY;
            if (bsx > -52 && bsx < 372 && bsy > -12 && bsy < 304) {
                sortKey[sc] = bossY;
                sortRef[sc++] = (4 << 8);
            }
        }
        int lim = (playMode == MODE_TUTORIAL) ? 4 : DataStore.maxSquadSlots();
        for (int s = 0; s < lim && sc < 124; s++) {
            if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                sortKey[sc] = sqY[s];
                sortRef[sc++] = (5 << 8) | s;
            }
        }

        for (int i = 1; i < sc; i++) {
            int ky = sortKey[i], rf = sortRef[i], j = i - 1;
            while (j >= 0 && sortKey[j] > ky) {
                sortKey[j + 1] = sortKey[j];
                sortRef[j + 1] = sortRef[j];
                j--;
            }
            sortKey[j + 1] = ky;
            sortRef[j + 1] = rf;
        }

        for (int i = 0; i < sc; i++) {
            int kind = sortRef[i] >> 8;
            int idx = sortRef[i] & 0xFF;
            switch (kind) {
                case 1: drawBuildingEntity(g, idx, viewCamX, viewCamY); break;
                case 2: drawPropEntity(g, idx, viewCamX, viewCamY); break;
                case 3: drawMobEntity(g, idx, viewCamX, viewCamY); break;
                case 4: drawBossEntity(g, viewCamX, viewCamY); break;
                case 5: drawSquadHeroEntity(g, idx, viewCamX, viewCamY); break;
                case 6: drawTownNpcEntity(g, idx, viewCamX, viewCamY); break;
                case 7: drawRoofOverlay(g, idx, viewCamX, viewCamY); break;
            }
        }

        // Thú cưng 26x26 bay theo Đội trưởng ở 60 FPS & Phân thân / Đệ triệu hồi!
        for (int sm = 0; sm < MAX_SUMMONS; sm++) {
            if (sumLife[sm] <= 0) continue;
            int sx = sumX[sm] - viewCamX, sy = sumY[sm] - viewCamY;
            if (sx < -32 || sx > 352 || sy < -20 || sy > 260) continue;
            g.setColor(sumKind[sm] == 2 ? 0x58E8FF : (sumKind[sm] == 1 ? 0x58FF88 : 0xD888FF));
            g.drawArc(sx - 10, sy - 4, 20, 8, 0, 360);
            if (sumKind[sm] == 0 && sumHeroIdx[sm] >= 0) {
                Image hsh = DataStore.getHeroSheet(sumHeroIdx[sm]);
                if (hsh != null) {
                    int af = 2 + (((tickCount + sm * 3) >> 2) % 3);
                    g.drawRegion(hsh, af * 40, 0, 40, 40, Sprite.TRANS_NONE, sx - 20, sy - 37, Graphics.TOP | Graphics.LEFT);
                }
            } else {
                int col = (sumKind[sm] == 2) ? 0x48C8FF : ((sumKind[sm] == 1) ? 0x38B848 : 0xC878FF);
                g.setColor(0x140E0A);
                g.fillArc(sx - 8, sy - 18, 16, 16, 0, 360);
                g.setColor(col);
                g.fillArc(sx - 6, sy - 16, 12, 12, 0, 360);
                g.setColor(0xFFFFFF);
                g.fillRect(sx - 3, sy - 12, 2, 2);
                g.fillRect(sx + 1, sy - 12, 2, 2);
            }
        }
        if (DataStore.activePet >= 0 && playMode != MODE_TUTORIAL) {
            Image psh = DataStore.getActivePetSheet();
            if (psh != null) {
                int pf = (squadMoving ? 2 : 0) + ((tickCount >> 3) & 1);
                int px = lScreenX + (leaderFaceLeft ? 16 : -36);
                int py = lScreenY - 32 + ((tickCount >> 2) & 3);
                drawPixelShadow(g, px + 13, lScreenY - 2, 8, 3, 0x1E2818);
                g.drawRegion(psh, pf * 26, 0, 26, 26, leaderFaceLeft ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR, px, py, Graphics.TOP | Graphics.LEFT);
            }
        }

        drawVolumetricPurpleCloudFog(g, viewCamX, viewCamY);

        if (!dlgActive && getQuestTargetWorldPos(tmpTargetXY)) {
            int tdx = tmpTargetXY[0] - leaderX;
            int tdy = tmpTargetXY[1] - leaderY;
            int dist = approxDist(leaderX, leaderY, tmpTargetXY[0], tmpTargetXY[1]);
            int tsx = tmpTargetXY[0] - viewCamX;
            int tsy = tmpTargetXY[1] - viewCamY;
            if (dist > 64) {
                int d8 = computeDir8(tdx, tdy);
                UIRenderer.drawQuestArrow(g, d8, lScreenX + (tdx * 34) / dist, lScreenY - 12 + (tdy * 34) / dist);
            }
            if (tsx > 12 && tsx < 308 && tsy > 104 && tsy < 220 && (playMode != MODE_WORLD || DataStore.zoneInnerFogCleared[DataStore.currentZone]!=0 || tmpTargetXY[0]<524)) {
                UIRenderer.drawQuestArrow(g, 2, tsx, tsy - 48 - ((tickCount >> 2) & 3));
            }
        }

        // Vật phẩm rơi & Rương Trang bị 5 Phẩm chất lấp lánh trên mặt đất (cắt vùng nhìn ngoài màn hình -> 0 JNI thừa)!
        for (int i = 0; i < MAX_DROPS; i++) {
            if (drpLife[i] <= 0) continue;
            int dx = drpX[i] - viewCamX;
            int dy = drpY[i] - viewCamY - ((tickCount + i * 3) >> 2 & 3);
            if (dx < -18 || dx > 338 || dy < 8 || dy > 246) continue;
            int ic = drpIcon[i];
            if (ic >= 100 && ic <= 104) {
                int rar = ic - 100;
                g.setColor(UIRenderer.RARITY_COLORS[rar]);
                g.drawArc(dx - 11, dy - 6, 22, 10, 0, 360);
                if (DataStore.imgUiSkin != null) {
                    g.drawRegion(DataStore.imgUiSkin, rar * 28, 48, 28, 28, Sprite.TRANS_NONE, dx - 14, dy - 22, Graphics.TOP | Graphics.LEFT);
                } else {
                    UIRenderer.drawHudIcon(g, 15, dx - 7, dy - 12);
                }
            } else {
                UIRenderer.drawHudIcon(g, ic, dx - 7, dy - 10);
            }
        }

        // Đạn bay 18x18 (/vfx/proj.png — chỉ vẽ trong khung nhìn)
        for (int i = 0; i < MAX_PROJS; i++) {
            if (!prjActive[i]) continue;
            int px = prjX[i] - viewCamX, py = prjY[i] - viewCamY;
            if (px < -12 || px > 332 || py < 8 || py > 236) continue;
            if (DataStore.imgProj != null) {
                int trans = (prjVx[i] < 0) ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR;
                g.drawRegion(DataStore.imgProj, (prjSpr[i] & 7) * 18, 0, 18, 18, trans, px - 9, py - 9, Graphics.TOP | Graphics.LEFT);
            }
        }

        // 13 Dải Hiệu ứng Chiêu thức đa frame 52x52 (cắt ngoài khung nhìn TRƯỚC khi gọi getVfxStrip!)
        for (int i = 0; i < MAX_VFX; i++) {
            if (vfxLife[i] <= 0) continue;
            if (sig[i] > 0) { drawSpell(g,i,viewCamX,viewCamY); continue; }
            int vx = vfxX[i] - viewCamX, vy = vfxY[i] - viewCamY;
            if (vx < -30 || vx > 350 || vy < -10 || vy > 254) continue;
            int elapsed = vfxMaxLife[i] - vfxLife[i];
            int fIdx = (elapsed * 6) / vfxMaxLife[i];
            if (fIdx > 5) fIdx = 5;
            Image strip = DataStore.getVfxStrip(vfxStripId[i]);
            if (strip != null) {
                g.drawRegion(strip, fIdx * 52, 0, 52, 52, Sprite.TRANS_NONE, vx - 26, vy - 26, Graphics.TOP | Graphics.LEFT);
            }
            if (fIdx < 3) {
                int vr = 10 + fIdx * 8;
                g.setColor(vfxRingCol[i]);
                g.drawArc(vx - vr, vy + 8 - (vr >> 1), vr * 2, vr, 0, 360);
            }
        }

        // Hạt thời tiết & Không khí Quần xã 60 FPS (Đom đóm rừng, Bông tuyết, Tàn lửa nham thạch, Bụi vàng — 0 tốn RAM ảnh!)
        drawBiomeAmbientMotes(g);

        for (int i = 0; i < MAX_FLOATS; i++) {
            if (fltLife[i] <= 0) continue;
            int fx = fltX[i] - viewCamX, fy = fltY[i] - viewCamY;
            if (fx < -35 || fx > 355 || fy < 60 || fy > 191) continue;
            if (fx < 30) fx = 30;
            if (fx > 290) fx = 290;
            PixFont.drawCenter(g, fltTxt[i], fx, fy, fltCol[i]);
        }

        g.setClip(0, 0, SCREEN_W, SCREEN_H);
        UIRenderer.drawFieldHud(g, this);
        if (dlgActive && dlgIdx < dlgCount) {
            UIRenderer.drawDialogueBox(g, dlgIsBoss[dlgIdx], dlgPortrait[dlgIdx], dlgSpeaker[dlgIdx], dlgText[dlgIdx]);
        } else if (menuState != UIRenderer.MENU_NONE) {
            UIRenderer.drawActiveMenu(g, menuState, this, tickCount);
        } else {
            if (toastTicks > 0) drawToastOverlay(g);
            else if (questBannerTicks > 0) drawQuestBanner(g);
            else if (skillShoutCd > 0 && skillLabel != null)
                drawClampedWorldLabel(g,skillLabel,114,202,PixFont.COL_GOLD);
        }
        UIRenderer.activeSoftToastText = null;
    }

    private int cacheInnerFogKey = -1;
    private String strInnerFog = "";
    private int bridgeClearing, exitClearing;
    private static final int FOG_OPEN_TICKS = 54;

    // Mép mây lượn theo chiều sâu. Khi cổng mở, hai lớp trôi dần ra khỏi lối đi.
    private void drawFogBank(Graphics g, int wx, int wy, int cx, int cy, int remaining, boolean exit) {
        int x = wx - cx, y = wy - cy;
        if (x > 382) return;
        int progress = remaining == 0 ? 0 : FOG_OPEN_TICKS - remaining;
        int shift = progress * (progress + 44) / 18;
        if (x + shift > 410) return;
        int drift = (tickCount >> 2) & 31;
        if (drift > 16) drift = 32 - drift;
        int top = (cy - 90) / 46;
        for (int row = top; row * 46 - cy < 226; row++) {
            int sy = row * 46 - cy;
            int skew = ((row * 7) & 15) - 7;
            int dy = sy + 42 - y;
            if (dy < 0) dy = -dy;
            int open = progress > 0 ? progress * (dy > 140 ? 0 : 140 - dy) / 64 : 0;
            int sx = x - 15 + shift + open + skew;
            if (sx > 331) continue;
            g.setColor(0x3C2755);
            g.fillRect(sx + 60, sy, 260, 50);
            for (int col = 0; col < 3; col++) {
                int px = sx + col * 94 + (col == 0 ? drift/3 : -drift/3);
                if (px > 321) break;
                int py = sy + ((col & 1) * 14) + ((row & 1) == 0 ? drift/5 : -drift/5);
                g.drawImage(DataStore.fogBack,px,py,Graphics.TOP | Graphics.LEFT);
            }
        }
        for (int row = top; row * 46 - cy < 226; row++) {
            int sy = row * 46 - cy;
            int dy = sy + 42 - y;
            if (dy < 0) dy = -dy;
            int open = progress > 0 ? progress * (dy > 140 ? 0 : 140 - dy) / 64 : 0;
            int sx = x - 25 + shift + open + ((row*13)&15) - drift/2;
            if (sx > 321) continue;
            int py = sy - 6 + ((row & 1) == 0 ? -drift/3 : drift/3);
            g.drawRegion(DataStore.fogFront,0,0,136,85,(row&1)==0 ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR,
                         sx,py,Graphics.TOP | Graphics.LEFT);
        }
        if (x < -40 || x > 360 || y < 22 || y > 293) return;
        int z = DataStore.currentZone;
        boolean needBoss = exit && DataStore.zoneBossCleared[z] == 0;
        int paid = exit ? DataStore.zoneWoodFed[z+1] : DataStore.zoneInnerWoodFed[z];
        int price = exit ? DataStore.zoneFogWood[z+1] & 65535 : getInnerFogBridgeWoodReq(z);
        if (progress < 25) {
            int gx = x + (exit ? 0 : 14);
            g.drawImage(!needBoss && (paid > 0 || progress > 0 || DataStore.wood >= price) ?
                       DataStore.gateOn : DataStore.gateOff, gx-26,y-56-progress*2,Graphics.TOP | Graphics.LEFT);
        }
        if (remaining > 0) return;
        int bx = x > 268 ? 268 : x < 56 ? 56 : x;
        int by = y-79;
        if (by < 59) by = y+14;
        if (by > 183) by = 183;
        UIRenderer.drawWoodSlot(g,bx-46,by,92,19,true);
        if (needBoss) {
            PixFont.drawCenter(g,"Hạ trùm",bx,by+2,PixFont.COL_GOLD);
        } else {
            int key = (paid<<16) | price;
            if (cacheInnerFogKey != key) {
                cacheInnerFogKey = key;
                strInnerFog = paid + "/" + price;
            }
            UIRenderer.drawHudIcon(g,3,bx-42,by+2);
            PixFont.drawCenterClipped(g,strInnerFog,bx+9,by+2,68,
                    DataStore.wood >= price-paid ? PixFont.COL_GREEN : PixFont.COL_RED);
        }
    }

    private void drawVolumetricPurpleCloudFog(Graphics g, int cx, int cy) {
        int z = DataStore.currentZone;
        if (playMode != MODE_WORLD || z == 0) return;
        if (DataStore.zoneInnerFogCleared[z] == 0 || bridgeClearing > 0)
            drawFogBank(g,558,bridgeY,cx,cy,bridgeClearing,false);
        if (z+1 < DataStore.zoneCount && (DataStore.zoneUnlocked[z+1] == 0 || exitClearing > 0))
            drawFogBank(g,931,exitY,cx,cy,exitClearing,true);
    }


    private void drawBiomeAmbientMotes(Graphics g) {
        if (!motesReady) {
            motesReady = true;
            for (int i = 0; i < MAX_MOTES; i++) {
                moteX[i] = (i * 29 + 17) % 316;
                moteY[i] = 22 + ((i * 43 + 11) % 196);
            }
        }
        int colA, colB, dxStep, dyStep;
        switch (activeMapId) {
            case 4: // Tuyết rơi trắng xóa vùng Băng giá
                colA = 0xFFFFFF; colB = 0xB8E8FF; dxStep = -1; dyStep = 1; break;
            case 5: // Tàn lửa nham thạch bay lên ở Xiềng xích rồng lửa
            case 7:
                colA = 0xFF7824; colB = 0xFFE458; dxStep = 0; dyStep = -1; break;
            case 2: // Bào tử đầm lầy xanh lục
                colA = 0x68FF98; colB = 0xC8FF78; dxStep = 0; dyStep = -1; break;
            case 3:
            case 9: // Bụi kim sa & Hào quang Núi Vàng
                colA = 0xFFF278; colB = 0xFFB828; dxStep = 1; dyStep = 0; break;
            case 6:
            case 8: // Tinh tú ma pháp tím-vàng Đấu trường & Huyết nguyệt
                colA = 0xE488FF; colB = 0xFFE878; dxStep = 0; dyStep = -1; break;
            default: // Đom đóm vàng & Cánh hoa đào bay nhẹ ở Làng Caerleon / Thảo nguyên
                colA = 0xFFF488; colB = 0xFFB8D0; dxStep = ((tickCount >> 5) & 1) == 0 ? 1 : 0; dyStep = -1; break;
        }
        boolean stepNow = ((tickCount & 1) == 0);
        for (int i = 0; i < MAX_MOTES; i++) {
            if (stepNow) {
                moteX[i] += dxStep + (((i + (tickCount >> 4)) & 3) == 0 ? 1 : (((i + (tickCount >> 4)) & 3) == 2 ? -1 : 0));
                moteY[i] += dyStep;
                if (moteX[i] < 2) moteX[i] = 316;
                else if (moteX[i] > 317) moteX[i] = 3;
                if (moteY[i] < 20) moteY[i] = 218;
                else if (moteY[i] > 219) moteY[i] = 21;
            }
            if (((tickCount + i * 5) & 15) < 12) {
                g.setColor((i & 1) == 0 ? colA : colB);
                g.fillRect(moteX[i], moteY[i], 2, 2);
            }
        }
    }

    private final int[] cacheTownWoodFed = { -1, -1, -1, -1, -1, -1, -1, -1 };
    private final String[] strTownWoodProg = new String[8];

    private void drawBuildingEntity(Graphics g, int b, int cx, int cy) {
        if (bldgAction[b] == -2 && (DataStore.zoneUnlocked[DataStore.currentZone+1] == 0 || exitClearing > 30)) return;
        int sx = bldgX[b] - cx;
        int sy = bldgY[b] - cy;
        int rm = bldgRoadmapSlot[b];
        boolean unbuilt = (rm >= 4 && rm < 8 && DataStore.townBldgBuilt[rm] == 0);
        int sp = unbuilt ? 11 : ((((tickCount >> 4) & 1) == 0) ? bldgSpr0[b] : bldgSpr1[b]);
        boolean near = approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 62;

        if (bldgIsTown[b]) {
            Image sh = DataStore.getTownBldgSheet();
            if (sh != null) {
                g.drawRegion(sh, (sp % 6) * 76, (sp / 6) * 76, 76, 76, Sprite.TRANS_NONE, sx - 38, sy - 68, Graphics.TOP | Graphics.LEFT);
            }
            if (unbuilt) {
                int req = DataStore.TOWN_BLDG_WOOD_REQ[rm];
                int fed = DataStore.townBldgWoodFed[rm];
                if (fed != cacheTownWoodFed[rm] || strTownWoodProg[rm] == null) {
                    cacheTownWoodFed[rm] = fed;
                    strTownWoodProg[rm] = fed + "/" + req;
                }
                UIRenderer.drawWoodSlot(g, sx - 28, sy - 44, 56, 17, near);
                UIRenderer.drawHudIcon(g, 3, sx - 24, sy - 42);
                PixFont.draw(g, strTownWoodProg[rm], sx - 8, sy - 42, DataStore.wood >= (req - fed) ? PixFont.COL_GREEN : PixFont.COL_RED);
            }
            if (playMode == MODE_DEFENSE && bldgAction[b] == -1 && defenseTreeMaxHp > 0) {
                drawMiniHpBar(g, sx - 28, sy - 74, 56, defenseTreeHp, defenseTreeMaxHp, defenseTreeHp * 3 > defenseTreeMaxHp ? 0x48F878 : 0xFF4030);
            }
            if (near && bldgLabel[b] != null) {
                drawClampedWorldLabel(g, bldgLabel[b], sx, sy - (unbuilt ? 62 : 76), PixFont.COL_GOLD);
            }
        } else {
            Image sh = DataStore.getFieldBldgSheet();
            if (sh != null) {
                g.drawRegion(sh, (sp % 6) * 60, (sp / 6) * 60, 60, 60, Sprite.TRANS_NONE, sx - 30, sy - 54, Graphics.TOP | Graphics.LEFT);
            }
            if (near && bldgLabel[b] != null) {
                drawClampedWorldLabel(g, bldgLabel[b], sx, sy - 64, PixFont.COL_GOLD);
            }
        }
    }

    /** Vẽ nhãn công trình / cổng vùng không bao giờ tràn mép màn hình hay đè HUD đỉnh (y>=58). */
    private static void drawClampedWorldLabel(Graphics g, String txt, int cx, int y, int col) {
        int half = (PixFont.stringWidth(txt) >> 1) + 4;
        if (cx < half) cx = half;
        else if (cx > SCREEN_W - half) cx = SCREEN_W - half;
        if (y < 58) y = 58;
        PixFont.drawCenter(g, txt, cx, y, col);
    }

    private void drawRoofOverlay(Graphics g, int rf, int cx, int cy) {
        if (DataStore.canopySheet == null) return;
        int sx = roofX[rf] - cx;
        int sy = roofY[rf] - cy;
        int k = roofKind[rf];
        if (k < 0 || k > 4) k = 0;
        g.drawRegion(DataStore.canopySheet, k * 76, 0, 76, 52, Sprite.TRANS_NONE, sx - 38, sy - 50, Graphics.TOP | Graphics.LEFT);
    }

    private void drawTownNpcEntity(Graphics g, int n, int cx, int cy) {
        if (DataStore.imgNpcs == null) return;
        int sx = npcX[n] - cx;
        int sy = npcY[n] - cy;
        int af = ((tickCount + n * 5) >> 4) & 3;
        g.drawRegion(DataStore.imgNpcs, af * 36, npcRow[n] * 36, 36, 36, Sprite.TRANS_NONE, sx - 18, sy - 33, Graphics.TOP | Graphics.LEFT);
    }

    private void drawPropEntity(Graphics g, int p, int cx, int cy) {
        if (DataStore.imgProps == null) return;
        int sx = propX[p] - cx + ((propShake[p] & 1) != 0 ? 2 : 0);
        int sy = propY[p] - cy;
        int kind = propKind[p];
        if (propRespawn[p] > 0) {
            kind = (kind <= 5) ? 6 : 9;
        }
        if (kind == 14) {
            g.drawRegion(DataStore.imgProps, (15 % 8) * 48, (15 / 8) * 52, 48, 52, Sprite.TRANS_NONE, sx - 24, sy - 46, Graphics.TOP | Graphics.LEFT);
            int rh = propExtra[p];
            if (rh >= 0) {
                Image hsh = DataStore.getHeroSheet(rh);
                if (hsh != null) {
                    int af = (tickCount >> 4) & 1;
                    g.drawRegion(hsh, af * 40, 0, 40, 40, Sprite.TRANS_NONE, sx - 20, sy - 42, Graphics.TOP | Graphics.LEFT);
                }
            }
            g.drawRegion(DataStore.imgProps, (14 % 8) * 48, (14 / 8) * 52, 48, 52, Sprite.TRANS_NONE, sx - 24, sy - 46, Graphics.TOP | Graphics.LEFT);
            if (playMode == MODE_TUTORIAL) {
                UIRenderer.drawHudIcon(g, 12, sx - 12, sy - 58);
                PixFont.draw(g, "1", sx + 4, sy - 58, tutKeys > 0 ? PixFont.COL_GOLD : PixFont.COL_RED);
            } else {
                int reqM = DataStore.zoneRescueMeat[DataStore.currentZone] & 0xFFFF;
                UIRenderer.drawHudIcon(g, 2, sx - 14, sy - 58);
                PixFont.draw(g, PixFont.intStr(reqM), sx + 2, sy - 58, DataStore.meat >= reqM ? PixFont.COL_GOLD : PixFont.COL_RED);
            }
            return;
        }
        g.drawRegion(DataStore.imgProps, (kind % 8) * 48, (kind / 8) * 52, 48, 52, Sprite.TRANS_NONE, sx - 24, sy - 47, Graphics.TOP | Graphics.LEFT);
    }

    /** Bóng đổ oval pixel-art 3 dải ngang (nhanh gấp 15-25x fillArc trên Symbian CFbsBitGc ARM11, nét chuẩn pixel art!). */
    private static void drawPixelShadow(Graphics g, int cx, int cy, int rx, int ry, int col) {
        g.setColor(col);
        int innerX = (rx * 3) >> 2;
        int midY = ry > 2 ? (ry - 2) : 1;
        g.fillRect(cx - innerX, cy - ry, innerX << 1, ry << 1);
        g.fillRect(cx - rx, cy - midY, rx << 1, midY << 1);
    }

    private void drawMobEntity(Graphics g, int m, int cx, int cy) {
        int sx = mobX[m] - cx, sy = mobY[m] - cy;
        drawPixelShadow(g, sx, sy - 1, 10, 3, 0x1E2618);
        if (elite[m]) {
            g.setColor(0xFFC041);
            g.drawArc(sx - 17, sy - 7, 34, 11, 0, 360);
            g.setColor(0x7A2616);
            g.fillRect(sx - 8, sy - 47, 17, 7);
            g.setColor(0xFFDC58);
            g.fillRect(sx - 6, sy - 44, 13, 3);
            for (int i = -1; i <= 1; i++) g.fillRect(sx + i * 6 - 1, sy - 48, 3, 5);
        }
        int trans = mobFaceLeft[m] ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR;
        if (mobIsBotHero[m]) {
            Image sh = DataStore.getHeroSheet(mobType[m]);
            int af = (mobAtkAnim[m] > 0) ? (5 + ((mobAtkAnim[m] >> 2) % 3)) : (mobMoving[m] != 0 ? (2 + ((tickCount >> 2) % 3)) : ((tickCount >> 4) & 1));
            if (sh != null) g.drawRegion(sh, af * 40, 0, 40, 40, trans, sx - 20, sy - 37, Graphics.TOP | Graphics.LEFT);
            drawMiniHpBar(g, sx - 12, sy - 41, 24, mobHp[m], mobMaxHp[m], 0xE83838);
        } else {
            Image sh = DataStore.getEnemySheet(mobType[m]);
            int af = (mobAtkAnim[m] > 0) ? (4 + ((mobAtkAnim[m] >> 3) & 1)) : (mobMoving[m] != 0 ? (2 + (((tickCount + m * 3) >> 3) & 1)) : (((tickCount + m * 3) >> 4) & 1));
            if (sh != null) g.drawRegion(sh, af * 36, 0, 36, 36, trans, sx - 18, sy - 33, Graphics.TOP | Graphics.LEFT);
            if (mobHitFlash[m] > 0) {
                g.setColor(0xFFFFA8);
                g.drawArc(sx - 12, sy - 26, 24, 24, 0, 360);
            }
            drawMiniHpBar(g, sx - 11, sy - 37, 22, mobHp[m], mobMaxHp[m], 0xE83838);
        }
        drawStatusMarks(g, sx, sy - 44, mobStunT[m] > 0, mobCurseT[m] > 0, mobFreezeT[m] > 0, mobDotT[m] > 0 ? mobDotKind[m] : 0);
    }

    /** Sao choáng + Nguyền tím + Tinh thể Băng lam + Giọt Cháy/Độc/Chảy máu trên đầu địch (0 cấp phát). */
    private void drawStatusMarks(Graphics g, int cx, int cy, boolean stun, boolean curse, boolean freeze, int dotKind) {
        if (stun) {
            int a = (tickCount * 12) % 360;
            for (int k = 0; k < 3; k++) {
                int ang = a + k * 120;
                int px = cx + (COS8[(ang / 45) & 7] * 8) / 16;
                int py = cy + (SIN8[(ang / 45) & 7] * 3) / 16;
                g.setColor(0xFFE840);
                g.fillRect(px - 1, py - 1, 3, 3);
                g.setColor(0xFFFFFF);
                g.fillRect(px, py, 1, 1);
            }
        }
        int bob = (tickCount >> 3) & 1;
        if (curse) {
            g.setColor(0x2A0838);
            g.fillRect(cx + 9, cy - 3 + bob, 5, 5);
            g.setColor(0xC050FF);
            g.fillRect(cx + 10, cy - 2 + bob, 3, 3);
        }
        if (freeze) {
            g.setColor(0x104060);
            g.fillRect(cx - 14, cy - 3 + bob, 5, 5);
            g.setColor(0x68F0FF);
            g.fillRect(cx - 13, cy - 2 + bob, 3, 3);
        }
        if (dotKind > 0) {
            int dc = (dotKind == 1) ? 0xFF7820 : ((dotKind == 2) ? 0x58F868 : 0xFF2838);
            g.setColor(0x1A0A08);
            g.fillRect(cx - 2, cy - 6 - bob, 5, 5);
            g.setColor(dc);
            g.fillRect(cx - 1, cy - 5 - bob, 3, 3);
        }
    }

    private static final int[] COS8 = { 16, 11, 0, -11, -16, -11, 0, 11 };
    private static final int[] SIN8 = { 0, 11, 16, 11, 0, -11, -16, -11 };

    private void drawBossEntity(Graphics g, int cx, int cy) {
        int sx = bossX - cx, sy = bossY - cy;
        drawPixelShadow(g, sx, sy - 1, 24, 6, 0x181412);
        Image sh = DataStore.getBossSheet(bossIdx);
        int af = (bossAtkAnim > 0) ? (4 + ((bossAtkAnim >> 3) & 1)) : (bossMoving != 0 ? (2 + ((tickCount >> 3) & 1)) : ((tickCount >> 4) & 1));
        int trans = bossFaceLeft ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR;
        if (sh != null) g.drawRegion(sh, af * 72, 0, 72, 72, trans, sx - 36, sy - 68, Graphics.TOP | Graphics.LEFT);
        if (bossHitFlash > 0) {
            g.setColor(0xFFFFB0);
            g.drawArc(sx - 26, sy - 54, 52, 46, 0, 360);
        }
        drawMiniHpBar(g, sx - 26, sy - 73, 52, bossHp, bossMaxHp, 0xFF8C20);
        drawStatusMarks(g, sx, sy - 80, bossStunT > 0, bossCurseT > 0, bossFreezeT > 0, bossDotT > 0 ? bossDotKind : 0);
    }

    private void drawSquadHeroEntity(Graphics g, int s, int cx, int cy) {
        int hi = sqHeroIdx[s];
        int sx = sqX[s] - cx, sy = sqY[s] - cy;
        int visRar = DataStore.getHeroVisualRarity(hi);
        // Hào quang chân rực rỡ phân tầng cho tướng VIP Thần thoại Lv.71..80 & Huyền thoại!
        if (visRar >= 4) {
            boolean fl = ((tickCount >> 2) & 1) == 0;
            g.setColor(fl ? 0xFFF064 : 0xFF4420);
            g.drawArc(sx - 15, sy - 6, 30, 11, 0, 360);
            g.setColor(fl ? 0xFF5828 : 0xFFD030);
            g.drawArc(sx - 12, sy - 4, 24, 8, 0, 360);
        } else if (visRar == 3) {
            g.setColor(0xE8B828);
            g.drawArc(sx - 12, sy - 5, 24, 8, 0, 360);
        } else {
            drawPixelShadow(g, sx, sy - 1, 10, 3, 0x1C2816);
        }
        Image sh = DataStore.getHeroSheet(hi);
        int trans = sqFaceLeft[s] ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR;
        // Vòng trạng thái dưới chân: đỏ = Khiêu khích, lam = Giáp cả đội, cam = Cuồng nộ / Công cả đội
        if (sqTauntT[s] > 0) {
            g.setColor(((tickCount >> 2) & 1) == 0 ? 0xFF3030 : 0xB01010);
            g.drawArc(sx - 17, sy - 7, 34, 13, 0, 360);
            g.drawArc(sx - 16, sy - 6, 32, 11, 0, 360);
        } else if (teamDefT > 0) {
            g.setColor(0x58B8FF);
            g.drawArc(sx - 15, sy - 6, 30, 11, 0, 360);
        }
        if (sqRageT[s] > 0 || teamAtkT > 0) {
            g.setColor(((tickCount >> 2) & 1) == 0 ? 0xFF9020 : 0xFFD040);
            g.drawArc(sx - 13, sy - 5, 26, 9, 0, 360);
        }
        if (sqShield[s] > 0) {
            g.setColor(0x78F0FF);
            g.drawArc(sx - 18, sy - 8, 36, 14, 0, 360);
        }
        if (playMode == MODE_PVP) {
            g.setColor(UIRenderer.PVP_BUFF_COLORS[DataStore.getPvpSlotBuff(s)]);
            g.drawArc(sx - 16, sy - 6, 32, 12, 0, 360);
        }
        if (sh != null) g.drawRegion(sh, (sqAnimFrame[s] & 7) * 40, 0, 40, 40, trans, sx - 20, sy - 37, Graphics.TOP | Graphics.LEFT);
        if (visRar >= 4 && s == 0 && DataStore.imgUiSkin != null) {
            g.drawRegion(DataStore.imgUiSkin, 20, 120, 16, 16, Sprite.TRANS_NONE, sx - 8, sy - 55 - ((tickCount >> 3) & 1), Graphics.TOP | Graphics.LEFT);
        }
        drawMiniHpBar(g, sx - 12, sy - 41, 24, sqHp[s], sqMaxHp[s], visRar >= 4 ? 0xFFB830 : (s == 0 ? 0x48F878 : 0x48C8FF));
        if (sqShield[s] > 0 && sqMaxHp[s] > 0) {
            int sw = (int) (((long) sqShield[s] * 22L) / sqMaxHp[s]);
            if (sw > 22) sw = 22;
            if (sw > 0) { g.setColor(0x88F4FF); g.fillRect(sx - 11, sy - 42, sw, 1); }
        }
    }

    private static void drawMiniHpBar(Graphics g, int x, int y, int w, int hp, int maxHp, int col) {
        if (maxHp <= 0) return;
        g.setColor(0x0E0A08);
        g.fillRect(x, y, w, 4);
        int fw = (int) (((long) hp * (w - 2)) / maxHp);
        if (fw < 0) fw = 0;
        if (fw > w - 2) fw = w - 2;
        g.setColor(col);
        g.fillRect(x + 1, y + 1, fw, 2);
    }

    private void drawToastOverlay(Graphics g) {
        if (toastTicks <= 0 || toastText == null) return;
        // Đặt hộp thông báo ở y=201 (khi mở Menu) hoặc căn lệch trái tránh 4 nút nhanh (khi chiến đấu) -> KHÔNG BAO GIỜ ĐÈ THANH TIỀN TỆ ĐỈNH MÀN HÌNH!
        int rawW = PixFont.stringWidth(toastText);
        boolean inMenu = (menuState != UIRenderer.MENU_NONE);
        int maxSingleW = inMenu ? 292 : 210;
        if (rawW <= maxSingleW) {
            int tw = rawW + 16;
            int cx = inMenu ? 160 : 114;
            int tx = cx - (tw >> 1);
            if (tx < 3) tx = 3;
            int ty = inMenu ? 202 : 201;
            UIRenderer.drawWoodWindow(g, tx, ty, tw, 20);
            PixFont.drawCenter(g, toastText, tx + (tw >> 1), ty + 2, toastColor);
        } else {
            int bw = inMenu ? 306 : 220;
            int bx = inMenu ? 7 : 3;
            int ty = inMenu ? 188 : 187;
            UIRenderer.drawWoodWindow(g, bx, ty, bw, 35);
            PixFont.drawWrappedCenter(g, toastText, bx + (bw >> 1), ty + 2, bw - 12, 2, toastColor);
        }
    }

    // =========================================================================
    // ĐIỀU KHIỂN PHÍM CỨNG NOKIA E72 (QWERTY + D-PAD + PHÍM SỐ)
    // =========================================================================
    // Nokia E72 QWERTY: phím số in chung trên phím chữ, J2ME trả mã CHỮ khi không giữ Fn.
    //   R=1 T=2 Y=3 | F=4 G=5 H=6 | V=7 B=8 N=9 | M=0 U=* J=#
    // Mọi phím số đều nhận cả mã KEY_NUMx (khi giữ Fn / máy bàn phím số) lẫn mã chữ tương ứng.
    private int mapDirBit(int keyCode) {
        switch (keyCode) {
            case -1: case KEY_NUM2: case 't': case 'T': case 'w': case 'W': return BIT_UP;
            case -2: case KEY_NUM8: case 'b': case 'B': case 's': case 'S': return BIT_DOWN;
            case -3: case KEY_NUM4: case 'f': case 'F': case 'a': case 'A': return BIT_LEFT;
            case -4: case KEY_NUM6: case 'h': case 'H': case 'd': case 'D': return BIT_RIGHT;
            case KEY_NUM1: case 'r': case 'R': return BIT_UP | BIT_LEFT;
            case KEY_NUM3: case 'y': case 'Y': return BIT_UP | BIT_RIGHT;
            case KEY_NUM9: case 'n': case 'N': return BIT_DOWN | BIT_RIGHT;
        }
        try {
            int act = getGameAction(keyCode);
            if (act == UP) return BIT_UP;
            if (act == DOWN) return BIT_DOWN;
            if (act == LEFT) return BIT_LEFT;
            if (act == RIGHT) return BIT_RIGHT;
        } catch (Exception e) {}
        return 0;
    }

    private boolean isOkKey(int k) {
        if (k == -5 || k == KEY_NUM5 || k == 'g' || k == 'G' || k == 10 || k == 13 || k == ' ') return true;
        try { return getGameAction(k) == FIRE; } catch (Exception e) { return false; }
    }

    private static boolean isLeftSoft(int k)  { return k == -6 || k == -21 || k == 'q' || k == 'Q'; }
    private static boolean isRightSoft(int k) { return k == -7 || k == -22 || k == -8 || k == 8 || k == 'p' || k == 'P'; }
    private static boolean isKey1(int k)      { return k == KEY_NUM1 || k == 'r' || k == 'R'; }
    private static boolean isKey2Auto(int k)  { return k == KEY_NUM2 || k == 't' || k == 'T' || k == 'e' || k == 'E'; }
    private static boolean isKey3(int k)      { return k == KEY_NUM3 || k == 'y' || k == 'Y'; }
    private static boolean isKey7(int k)      { return k == KEY_NUM7 || k == 'v' || k == 'V'; }
    private static boolean isKey9Set(int k)   { return k == KEY_NUM9 || k == 'n' || k == 'N' || k == 'o' || k == 'O'; }
    private static boolean isAutoFarmKey(int k) { return isKey7(k); }
    private static boolean isModHotkey(int k) { return k == KEY_STAR || k == '*' || k == 'u' || k == 'U'; }
    private static boolean isVipHotkey(int k) { return k == KEY_POUND || k == '#' || k == 'j' || k == 'J'; }
    private static boolean isTeleportHotkey(int k) { return k == KEY_NUM0 || k == 'm' || k == 'M'; }
    /** Phím số làm phím chức năng trong Menu (không dùng để điều hướng con trỏ). */
    private static boolean isMenuActionDigit(int k) { return isKey1(k) || isKey3(k) || isKey7(k) || isKey9Set(k); }

    protected void keyPressed(int keyCode) {
        synchronized (stateLock) {
            keyPressedLocked(keyCode);
        }
    }

    /** Giữ phím hướng trong Menu -> con trỏ tự chạy (S60 phát keyRepeated ~10 lần/giây). */
    protected void keyRepeated(int keyCode) {
        synchronized (stateLock) {
            if (appState == STATE_PLAY && dlgActive) return;
            if (appState == STATE_PLAY && menuState == UIRenderer.MENU_NONE) return; // ngoài field dùng heldDirs
            if (isMenuActionDigit(keyCode)) return;
            if (menuState == UIRenderer.MENU_GACHA && isKey2Auto(keyCode)) return; // tránh Auto-Roll nhấp nháy 10 lần/giây khi giữ phím 2/T
            if (mapDirBit(keyCode) != 0) keyPressedLocked(keyCode);
        }
    }

    protected void keyReleased(int keyCode) {
        int dir = mapDirBit(keyCode);
        if (dir != 0) {
            synchronized (stateLock) {
                heldDirs &= ~dir;
            }
        }
    }

    private void keyPressedLocked(int keyCode) {
        if (appState == STATE_PLAY && dlgActive) {
            heldDirs = 0;
            if (isLeftSoft(keyCode) && playMode == MODE_TUTORIAL) {
                finishTutorialToCaerleon();
                return;
            }
            if (isOkKey(keyCode) || isRightSoft(keyCode)) {
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                dlgIdx++;
                if (dlgIdx >= dlgCount) {
                    boolean endTut = dlgEndTutorial;
                    clearDialogue();
                    if (endTut) finishTutorialToCaerleon();
                }
            }
            return;
        }

        int dir = mapDirBit(keyCode);
        if (appState == STATE_PLAY && menuState == UIRenderer.MENU_NONE && dir != 0) {
            heldDirs |= dir;
            return;
        }

        if (appState == STATE_TITLE) {
            if (menuState == UIRenderer.MENU_HELP) {
                if (isOkKey(keyCode) || isRightSoft(keyCode)) menuState = UIRenderer.MENU_NONE;
                return;
            }
            if ((dir & BIT_UP) != 0) { titleCursor = (titleCursor + 3) % 4; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
            else if ((dir & BIT_DOWN) != 0) { titleCursor = (titleCursor + 1) % 4; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
            else if (isRightSoft(keyCode)) midlet.quitGame();
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) { midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); handleTitleConfirm(); }
            return;
        }

        if (playMode == MODE_TUTORIAL && menuState == UIRenderer.MENU_NONE) {
            if (isLeftSoft(keyCode)) finishTutorialToCaerleon();
            return;
        }

        if (menuState == UIRenderer.MENU_NONE) {
            heldDirs = 0;
            if (isLeftSoft(keyCode)) {
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                openMenuByCode(UIRenderer.MENU_GACHA);
            } else if (isRightSoft(keyCode)) {
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                openMenuByCode(UIRenderer.MENU_HUB);
            } else if (isAutoFarmKey(keyCode)) {
                cycleAutoFarmMode();
            } else if (isModHotkey(keyCode)) {
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                openMenuByCode(UIRenderer.MENU_MOD);
            } else if (isVipHotkey(keyCode)) {
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                openMenuByCode(UIRenderer.MENU_VIP_SHOP);
            } else if (isTeleportHotkey(keyCode)) {
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                openMenuByCode(UIRenderer.MENU_ROADMAP);
            } else if (isOkKey(keyCode)) {
                handleFieldOkButton();
            }
            return;
        }

        int menuDir = isMenuActionDigit(keyCode) ? 0 : dir;
        handleMenuInput(keyCode, menuDir);
    }

    private void handleTitleConfirm() {
        switch (titleCursor) {
            case 0:
                if (!DataStore.loadGame()) {
                    showToast("Chưa có dữ liệu lưu", PixFont.COL_RED);
                    return;
                }
                DataStore.freeLogoImage();
                loadWorldZone(DataStore.currentZone, 0);
                appState = STATE_PLAY;
                break;
            case 1:
                UIRenderer.gachaReady = false;
                UIRenderer.gachaMult = 1;
                UIRenderer.wheelSpinTicks = 0;
                DataStore.resetNewGame(false);
                DataStore.freeLogoImage();
                appState = STATE_PLAY;
                startTutorialPrologue();
                break;
            case 2:
                menuState = UIRenderer.MENU_HELP;
                break;
            case 3:
                midlet.quitGame();
                break;
        }
    }

    private void handleFieldOkButton() {
        if (playMode == MODE_WORLD) {
            for (int b = 0; b < bldgCount; b++) {
                if (approxDist(leaderX, leaderY, bldgX[b], bldgY[b]) <= 58) {
                    int rm = bldgRoadmapSlot[b];
                    if (rm >= 4 && rm < 8 && DataStore.townBldgBuilt[rm] == 0) {
                        int need = DataStore.TOWN_BLDG_WOOD_REQ[rm] - DataStore.townBldgWoodFed[rm];
                        if (DataStore.wood >= need) {
                            DataStore.wood -= need;
                            DataStore.townBldgWoodFed[rm] = DataStore.TOWN_BLDG_WOOD_REQ[rm];
                            DataStore.townBldgBuilt[rm] = 1;
                            DataStore.totalBuilds++;
                            spawnVfx(9,  bldgX[b], bldgY[b] - 20, 0xFFE468);
                            spawnVfx(10, bldgX[b], bldgY[b] - 28, 0x58FF98);
                            triggerScreenShake(9);
                            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                            advanceQuest(QTYPE_BUILD, 1);
                            DataStore.saveGame();
                            showToast("Hoàn thành xây: " + bldgLabel[b] + "!", PixFont.COL_GOLD);
                        } else {
                            showToast("Cần thêm " + (need - DataStore.wood) + " Gỗ để xây " + bldgLabel[b], PixFont.COL_RED);
                        }
                        return;
                    }
                    int act = bldgAction[b];
                    if (act > 0) {
                        midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                        openMenuByCode(act);
                        return;
                    } else if (act == -1) {
                        healEntireSquad();
                        spawnVfx(4, leaderX, leaderY - 12, 0x58FF98);
                        midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                        showToast("Đã hồi phục toàn đội", PixFont.COL_GREEN);
                        return;
                    } else if (act == -5) {
                        midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                        openMenuByCode(UIRenderer.MENU_MINE);
                        UIRenderer.mineTab = 2;
                        UIRenderer.mineCursor = DataStore.currentZone >= 15 ? 5 : 0;
                        return;
                    } else if (act == -4) {
                        int nxt = (DataStore.currentZone + 1 < DataStore.zoneCount) ? (DataStore.currentZone + 1) : 1;
                        if (!canLeaveTown()) return;
                        DataStore.zoneUnlocked[nxt] = 1;
                        loadWorldZone(nxt, 0);
                        return;
                    } else if (act == -3 && DataStore.currentZone > 0) {
                        int pz = DataStore.currentZone - 1;
                        loadWorldZone(pz, DataStore.isTownZone(pz) ? 1 : 2);
                        return;
                    } else if (act == -2) {
                        int z = DataStore.currentZone;
                        if (z + 1 < DataStore.zoneCount && DataStore.zoneUnlocked[z + 1] != 0) {
                            loadWorldZone(z + 1, 0);
                            return;
                        }
                    } else if (act <= -10) {
                        startDungeonMode(-(act + 10));
                        return;
                    }
                }
            }
        }
        if (playMode != MODE_WORLD || campHealCd > 0) return;
        campHealCd = 360;
        int maxS = DataStore.maxSquadSlots();
        for (int s = 0; s < maxS; s++) {
            if (sqHeroIdx[s] >= 0 && sqHp[s] > 0) {
                sqHp[s] += sqMaxHp[s] / 4;
                if (sqHp[s] > sqMaxHp[s]) sqHp[s] = sqMaxHp[s];
            }
        }
        spawnVfx(4, leaderX, leaderY - 10, 0x58FF98);
    }

    private void openMenuByCode(int code) {
        toastTicks = 0;
        UIRenderer.gachaAutoMode = 0;
        UIRenderer.medalShopOpen = false;
        if (code == UIRenderer.MENU_GACHA) UIRenderer.ensureGachaRolled(rng);
        if (code == UIRenderer.MENU_ROSTER) UIRenderer.rebuildRosterList();
        if (code == UIRenderer.MENU_ROADMAP) {
            int w = DataStore.zoneWorld[DataStore.currentZone] - 1;
            if (w < 0) w = 0;
            UIRenderer.teleWorldTab = w;
            UIRenderer.teleCursor = DataStore.currentZone - UIRenderer.getWorldZoneStart(w);
        }
        menuState = code;
    }

    private void handleMenuInput(int keyCode, int dir) {
        if (menuState == UIRenderer.MENU_GACHA) {
            if (UIRenderer.gachaSpinTicks > 0 && !isKey2Auto(keyCode) && !isKey3(keyCode)) {
                if (!isRightSoft(keyCode)) return;
                UIRenderer.finishSpin(this,rng);
            }
            if (UIRenderer.gachaBurstTicks > 0 && !isKey2Auto(keyCode) && !isKey3(keyCode)) {
                if (isOkKey(keyCode)) { UIRenderer.closeReveal(rng); return; }
                if (!isRightSoft(keyCode)) return;
            }
        }
        if (menuState == UIRenderer.MENU_RAID_CARDS) {
            if ((dir & BIT_LEFT) != 0) UIRenderer.raidCardCursor = (UIRenderer.raidCardCursor + 2) % 3;
            else if ((dir & BIT_RIGHT) != 0) UIRenderer.raidCardCursor = (UIRenderer.raidCardCursor + 1) % 3;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) applyRaidCardChoice(UIRenderer.raidCardCursor);
            return;
        }

        if (isModHotkey(keyCode)) {
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            if (menuState == UIRenderer.MENU_MOD) closeMenuToGameplay();
            else menuState = UIRenderer.MENU_MOD;
            return;
        }
        if (isVipHotkey(keyCode) && menuState != UIRenderer.MENU_VIP_SHOP) {
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            openMenuByCode(UIRenderer.MENU_VIP_SHOP);
            return;
        }
        if (isTeleportHotkey(keyCode) && menuState != UIRenderer.MENU_ROADMAP) {
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            openMenuByCode(UIRenderer.MENU_ROADMAP);
            return;
        }

        switch (menuState) {
            case UIRenderer.MENU_HUB:
                if (isKey9Set(keyCode)) {
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    menuState = UIRenderer.MENU_SETTINGS;
                } else if ((dir & BIT_LEFT) != 0) {
                    UIRenderer.hubCursor = (UIRenderer.hubCursor + 11) % 12;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_RIGHT) != 0) {
                    UIRenderer.hubCursor = (UIRenderer.hubCursor + 1) % 12;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_UP) != 0) {
                    UIRenderer.hubCursor = (UIRenderer.hubCursor + 8) % 12;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_DOWN) != 0) {
                    UIRenderer.hubCursor = (UIRenderer.hubCursor + 4) % 12;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if (isRightSoft(keyCode)) {
                    closeMenuToGameplay();
                } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    openMenuByCode(UIRenderer.MENU_ROSTER + UIRenderer.hubCursor);
                }
                break;

            case UIRenderer.MENU_ROSTER: {
                UIRenderer.rebuildRosterList();
                if ((dir & BIT_LEFT) != 0) {
                    UIRenderer.rosterTab = (UIRenderer.rosterTab + 2) % 3;
                    UIRenderer.rosterPos = 0;
                    UIRenderer.rebuildRosterList();
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_RIGHT) != 0) {
                    UIRenderer.rosterTab = (UIRenderer.rosterTab + 1) % 3;
                    UIRenderer.rosterPos = 0;
                    UIRenderer.rebuildRosterList();
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_UP) != 0 && UIRenderer.rosterViewCount > 0) {
                    UIRenderer.rosterPos = (UIRenderer.rosterPos + UIRenderer.rosterViewCount - 1) % UIRenderer.rosterViewCount;
                } else if ((dir & BIT_DOWN) != 0 && UIRenderer.rosterViewCount > 0) {
                    UIRenderer.rosterPos = (UIRenderer.rosterPos + 1) % UIRenderer.rosterViewCount;
                } else if (isRightSoft(keyCode)) {
                    DataStore.freeMenuAssets();
                    menuState = UIRenderer.MENU_HUB;
                } else if (isKey3(keyCode)) {
                    DataStore.autoAssignBestSquad();
                    UIRenderer.rebuildRosterList();
                    syncSquadFromData();
                    healEntireSquad();
                    midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                    showToast("Đã xếp đội hình mạnh nhất!", PixFont.COL_GOLD);
                } else if (UIRenderer.rosterViewCount > 0) {
                    int h = UIRenderer.getSelectedRosterHero();
                    if (isOkKey(keyCode)) upgradeHeroStep(h, false);
                    else if (isKey1(keyCode)) upgradeHeroStep(h, true);
                    else if (isLeftSoft(keyCode) && DataStore.heroLv[h] > 0) {
                        toggleHeroInSquad(h);
                        UIRenderer.rebuildRosterList();
                        midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    }
                }
                break;
            }

            case UIRenderer.MENU_GACHA:
                if (isRightSoft(keyCode)) {
                    if (UIRenderer.gachaAutoMode > 0) {
                        UIRenderer.gachaAutoMode = 0;
                        showToast("Đã tắt Auto Roll", PixFont.COL_WHITE);
                    } else {
                        closeMenuToGameplay();
                    }
                    return;
                }
                if (isKey2Auto(keyCode) || isKey3(keyCode)) {
                    UIRenderer.gachaAutoMode = (UIRenderer.gachaAutoMode + 1) & 3;
                    UIRenderer.gachaAutoDelay = 2;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    showToast(UIRenderer.AUTO_ROLL_MODES[UIRenderer.gachaAutoMode], PixFont.COL_GOLD);
                    return;
                }
                if (isKey1(keyCode)) {
                    UIRenderer.gachaMult = (UIRenderer.gachaMult % 3) + 1;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    return;
                }
                if (UIRenderer.gachaAutoMode != 0) return;
                if (isLeftSoft(keyCode)) {
                    UIRenderer.tryPayRefreshBoard(this, rng, true);
                } else if (isOkKey(keyCode)) {
                    int cost = UIRenderer.getNextGachaCostAmount();
                    if (UIRenderer.isNextGachaCostGold()) {
                        if (DataStore.gold < cost) showToast("Không đủ Vàng", PixFont.COL_RED);
                        else { DataStore.gold -= cost; UIRenderer.startSingleGachaSpin(rng); }
                    } else {
                        if (DataStore.gems < cost) showToast("Không đủ Kim cương", PixFont.COL_RED);
                        else { DataStore.gems -= cost; UIRenderer.startSingleGachaSpin(rng); }
                    }
                }
                break;

            case UIRenderer.MENU_BAG:
                handleBagInput(keyCode, dir);
                break;

            case UIRenderer.MENU_FORGE:
                if ((dir & BIT_LEFT) != 0 || (dir & BIT_RIGHT) != 0) {
                    UIRenderer.forgeTab ^= 1;
                    UIRenderer.forgeCursor = 0;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if (isRightSoft(keyCode)) {
                    DataStore.freeMenuAssets();
                    menuState = UIRenderer.MENU_HUB;
                } else if (UIRenderer.forgeTab == 0) {
                    if ((dir & BIT_UP) != 0) UIRenderer.forgeCursor = (UIRenderer.forgeCursor + 5) % 6;
                    else if ((dir & BIT_DOWN) != 0) UIRenderer.forgeCursor = (UIRenderer.forgeCursor + 1) % 6;
                    else if (isOkKey(keyCode) || isLeftSoft(keyCode)) forgeSingleSlot(UIRenderer.forgeCursor);
                    else if (isKey1(keyCode)) forgeAllAffordable();
                } else {
                    if ((dir & BIT_UP) != 0) UIRenderer.forgeCursor = (UIRenderer.forgeCursor + 3) % 4;
                    else if ((dir & BIT_DOWN) != 0) UIRenderer.forgeCursor = (UIRenderer.forgeCursor + 1) % 4;
                    else if (isKey1(keyCode)) enhanceEquippedSlot(6);
                    else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                        int eqId = 36 + UIRenderer.forgeCursor;
                        int cCost = (UIRenderer.forgeCursor + 1) * 40;
                        if (DataStore.eqOwned[eqId] != 0) {
                            DataStore.equippedRing = eqId;
                            if (DataStore.eqSlotRarity[6] < UIRenderer.forgeCursor + 1) {
                                DataStore.eqSlotRarity[6] = (byte) (UIRenderer.forgeCursor + 1);
                            }
                            syncSquadFromData();
                            healEntireSquad();
                            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                            showToast("Đã đeo: " + DataStore.eqName[eqId], PixFont.COL_GOLD);
                        } else if (DataStore.crystal >= cCost) {
                            DataStore.crystal -= cCost;
                            DataStore.eqOwned[eqId] = 1;
                            DataStore.equippedRing = eqId;
                            DataStore.eqSlotRarity[6] = (byte) (UIRenderer.forgeCursor + 1);
                            syncSquadFromData();
                            healEntireSquad();
                            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                            showToast("Chế tác: " + DataStore.eqName[eqId], PixFont.COL_GOLD);
                        } else {
                            showToast("Không đủ Đá lục bảo", PixFont.COL_RED);
                        }
                    }
                }
                break;

            case UIRenderer.MENU_TRAINING:
                if ((dir & BIT_LEFT) != 0 || (dir & BIT_RIGHT) != 0) { UIRenderer.trainTab ^= 1; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else if (isRightSoft(keyCode)) { DataStore.freeMenuAssets(); menuState = UIRenderer.MENU_HUB; }
                else if (UIRenderer.trainTab == 0) {
                    if (isOkKey(keyCode) || isLeftSoft(keyCode)) upgradeSkillTreeBranch1(1);
                    else if (isKey1(keyCode)) upgradeSkillTreeBranch1(10);
                } else {
                    if ((dir & BIT_UP) != 0) UIRenderer.trainCursor = (UIRenderer.trainCursor + 5) % 6;
                    else if ((dir & BIT_DOWN) != 0) UIRenderer.trainCursor = (UIRenderer.trainCursor + 1) % 6;
                    else if (isOkKey(keyCode) || isLeftSoft(keyCode)) upgradeSkillTreeBranch2(UIRenderer.trainCursor);
                }
                break;

            case UIRenderer.MENU_PET:
                handlePetInput(keyCode, dir);
                break;

            case UIRenderer.MENU_ROADMAP: {
                int zLen = UIRenderer.getWorldZoneLen(UIRenderer.teleWorldTab);
                if (isKey1(keyCode)) {
                    DataStore.worldDifficultyLv = (DataStore.worldDifficultyLv % 10) + 1;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    showToast("Độ khó Thế giới: Cấp " + DataStore.worldDifficultyLv, PixFont.COL_GOLD);
                } else if ((dir & BIT_UP) != 0) {
                    UIRenderer.teleWorldTab = (UIRenderer.teleWorldTab + 2) % 3;
                    UIRenderer.teleCursor = 0;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_DOWN) != 0) {
                    UIRenderer.teleWorldTab = (UIRenderer.teleWorldTab + 1) % 3;
                    UIRenderer.teleCursor = 0;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else if ((dir & BIT_LEFT) != 0) {
                    UIRenderer.teleCursor = (UIRenderer.teleCursor + zLen - 1) % zLen;
                } else if ((dir & BIT_RIGHT) != 0) {
                    UIRenderer.teleCursor = (UIRenderer.teleCursor + 1) % zLen;
                } else if (isRightSoft(keyCode)) {
                    closeMenuToGameplay();
                } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                    int z = UIRenderer.getWorldZoneStart(UIRenderer.teleWorldTab) + UIRenderer.teleCursor;
                    if (z == DataStore.currentZone && playMode == MODE_WORLD) {
                        showToast("Đang ở tại vùng này", PixFont.COL_WHITE);
                    } else if (z != 0 && DataStore.currentZone == 0 && !canLeaveTown()) {
                    return;
                } else if (DataStore.zoneUnlocked[z] != 0) {
                        closeMenuToGameplay();
                        loadWorldZone(z, 0);
                    } else {
                        showToast("Cần mở phong ấn từ vùng trước", PixFont.COL_RED);
                    }
                }
                break;
            }

            case UIRenderer.MENU_CHALLENGE:
                handleChallengeInput(keyCode, dir);
                break;

            case UIRenderer.MENU_QUEST:
                if ((dir & BIT_LEFT) != 0) { UIRenderer.questTab = (UIRenderer.questTab + 3) & 3; UIRenderer.questCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else if ((dir & BIT_RIGHT) != 0) { UIRenderer.questTab = (UIRenderer.questTab + 1) & 3; UIRenderer.questCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else if (isRightSoft(keyCode)) { DataStore.freeMenuAssets(); menuState = UIRenderer.MENU_HUB; }
                else if (UIRenderer.questTab == 1) {
                    if ((dir & BIT_UP) != 0) UIRenderer.questCursor = (UIRenderer.questCursor + 4) % 5;
                    else if ((dir & BIT_DOWN) != 0) UIRenderer.questCursor = (UIRenderer.questCursor + 1) % 5;
                    else if (isKey1(keyCode)) {
                        boolean allDone = true;
                        for (int i = 0; i < 5; i++) if (DataStore.dailyClaimed[i] == 0) { allDone = false; break; }
                        if (allDone) {
                            for (int i = 0; i < 5; i++) { DataStore.dailyProg[i] = 0; DataStore.dailyClaimed[i] = 0; }
                            DataStore.saveGame();
                            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                            showToast("Đã làm mới Nhiệm vụ Ngày mới!", PixFont.COL_GREEN);
                        } else showToast("Hãy nhận đủ 5/5 mục để làm mới", PixFont.COL_RED);
                    } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                        int qi = UIRenderer.questCursor;
                        if (DataStore.dailyClaimed[qi] != 0) showToast("Đã nhận thưởng", PixFont.COL_WHITE);
                        else if (DataStore.dailyProg[qi] >= UIRenderer.DAILY_REQS[qi]) {
                            DataStore.dailyClaimed[qi] = 1;
                            DataStore.gems = DataStore.clampAdd(DataStore.gems, UIRenderer.DAILY_GEMS[qi]);
                            DataStore.bpExp += 50;
                            midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
                            showToast("+" + UIRenderer.DAILY_GEMS[qi] + " Kim cương", PixFont.COL_GOLD);
                        } else showToast("Chưa đủ tiến độ", PixFont.COL_RED);
                    }
                } else if (UIRenderer.questTab == 2) {
                    if ((dir & BIT_UP) != 0) UIRenderer.questCursor = (UIRenderer.questCursor + 4) % 5;
                    else if ((dir & BIT_DOWN) != 0) UIRenderer.questCursor = (UIRenderer.questCursor + 1) % 5;
                    else if (isKey1(keyCode)) {
                        boolean claimedBox = false;
                        for (int bi = 0; bi < 5; bi++) {
                            int reqP = (bi + 1) * 20;
                            if ((DataStore.weeklyBoxMask & (1 << bi)) == 0 && DataStore.weeklyPts >= reqP) {
                                DataStore.weeklyBoxMask |= (1 << bi);
                                int gGain = 100 + bi * 80;
                                DataStore.gems = DataStore.clampAdd(DataStore.gems, gGain);
                                DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, 1 + (bi / 2));
                                DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 10 + bi * 8);
                                if (bi == 4) grantRandomDroppedEquipment(4, false);
                                DataStore.saveGame();
                                midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                                showToast("Rương mốc " + reqP + "đ: +" + gGain + " KC" + (bi == 4 ? " & Đồ Đỏ!" : "!"), PixFont.COL_GOLD);
                                claimedBox = true;
                                break;
                            }
                        }
                        if (!claimedBox) {
                            if (DataStore.weeklyBoxMask == 31) {
                                for (int i = 0; i < 5; i++) { DataStore.weeklyProg[i] = 0; DataStore.weeklyClaimed[i] = 0; }
                                DataStore.weeklyPts = 0;
                                DataStore.weeklyBoxMask = 0;
                                DataStore.saveGame();
                                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                                showToast("Đã làm mới Tuần mới!", PixFont.COL_GREEN);
                            } else showToast("Cần đủ mốc 20/40/60/80/100 điểm", PixFont.COL_RED);
                        }
                    } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                        int wi = UIRenderer.questCursor;
                        if (DataStore.weeklyClaimed[wi] != 0) showToast("Đã nhận thưởng tuần", PixFont.COL_WHITE);
                        else if (DataStore.weeklyProg[wi] >= UIRenderer.WEEKLY_REQS[wi]) {
                            DataStore.weeklyClaimed[wi] = 1;
                            DataStore.weeklyPts += 20;
                            DataStore.gems = DataStore.clampAdd(DataStore.gems, UIRenderer.WEEKLY_GEMS[wi]);
                            DataStore.bpExp += 80;
                            DataStore.saveGame();
                            midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                            showToast("+20 điểm Tuần • +" + UIRenderer.WEEKLY_GEMS[wi] + " KC!", PixFont.COL_GOLD);
                        } else showToast("Chưa đủ tiến độ tuần", PixFont.COL_RED);
                    }
                } else if (UIRenderer.questTab == 3 && (isOkKey(keyCode) || isLeftSoft(keyCode))) {
                    int bpLv = 1 + (DataStore.bpExp / 100);
                    if (bpLv > 30) bpLv = 30;
                    if (DataStore.bpClaimedLv < bpLv) {
                        int diff = bpLv - DataStore.bpClaimedLv;
                        DataStore.bpClaimedLv = bpLv;
                        int gemGain = diff * (DataStore.battlePassVip != 0 ? 250 : 150);
                        DataStore.gems = DataStore.clampAdd(DataStore.gems, gemGain);
                        int mk = DataStore.findHeroByOrigId(1040);
                        if (mk >= 0) DataStore.addHeroShards(mk, diff * 15);
                        midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                        showToast("+" + gemGain + " KC & Mảnh Wukong!", PixFont.COL_GOLD);
                    } else showToast("Đã nhận hết mốc hiện tại", PixFont.COL_WHITE);
                }
                break;

            case UIRenderer.MENU_MINE:
                handleMineAndTraderInput(keyCode, dir);
                break;

            case UIRenderer.MENU_EVENT:
                handleEventsInput(keyCode, dir);
                break;

            case UIRenderer.MENU_VIP_SHOP: {
                int tabLen = (UIRenderer.shopTab == 0) ? UIRenderer.SHOP_PACK_NAMES.length : 5;
                if ((dir & BIT_LEFT) != 0) { UIRenderer.shopTab = (UIRenderer.shopTab + 2) % 3; UIRenderer.shopCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else if ((dir & BIT_RIGHT) != 0) { UIRenderer.shopTab = (UIRenderer.shopTab + 1) % 3; UIRenderer.shopCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else if ((dir & BIT_UP) != 0) UIRenderer.shopCursor = (UIRenderer.shopCursor + tabLen - 1) % tabLen;
                else if ((dir & BIT_DOWN) != 0) UIRenderer.shopCursor = (UIRenderer.shopCursor + 1) % tabLen;
                else if (isRightSoft(keyCode)) closeMenuToGameplay();
                else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                    UIRenderer.shopBoxAnimTicks = 20;
                    claimOriginalShopItem(UIRenderer.shopTab, UIRenderer.shopCursor);
                }
                break;
            }

            case UIRenderer.MENU_SETTINGS:
                if ((dir & BIT_UP) != 0) UIRenderer.setCursor = (UIRenderer.setCursor + 5) % 6;
                else if ((dir & BIT_DOWN) != 0) UIRenderer.setCursor = (UIRenderer.setCursor + 1) % 6;
                else if (isRightSoft(keyCode)) menuState = UIRenderer.MENU_HUB;
                else if (isOkKey(keyCode) || isLeftSoft(keyCode)) executeSettingsOption(UIRenderer.setCursor);
                break;

            case UIRenderer.MENU_MOD:
                if (isAutoFarmKey(keyCode)) {
                    cycleAutoFarmMode();
                } else if ((dir & BIT_UP) != 0) UIRenderer.modCursor = (UIRenderer.modCursor + 8) % 9;
                else if ((dir & BIT_DOWN) != 0) UIRenderer.modCursor = (UIRenderer.modCursor + 1) % 9;
                else if (isRightSoft(keyCode)) closeMenuToGameplay();
                else if (isOkKey(keyCode) || isLeftSoft(keyCode)) executeModOption(UIRenderer.modCursor);
                break;

            case UIRenderer.MENU_HELP:
                if (isOkKey(keyCode) || isRightSoft(keyCode)) menuState = UIRenderer.MENU_SETTINGS;
                break;

            case UIRenderer.MENU_PVP_STATS:
                if (isOkKey(keyCode) || isLeftSoft(keyCode) || isRightSoft(keyCode)) {
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    closeMenuToGameplay();
                }
                break;
        }
    }

    // -------------------------------------------------------------------------
    // XỬ LÝ TÚI ĐỒ 24 Ô (MẶC / CƯỜNG HÓA +20 / TÁCH ĐỒ / CỔ VẬT 6 SET / KHO 13 MÓN)
    // -------------------------------------------------------------------------
    private void handleBagInput(int keyCode, int dir) {
        if (isRightSoft(keyCode)) {
            DataStore.freeMenuAssets();
            menuState = UIRenderer.MENU_HUB;
            return;
        }
        if (UIRenderer.bagTab == 0) {
            if ((dir & BIT_LEFT) != 0) {
                if (UIRenderer.bagCursor == 0 || UIRenderer.bagCursor == 7 || UIRenderer.bagCursor == 15 || UIRenderer.bagCursor == 23) {
                    UIRenderer.bagTab = 2; UIRenderer.bagCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else UIRenderer.bagCursor--;
            } else if ((dir & BIT_RIGHT) != 0) {
                if (UIRenderer.bagCursor == 6 || UIRenderer.bagCursor == 14 || UIRenderer.bagCursor == 22 || UIRenderer.bagCursor == 30) {
                    UIRenderer.bagTab = 1; UIRenderer.bagCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                } else UIRenderer.bagCursor++;
            } else if ((dir & BIT_DOWN) != 0) {
                if (UIRenderer.bagCursor < 7) UIRenderer.bagCursor = 7 + UIRenderer.bagCursor;
                else if (UIRenderer.bagCursor + 8 < 31) UIRenderer.bagCursor += 8;
            } else if ((dir & BIT_UP) != 0) {
                if (UIRenderer.bagCursor >= 15) UIRenderer.bagCursor -= 8;
                else if (UIRenderer.bagCursor >= 7) {
                    int col = UIRenderer.bagCursor - 7;
                    UIRenderer.bagCursor = col > 6 ? 6 : col;
                }
            } else if (isKey1(keyCode)) {
                if (UIRenderer.bagCursor < 7) enhanceEquippedSlot(UIRenderer.bagCursor);
                else enhanceBagSlot(UIRenderer.bagCursor - 7);
            } else if (isKey7(keyCode) || keyCode == 'e' || keyCode == 'E') {
                int upg = DataStore.autoEquipBestFromBag(false);
                if (upg > 0) {
                    syncSquadFromData();
                    healEntireSquad();
                    midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                    showToast("Đã mặc tối ưu +" + upg + " món!", PixFont.COL_GOLD);
                } else {
                    showToast("Đang mặc bộ mạnh nhất!", PixFont.COL_GREEN);
                }
            } else if (isKey3(keyCode) && UIRenderer.bagCursor >= 7) {
                int bi = UIRenderer.bagCursor - 7;
                int gained = DataStore.salvageBagItem(bi);
                if (gained > 0) {
                    midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                    showToast("Tách đồ: +" + gained + " Đá CH!", PixFont.COL_GREEN);
                }
            } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                if (UIRenderer.bagCursor < 7) {
                    enhanceEquippedSlot(UIRenderer.bagCursor);
                } else {
                    int bi = UIRenderer.bagCursor - 7;
                    if (DataStore.bagEqId[bi] >= 0) {
                        int eqId = DataStore.bagEqId[bi];
                        DataStore.equipBagItem(bi);
                        syncSquadFromData();
                        healEntireSquad();
                        midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
                        showToast("Đã mặc: " + DataStore.eqName[eqId], PixFont.COL_GOLD);
                    }
                }
            }
        } else if (UIRenderer.bagTab == 1) {
            if ((dir & BIT_LEFT) != 0) { UIRenderer.bagTab = 0; UIRenderer.bagCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
            else if ((dir & BIT_RIGHT) != 0) { UIRenderer.bagTab = 2; UIRenderer.bagCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
            else if ((dir & BIT_UP) != 0) UIRenderer.bagCursor = (UIRenderer.bagCursor + DataStore.colCount - 1) % DataStore.colCount;
            else if ((dir & BIT_DOWN) != 0) UIRenderer.bagCursor = (UIRenderer.bagCursor + 1) % DataStore.colCount;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int c = UIRenderer.bagCursor;
                if (DataStore.colLv[c] >= 5) showToast("Đã đạt 5★ tối đa", PixFont.COL_GOLD);
                else if (DataStore.crystal >= 20) {
                    DataStore.crystal -= 20;
                    DataStore.colLv[c]++;
                    syncSquadFromData();
                    midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                    showToast(DataStore.colName[c] + " -> " + DataStore.colLv[c] + "★", PixFont.COL_GOLD);
                } else showToast("Không đủ Đá lục bảo", PixFont.COL_RED);
            }
        } else {
            if ((dir & BIT_LEFT) != 0) {
                if ((UIRenderer.bagCursor % 4) == 0) { UIRenderer.bagTab = 1; UIRenderer.bagCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else UIRenderer.bagCursor--;
            } else if ((dir & BIT_RIGHT) != 0) {
                if ((UIRenderer.bagCursor % 4) == 3 || UIRenderer.bagCursor == 12) { UIRenderer.bagTab = 0; UIRenderer.bagCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
                else UIRenderer.bagCursor++;
            } else if ((dir & BIT_UP) != 0 && UIRenderer.bagCursor >= 4) UIRenderer.bagCursor -= 4;
            else if ((dir & BIT_DOWN) != 0 && UIRenderer.bagCursor + 4 < 13) UIRenderer.bagCursor += 4;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int ic = UIRenderer.bagCursor;
                if (ic == 5) openMenuByCode(UIRenderer.MENU_CHALLENGE);
                else if (ic == 6) { UIRenderer.petTab = 0; openMenuByCode(UIRenderer.MENU_PET); }
                else if (ic == 7) openMenuByCode(UIRenderer.MENU_GACHA);
                else if (ic == 12) { UIRenderer.eventTab = 1; openMenuByCode(UIRenderer.MENU_EVENT); }
                else showToast("Thu thập thêm trên chiến trường!", PixFont.COL_GREEN);
            }
        }
    }

    private void enhanceEquippedSlot(int slot) {
        int eid = (slot == 6) ? DataStore.equippedRing : DataStore.equipped[slot];
        if (eid < 0) { showToast("Ô này chưa mặc trang bị", PixFont.COL_RED); return; }
        int enh = DataStore.eqSlotEnhLv[slot] & 0xFF;
        if (enh >= 20) { showToast("Đã đạt +20 Tối đa!", PixFont.COL_GOLD); return; }
        int sCost = 2 + enh * 2;
        int gCost = 150 + enh * 120;
        if (DataStore.enhStones >= sCost && DataStore.gold >= gCost) {
            DataStore.enhStones -= sCost;
            DataStore.gold -= gCost;
            DataStore.eqSlotEnhLv[slot]++;
            syncSquadFromData();
            healEntireSquad();
            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
            showToast(DataStore.eqName[eid] + " +" + DataStore.eqSlotEnhLv[slot] + "!", PixFont.COL_GOLD);
        } else showToast(DataStore.enhStones < sCost ? "Thiếu Đá cường hóa" : "Không đủ Vàng", PixFont.COL_RED);
    }

    private void enhanceBagSlot(int bi) {
        if (bi < 0 || bi >= DataStore.BAG_SIZE || DataStore.bagEqId[bi] < 0) return;
        int enh = DataStore.bagEnhLv[bi] & 0xFF;
        if (enh >= 20) { showToast("Đã đạt +20 Tối đa!", PixFont.COL_GOLD); return; }
        int sCost = 2 + enh * 2;
        int gCost = 150 + enh * 120;
        if (DataStore.enhStones >= sCost && DataStore.gold >= gCost) {
            DataStore.enhStones -= sCost;
            DataStore.gold -= gCost;
            DataStore.bagEnhLv[bi]++;
            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
            showToast(DataStore.eqName[DataStore.bagEqId[bi]] + " +" + DataStore.bagEnhLv[bi] + "!", PixFont.COL_GOLD);
        } else showToast(DataStore.enhStones < sCost ? "Thiếu Đá cường hóa" : "Không đủ Vàng", PixFont.COL_RED);
    }

    private void handlePetInput(int keyCode, int dir) {
        if ((dir & BIT_LEFT) != 0) { UIRenderer.petTab = (UIRenderer.petTab + 2) % 3; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); return; }
        if ((dir & BIT_RIGHT) != 0) { UIRenderer.petTab = (UIRenderer.petTab + 1) % 3; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); return; }
        if (isRightSoft(keyCode)) { DataStore.freeMenuAssets(); menuState = UIRenderer.MENU_HUB; return; }

        if (UIRenderer.petTab == 0) {
            int cnt = isKey1(keyCode) ? 5 : ((isOkKey(keyCode) || isLeftSoft(keyCode)) ? 1 : 0);
            if (cnt > 0) {
                if (DataStore.petEggs < cnt) { showToast("Không đủ Trứng thú cưng", PixFont.COL_RED); return; }
                DataStore.petEggs -= cnt;
                int last = 0;
                for (int k = 0; k < cnt; k++) {
                    last = (rng.nextInt() & 0x7FFFFFFF) % DataStore.petCount;
                    if (DataStore.petLv[last] < 20) DataStore.petLv[last]++;
                    if (DataStore.activePet < 0) DataStore.activePet = last;
                }
                UIRenderer.petLastHatched = last;
                UIRenderer.petHatchAnimTicks = 24;
                syncSquadFromData();
                midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                showToast("Ấp nở: " + DataStore.petName[last] + " Lv." + DataStore.petLv[last] + "!", PixFont.COL_GOLD);
            }
            return;
        }

        if ((dir & BIT_UP) != 0) UIRenderer.petCursor = (UIRenderer.petCursor + DataStore.petCount - 1) % DataStore.petCount;
        else if ((dir & BIT_DOWN) != 0) UIRenderer.petCursor = (UIRenderer.petCursor + 1) % DataStore.petCount;
        else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
            int p = UIRenderer.petCursor;
            if (UIRenderer.petTab == 1) {
                if (DataStore.petLv[p] == 0) {
                    if (DataStore.petEggs >= 2) {
                        DataStore.petEggs -= 2;
                        DataStore.petLv[p] = 1;
                        DataStore.activePet = p;
                        syncSquadFromData();
                        midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                        showToast("Sở hữu: " + DataStore.petName[p], PixFont.COL_GOLD);
                    } else showToast("Cần 2 Trứng thú cưng", PixFont.COL_RED);
                } else {
                    DataStore.activePet = p;
                    if (DataStore.petEggs >= 2 && DataStore.petLv[p] < 20) {
                        DataStore.petEggs -= 2;
                        DataStore.petLv[p]++;
                    }
                    syncSquadFromData();
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    showToast(DataStore.petName[p] + " Lv." + DataStore.petLv[p] + " đang theo sau", PixFont.COL_GREEN);
                }
            } else {
                int awk = DataStore.petAwaken[p] & 0xFF;
                int cost = (awk + 1) * 15;
                if (DataStore.petLv[p] == 0) showToast("Chưa sở hữu thú cưng này", PixFont.COL_RED);
                else if (awk >= 5) showToast("Đã đạt ★5 Tối đa", PixFont.COL_GOLD);
                else if (DataStore.crystal >= cost) {
                    DataStore.crystal -= cost;
                    DataStore.petAwaken[p]++;
                    syncSquadFromData();
                    midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                    showToast(DataStore.petName[p] + " ★" + DataStore.petAwaken[p], PixFont.COL_GOLD);
                } else showToast("Không đủ Đá lục bảo", PixFont.COL_RED);
            }
        }
    }

    private void handleChallengeInput(int keyCode, int dir) {
        if (UIRenderer.medalShopOpen) {
            if ((dir & BIT_UP) != 0) UIRenderer.medalShopCursor = (UIRenderer.medalShopCursor + 3) & 3;
            else if ((dir & BIT_DOWN) != 0) UIRenderer.medalShopCursor = (UIRenderer.medalShopCursor + 1) & 3;
            else if (isRightSoft(keyCode)) UIRenderer.medalShopOpen = false;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int c = UIRenderer.medalShopCursor;
                if (c == 0) {
                    if (DataStore.pvpMedals >= 20) { DataStore.pvpMedals -= 20; unlockPackHero(1048, 1, 30); showToast("+30 Mảnh King Arthur!", PixFont.COL_GOLD); }
                    else showToast("Cần 20 Huy chương PvP", PixFont.COL_RED);
                } else if (c == 1) {
                    if (DataStore.bossBadges >= 20) { DataStore.bossBadges -= 20; unlockPackHero(1040, 1, 30); showToast("+30 Mảnh Monkey King!", PixFont.COL_GOLD); }
                    else showToast("Cần 20 Huy hiệu Boss", PixFont.COL_RED);
                } else if (c == 2) {
                    if (DataStore.pvpMedals >= 15) { DataStore.pvpMedals -= 15; DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 40); showToast("+40 Đá thức tỉnh!", PixFont.COL_GREEN); }
                    else showToast("Cần 15 Huy chương PvP", PixFont.COL_RED);
                } else {
                    if (DataStore.bossBadges >= 25) { DataStore.bossBadges -= 25; grantRandomDroppedEquipment(4, true); }
                    else showToast("Cần 25 Huy hiệu Boss", PixFont.COL_RED);
                }
            }
            return;
        }

        int len = (UIRenderer.chalTab == 0) ? 6 : 5;
        if ((dir & BIT_LEFT) != 0) { UIRenderer.chalTab = (UIRenderer.chalTab + 2) % 3; UIRenderer.chalCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
        else if ((dir & BIT_RIGHT) != 0) { UIRenderer.chalTab = (UIRenderer.chalTab + 1) % 3; UIRenderer.chalCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
        else if ((dir & BIT_UP) != 0) UIRenderer.chalCursor = (UIRenderer.chalCursor + len - 1) % len;
        else if ((dir & BIT_DOWN) != 0) UIRenderer.chalCursor = (UIRenderer.chalCursor + 1) % len;
        else if (isRightSoft(keyCode)) { DataStore.freeMenuAssets(); menuState = UIRenderer.MENU_HUB; }
        else if (isKey1(keyCode)) {
            if (UIRenderer.chalTab == 0) DataStore.dungeonDiff = (DataStore.dungeonDiff + 1) & 3;
            else if (UIRenderer.chalTab == 1) {
                DataStore.activeTowerType = (DataStore.activeTowerType + 1) & 3;
                showToast("Chọn: " + UIRenderer.TOWER_NAMES[DataStore.activeTowerType], PixFont.COL_GOLD);
            } else if (UIRenderer.chalTab == 2) UIRenderer.medalShopOpen = true;
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
        } else if (isKey3(keyCode) && UIRenderer.chalTab == 2) {
            DataStore.activeWorldBoss = (DataStore.activeWorldBoss + 1) & 1;
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            showToast(DataStore.activeWorldBoss == 0 ? "Trùm TG 1: Ma Vương Lucifer" : "Trùm TG 2: Bạch tuộc bóng đêm", PixFont.COL_VIP);
        } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
            int idx = UIRenderer.chalCursor;
            if (UIRenderer.chalTab == 0) {
                if (idx < DataStore.dungeonCount) startDungeonMode(idx);
                else startDungeonRaidMode();
            } else if (UIRenderer.chalTab == 1) {
                if (idx == 0) startDarkTowerMode();
                else if (idx == 1) startGoldenMimicMode();
                else if (idx == 2) startSpecialTrialMode(MODE_PET_DUNGEON);
                else if (idx == 3) startSpecialTrialMode(MODE_COL_DUNGEON);
                else startSpecialTrialMode(MODE_DEFENSE);
            } else {
                if (idx == 0) startPvpArenaMode(false);
                else if (idx == 1) startPvpArenaMode(true);
                else if (idx == 2) {
                    UIRenderer.pvpOppSeed++;
                    DataStore.pvpSeason = (DataStore.pvpSeason + 1) % 6;
                    midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                    showToast("Mùa " + (DataStore.pvpSeason + 1) + " • Đã đổi đối thủ", PixFont.COL_GREEN);
                } else if (idx == 3) {
                    if (DataStore.pvpStatueLv >= 5) showToast("Đã đạt cấp tối đa", PixFont.COL_GOLD);
                    else if (DataStore.gold >= 500 && DataStore.wood >= 20) {
                        DataStore.gold -= 500; DataStore.wood -= 20;
                        DataStore.pvpStatueLv++;
                        midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                        showToast("Tượng hộ vệ kiểu " + DataStore.pvpStatueLv, PixFont.COL_GOLD);
                    } else showToast("Cần 500 Vàng + 20 Gỗ", PixFont.COL_RED);
                } else startWorldBossMode();
            }
        }
    }

    private void handleMineAndTraderInput(int keyCode, int dir) {
        if ((dir & BIT_LEFT) != 0) {
            UIRenderer.mineTab = (UIRenderer.mineTab + 2) % 3;
            UIRenderer.mineCursor = 0;
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
        } else if ((dir & BIT_RIGHT) != 0) {
            UIRenderer.mineTab = (UIRenderer.mineTab + 1) % 3;
            UIRenderer.mineCursor = 0;
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
        } else if (isRightSoft(keyCode)) {
            DataStore.freeMenuAssets();
            menuState = UIRenderer.MENU_HUB;
        } else if (UIRenderer.mineTab == 0) {
            if ((dir & BIT_UP) != 0 || (dir & BIT_DOWN) != 0) UIRenderer.mineCursor ^= 1;
            else if (isKey1(keyCode)) {
                if ((UIRenderer.mineCursor & 1) == 0) {
                    if (DataStore.goldMineLv >= 15) showToast("Mỏ Vàng đã đạt Cấp 15!", PixFont.COL_GOLD);
                    else if (DataStore.wood >= DataStore.goldMineLv * 25) {
                        DataStore.wood -= DataStore.goldMineLv * 25;
                        DataStore.goldMineLv++;
                        midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                        showToast("Mỏ Vàng lên Cấp " + DataStore.goldMineLv + "!", PixFont.COL_GOLD);
                    } else showToast("Không đủ Gỗ nâng mỏ", PixFont.COL_RED);
                } else {
                    if (DataStore.crystalMineLv >= 15) showToast("Mỏ Lục Bảo đã đạt Cấp 15!", PixFont.COL_GOLD);
                    else if (DataStore.wood >= DataStore.crystalMineLv * 30) {
                        DataStore.wood -= DataStore.crystalMineLv * 30;
                        DataStore.crystalMineLv++;
                        midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                        showToast("Mỏ Lục Bảo lên Cấp " + DataStore.crystalMineLv + "!", PixFont.COL_GREEN);
                    } else showToast("Không đủ Gỗ nâng mỏ", PixFont.COL_RED);
                }
            } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int gGain = DataStore.storedMineGold;
                int cGain = DataStore.storedMineCrystal;
                if (gGain > 0 || cGain > 0) {
                    DataStore.gold = DataStore.clampAdd(DataStore.gold, gGain);
                    DataStore.crystal = DataStore.clampAdd(DataStore.crystal, cGain);
                    DataStore.storedMineGold = 0;
                    DataStore.storedMineCrystal = 0;
                    midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
                    showToast("+" + gGain + " Vàng  +" + cGain + " Lục bảo!", PixFont.COL_GOLD);
                } else showToast("Mỏ đang khai thác, hãy chờ thêm!", PixFont.COL_WHITE);
            }
        } else if (UIRenderer.mineTab == 1) {
            if ((dir & BIT_UP) != 0) UIRenderer.mineCursor = (UIRenderer.mineCursor + UIRenderer.TRADER_COUNT - 1) % UIRenderer.TRADER_COUNT;
            else if ((dir & BIT_DOWN) != 0) UIRenderer.mineCursor = (UIRenderer.mineCursor + 1) % UIRenderer.TRADER_COUNT;
            else if (isKey1(keyCode)) {
                UIRenderer.mineCursor = (UIRenderer.mineCursor + 5) % UIRenderer.TRADER_COUNT;
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int idx = UIRenderer.mineCursor;
                if (UIRenderer.canAffordTrade(idx)) {
                    spendTradeRes(UIRenderer.TRADER_R1[idx], UIRenderer.TRADER_A1[idx]);
                    if (UIRenderer.TRADER_R2[idx] >= 0) spendTradeRes(UIRenderer.TRADER_R2[idx], UIRenderer.TRADER_A2[idx]);
                    grantTradeRes(UIRenderer.TRADER_OUT[idx], UIRenderer.TRADER_AMT[idx]);
                    midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
                    showToast("Đổi thành công!", PixFont.COL_GOLD);
                } else {
                    showToast("Không đủ tài nguyên!", PixFont.COL_RED);
                }
            }
        } else {
            if ((dir & BIT_UP) != 0) UIRenderer.mineCursor = (UIRenderer.mineCursor + DataStore.OUTPOST_COUNT - 1) % DataStore.OUTPOST_COUNT;
            else if ((dir & BIT_DOWN) != 0) UIRenderer.mineCursor = (UIRenderer.mineCursor + 1) % DataStore.OUTPOST_COUNT;
            else if (isKey1(keyCode)) {
                UIRenderer.mineCursor = (UIRenderer.mineCursor + 5) % DataStore.OUTPOST_COUNT;
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            } else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int idx = UIRenderer.mineCursor;
                if (DataStore.outpostBuilt[idx] != 0) {
                    showToast("Công trình đã xây xong!", PixFont.COL_GOLD);
                } else if (DataStore.zoneUnlocked[DataStore.OUTPOST_ZONE_REQ[idx] & 0xFF] == 0) {
                    showToast("Cần mở Vùng " + (DataStore.OUTPOST_ZONE_REQ[idx] & 0xFF) + " trước!", PixFont.COL_RED);
                } else if (UIRenderer.canBuildOutpost(idx)) {
                    DataStore.wood -= DataStore.OUTPOST_WOOD_REQ[idx];
                    if (DataStore.OUTPOST_EXTRA_RES[idx] == 0) DataStore.gold -= DataStore.OUTPOST_EXTRA_REQ[idx];
                    else DataStore.crystal -= DataStore.OUTPOST_EXTRA_REQ[idx];
                    DataStore.outpostBuilt[idx] = 1;
                    DataStore.totalBuilds++;
                    DataStore.markStatsDirty();
                    syncSquadFromData();
                    DataStore.saveGame();
                    midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                    showToast("Đã xây " + DataStore.OUTPOST_NAMES[idx] + "!", PixFont.COL_GOLD);
                } else {
                    showToast("Không đủ tài nguyên xây dựng!", PixFont.COL_RED);
                }
            }
        }
    }

    private void spendTradeRes(int code, int amt) {
        switch (code) {
            case 0: DataStore.gold -= amt; break;
            case 1: DataStore.gems -= amt; break;
            case 2: DataStore.meat -= amt; break;
            case 3: DataStore.wood -= amt; break;
            case 4: DataStore.crystal -= amt; break;
        }
    }

    private void grantTradeRes(int code, int amt) {
        switch (code) {
            case 0: DataStore.gold = DataStore.clampAdd(DataStore.gold, amt); break;
            case 2: DataStore.meat = DataStore.clampAdd(DataStore.meat, amt); break;
            case 3: DataStore.wood = DataStore.clampAdd(DataStore.wood, amt); break;
            case 4: DataStore.crystal = DataStore.clampAdd(DataStore.crystal, amt); break;
            case 5: DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, amt); break;
            case 6: DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, amt); break;
            case 7: DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, amt); break;
            case 8: DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, amt); break;
            case 9: DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, amt); break;
            case 10: DataStore.luckyTokens = DataStore.clampAdd(DataStore.luckyTokens, amt); break;
            case 13: {
                int best = DataStore.findHeroByOrigId(1040);
                if (best < 0) best = 0;
                DataStore.addHeroShards(best, amt);
                break;
            }
        }
    }

    private void handleEventsInput(int keyCode, int dir) {
        if (UIRenderer.wheelSpinTicks > 0) return;
        if (isRightSoft(keyCode)) {
            DataStore.freeMenuAssets();
            menuState = UIRenderer.MENU_HUB;
            return;
        }
        if (isKey1(keyCode)) {
            UIRenderer.eventTab = (UIRenderer.eventTab + 3) & 3;
            UIRenderer.eventCursor = 0;
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            return;
        }
        if (isKey3(keyCode)) {
            UIRenderer.eventTab = (UIRenderer.eventTab + 1) & 3;
            UIRenderer.eventCursor = 0;
            midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
            return;
        }
        if ((dir & BIT_LEFT) != 0) {
            if (UIRenderer.eventTab == 0 && UIRenderer.eventCursor > 0) UIRenderer.eventCursor--;
            else { UIRenderer.eventTab = (UIRenderer.eventTab + 3) & 3; UIRenderer.eventCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
            return;
        }
        if ((dir & BIT_RIGHT) != 0) {
            if (UIRenderer.eventTab == 0 && UIRenderer.eventCursor < 6) UIRenderer.eventCursor++;
            else { UIRenderer.eventTab = (UIRenderer.eventTab + 1) & 3; UIRenderer.eventCursor = 0; midlet.playSfx(GuardianWarMIDlet.SFX_CLICK); }
            return;
        }

        if (UIRenderer.eventTab == 0) {
            if ((dir & BIT_DOWN) != 0 && UIRenderer.eventCursor < 4) UIRenderer.eventCursor = 4 + (UIRenderer.eventCursor > 2 ? 2 : UIRenderer.eventCursor);
            else if ((dir & BIT_UP) != 0 && UIRenderer.eventCursor >= 4) UIRenderer.eventCursor -= 4;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int d = UIRenderer.eventCursor;
                if ((DataStore.checkInMask & (1 << d)) != 0) {
                    showToast("Đã nhận quà Ngày " + (d + 1), PixFont.COL_WHITE);
                } else {
                    DataStore.checkInMask |= (1 << d);
                    switch (d) {
                        case 0: DataStore.gems = DataStore.clampAdd(DataStore.gems, 200); break;
                        case 1: DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 5); break;
                        case 2: DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, 3); break;
                        case 3: DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 30); break;
                        case 4: DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, 3); break;
                        case 5: DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 40); break;
                        case 6: unlockPackHero(1033, 10, 60); break; // Poseidon Huyền thoại (origId=1033)!
                    }
                    DataStore.saveGame();
                    midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                    showToast("Nhận quà Điểm danh Ngày " + (d + 1) + "!", PixFont.COL_GOLD);
                }
            }
        } else if (UIRenderer.eventTab == 1) {
            if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                if (DataStore.luckyTokens > 0) {
                    DataStore.luckyTokens--;
                } else if (DataStore.gems >= 50) {
                    DataStore.gems -= 50;
                } else {
                    showToast("Cần 1 Xu quay hoặc 50 KC", PixFont.COL_RED);
                    return;
                }
                UIRenderer.wheelTarget = (rng.nextInt() & 0x7FFFFFFF) & 7;
                UIRenderer.wheelSpinTicks = 44;
            }
        } else if (UIRenderer.eventTab == 2) {
            if ((dir & BIT_UP) != 0) UIRenderer.eventCursor = (UIRenderer.eventCursor + 5) % 6;
            else if ((dir & BIT_DOWN) != 0) UIRenderer.eventCursor = (UIRenderer.eventCursor + 1) % 6;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int lv = DataStore.deforestClaimedLv;
                if (lv >= 6) showToast("Đã nhận toàn bộ mốc Chặt rừng!", PixFont.COL_GOLD);
                else if (DataStore.totalChops >= UIRenderer.DEFOREST_GOALS[lv]) {
                    int g = UIRenderer.DEFOREST_GEMS[lv];
                    DataStore.deforestClaimedLv++;
                    if (UIRenderer.eventCursor < DataStore.deforestClaimedLv && DataStore.deforestClaimedLv < 6) {
                        UIRenderer.eventCursor = DataStore.deforestClaimedLv;
                    }
                    DataStore.gems = DataStore.clampAdd(DataStore.gems, g);
                    DataStore.luckyTokens = DataStore.clampAdd(DataStore.luckyTokens, 2);
                    midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                    showToast("Mốc " + UIRenderer.DEFOREST_GOALS[lv] + ": +" + g + " KC +2 Xu!", PixFont.COL_GOLD);
                } else showToast("Chặt thêm " + (UIRenderer.DEFOREST_GOALS[lv] - DataStore.totalChops) + " lần nữa", PixFont.COL_RED);
            }
        } else {
            if ((dir & BIT_UP) != 0) UIRenderer.eventCursor = (UIRenderer.eventCursor + 3) & 3;
            else if ((dir & BIT_DOWN) != 0) UIRenderer.eventCursor = (UIRenderer.eventCursor + 1) & 3;
            else if (isOkKey(keyCode) || isLeftSoft(keyCode)) {
                int ci = UIRenderer.eventCursor & 3;
                if ((DataStore.giftCodeMask & (1 << ci)) != 0) {
                    showToast("Giftcode này đã được kích hoạt", PixFont.COL_WHITE);
                } else {
                    DataStore.giftCodeMask |= (1 << ci);
                    switch (ci) {
                        case 0:
                            DataStore.gems = DataStore.clampAdd(DataStore.gems, 888);
                            DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 10);
                            break;
                        case 1:
                            DataStore.gold = DataStore.clampAdd(DataStore.gold, 5000);
                            DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 30);
                            break;
                        case 2:
                            DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, 5);
                            DataStore.luckyTokens = DataStore.clampAdd(DataStore.luckyTokens, 5);
                            break;
                        case 3:
                            unlockPackHero(1040, 10, 60); // Monkey King (origId=1040)!
                            DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 80);
                            syncSquadFromData();
                            healEntireSquad();
                            break;
                    }
                    DataStore.saveGame();
                    midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                    showToast("Kích hoạt " + UIRenderer.GIFT_CODES[ci] + " thành công!", PixFont.COL_GOLD);
                }
            }
        }
    }

    public void grantLuckyWheelPrize(int slot) {
        switch (slot & 7) {
            case 0: DataStore.gold = DataStore.clampAdd(DataStore.gold, 2000); break;
            case 1: DataStore.gems = DataStore.clampAdd(DataStore.gems, 150); break;
            case 2: DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 15); break;
            case 3: grantRandomDroppedEquipment(2 + (rng.nextInt() & 1), true); return;
            case 4: DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 3); break;
            case 5: DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, 3); break;
            case 6: DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 25); break;
            case 7: grantRandomDroppedEquipment(4, true); return;
        }
        midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
        showToast("Trúng: " + UIRenderer.WHEEL_LABELS[slot & 7] + "!", PixFont.COL_GOLD);
    }

    // =========================================================================
    // NÂNG CẤP TƯỚNG, RÈN ĐỒ, CỬA HÀNG MIỄN PHÍ, CÀI ĐẶT ÂM THANH & MOD MENU
    // =========================================================================
    private void upgradeHeroStep(int h, boolean maxSteps) {
        int lv = DataStore.heroLv[h];
        if (lv <= 0) {
            if (DataStore.heroShards[h] >= 5) {
                DataStore.heroShards[h] -= 5;
                DataStore.heroLv[h] = 1;
                DataStore.addHeroToSquadIfRoom(h);
                UIRenderer.rebuildRosterList();
                syncSquadFromData();
                healEntireSquad();
                midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                showToast("Mở khóa: " + DataStore.heroName[h], PixFont.COL_GOLD);
            } else {
                showToast("Thiếu mảnh ghép", PixFont.COL_RED);
            }
            return;
        }
        if (lv >= DataStore.MAX_HERO_LV) {
            showToast("Đã đạt Lv.80 ★VIP Tối đa!", PixFont.COL_GOLD);
            return;
        }

        int gained = 0;
        int limit = maxSteps ? 80 : 1;
        for (int step = 0; step < limit; step++) {
            int cur = DataStore.heroLv[h];
            if (cur >= 80) break;
            if (cur < 70) {
                int rf = DataStore.upgFragCost[cur + 1] & 0xFFFF;
                int rm = DataStore.upgMeatCost[cur + 1] & 0xFFFF;
                if (DataStore.heroShards[h] >= rf && DataStore.meat >= rm) {
                    DataStore.heroShards[h] -= (short) rf;
                    DataStore.meat -= rm;
                    DataStore.heroLv[h]++;
                    gained++;
                } else {
                    if (gained == 0) showToast(DataStore.heroShards[h] < rf ? "Thiếu mảnh ghép" : "Không đủ Thịt", PixFont.COL_RED);
                    break;
                }
            } else {
                int rg = DataStore.upgGoldCost[cur + 1] & 0xFFFF;
                int ra = DataStore.upgAwakenCost[cur + 1] & 0xFFFF;
                if (DataStore.gold >= rg && DataStore.awakenStones >= ra) {
                    DataStore.gold -= rg;
                    DataStore.awakenStones -= ra;
                    DataStore.heroLv[h]++;
                    gained++;
                } else {
                    if (gained == 0) showToast("Thiếu Đá thức tỉnh hoặc Vàng", PixFont.COL_RED);
                    break;
                }
            }
        }
        if (gained > 0) {
            DataStore.addDailyProg(3, gained);
            DataStore.bpExp += gained * 15;
            syncSquadFromData();
            healEntireSquad();
            advanceQuest(QTYPE_UPGRADE, gained);
            midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
            showToast(DataStore.heroName[h] + " Lv." + DataStore.heroLv[h] + (DataStore.heroLv[h] > 70 ? " ★VIP!" : ""), PixFont.rarityColor(DataStore.getHeroVisualRarity(h)));
        }
    }

    private void upgradeSkillTreeBranch1(int steps) {
        if (DataStore.stBranch1Lv >= 240) { showToast("Đã đạt tối đa 240", PixFont.COL_GOLD); return; }
        int done = 0;
        for (int i = 0; i < steps && DataStore.stBranch1Lv < 240; i++) {
            int cost = 1 + (DataStore.stBranch1Lv / 3);
            if (DataStore.crystal >= cost) { DataStore.crystal -= cost; DataStore.stBranch1Lv++; done++; }
            else break;
        }
        if (done > 0) {
            syncSquadFromData();
            healEntireSquad();
            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
            showToast("Nhánh 1 -> Cấp " + DataStore.stBranch1Lv, PixFont.COL_GREEN);
        } else showToast("Không đủ Đá lục bảo", PixFont.COL_RED);
    }

    private void upgradeSkillTreeBranch2(int nodeIdx) {
        int lv = DataStore.stBranch2Lv[nodeIdx] & 0xFF;
        int mx = UIRenderer.ST_BRANCH2_MAX[nodeIdx];
        if (lv >= mx) { showToast("Đã đạt tối đa", PixFont.COL_GOLD); return; }
        int wCost = (nodeIdx == 0) ? ((lv + 1) * 35) : ((lv + 1) * 20);
        int cCost = (nodeIdx == 0) ? ((lv + 1) * 10) : ((lv + 1) * 6);
        if (DataStore.wood >= wCost && DataStore.crystal >= cCost) {
            DataStore.wood -= wCost;
            DataStore.crystal -= cCost;
            DataStore.stBranch2Lv[nodeIdx]++;
            if (nodeIdx == 0) {
                for (int h = 0; h < DataStore.heroCount; h++) if (DataStore.heroLv[h] > 0) DataStore.addHeroToSquadIfRoom(h);
            }
            syncSquadFromData();
            healEntireSquad();
            midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
            showToast(UIRenderer.ST_BRANCH2_NAMES[nodeIdx] + " Lv." + DataStore.stBranch2Lv[nodeIdx], PixFont.COL_GOLD);
        } else showToast("Không đủ Gỗ hoặc Đá lục bảo", PixFont.COL_RED);
    }

    private void forgeSingleSlot(int s) {
        int curEq = DataStore.equipped[s];
        int curTier = (curEq >= 0) ? DataStore.eqTier[curEq] : -1;
        if (curTier >= 5) { showToast("Đã rèn Bậc tối đa!", PixFont.COL_GOLD); return; }
        int gCost = 120 * (curTier + 2) * (curTier + 2);
        int cCost = (curTier + 1) * 6;
        if (DataStore.gold >= gCost && DataStore.crystal >= cCost) {
            DataStore.gold -= gCost;
            DataStore.crystal -= cCost;
            int nt = curTier + 1;
            int nextId = s * 6 + nt;
            DataStore.eqOwned[nextId] = 1;
            DataStore.equipped[s] = nextId;
            int newRar = (nt >= 5) ? 4 : (nt >= 4 ? 3 : (nt >= 2 ? 2 : (nt >= 1 ? 1 : 0)));
            if (DataStore.eqSlotRarity[s] < newRar) DataStore.eqSlotRarity[s] = (byte) newRar;
            if (DataStore.eqSlotSubVal[s] == 0 && nt >= 1) {
                DataStore.eqSlotSubType[s] = (byte) (s % 5);
                DataStore.eqSlotSubVal[s] = (byte) (3 + nt * 2);
            }
            syncSquadFromData();
            healEntireSquad();
            midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
            showToast("Rèn thành công: " + DataStore.eqName[nextId], PixFont.rarityColor(newRar));
        } else showToast("Không đủ Vàng hoặc Đá lục bảo", PixFont.COL_RED);
    }

    private void forgeAllAffordable() {
        int upg = 0;
        for (int s = 0; s < 6; s++) {
            int curEq = DataStore.equipped[s];
            int curTier = (curEq >= 0) ? DataStore.eqTier[curEq] : -1;
            if (curTier < 5) {
                int gCost = 120 * (curTier + 2) * (curTier + 2);
                int cCost = (curTier + 1) * 6;
                if (DataStore.gold >= gCost && DataStore.crystal >= cCost) {
                    DataStore.gold -= gCost; DataStore.crystal -= cCost;
                    int nt = curTier + 1;
                    int nextId = s * 6 + nt;
                    DataStore.eqOwned[nextId] = 1; DataStore.equipped[s] = nextId;
                    int newRar = (nt >= 5) ? 4 : (nt >= 4 ? 3 : (nt >= 2 ? 2 : (nt >= 1 ? 1 : 0)));
                    if (DataStore.eqSlotRarity[s] < newRar) DataStore.eqSlotRarity[s] = (byte) newRar;
                    if (DataStore.eqSlotSubVal[s] == 0 && nt >= 1) {
                        DataStore.eqSlotSubType[s] = (byte) (s % 5);
                        DataStore.eqSlotSubVal[s] = (byte) (3 + nt * 2);
                    }
                    upg++;
                }
            }
        }
        syncSquadFromData();
        healEntireSquad();
        if (upg > 0) midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
        showToast(upg > 0 ? ("Đã rèn nhanh +" + upg + " món!") : "Không đủ tài nguyên", upg > 0 ? PixFont.COL_GOLD : PixFont.COL_RED);
    }

    private void toggleHeroInSquad(int hIdx) {
        int maxS = DataStore.maxSquadSlots();
        for (int i = 0; i < maxS; i++) {
            if (DataStore.squad[i] == hIdx) {
                if (i == 0) {
                    int swap = -1;
                    for (int j = 1; j < maxS; j++) if (DataStore.squad[j] >= 0) { swap = j; break; }
                    if (swap < 0) return;
                    DataStore.squad[0] = DataStore.squad[swap];
                    DataStore.squad[swap] = -1;
                } else {
                    DataStore.squad[i] = -1;
                }
                syncSquadFromData();
                return;
            }
        }
        for (int i = 0; i < maxS; i++) {
            if (DataStore.squad[i] < 0) {
                DataStore.squad[i] = hIdx;
                syncSquadFromData();
                healEntireSquad();
                return;
            }
        }
        DataStore.squad[maxS - 1] = hIdx;
        syncSquadFromData();
        healEntireSquad();
    }

    private void unlockPackHero(int origId, int minLv, int bonusShards) {
        int hi = DataStore.findHeroByOrigId(origId);
        if (hi < 0) return;
        if (DataStore.heroLv[hi] < minLv) DataStore.heroLv[hi] = (short) minLv;
        DataStore.addHeroShards(hi, bonusShards);
        DataStore.addHeroToSquadIfRoom(hi);
        syncSquadFromData();
    }

    private void claimOriginalShopItem(int tab, int idx) {
        if (tab == 0) {
            switch (idx) {
                case 0:
                    unlockPackHero(1048, 10, 60);
                    DataStore.gold = DataStore.clampAdd(DataStore.gold, 3500);
                    DataStore.meat = DataStore.clampAdd(DataStore.meat, 600);
                    DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 5);
                    break;
                case 1:
                    DataStore.vipSkipAds = 1;
                    DataStore.gems = DataStore.clampAdd(DataStore.gems, 800);
                    DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 15);
                    break;
                case 2:
                    DataStore.battlePassVip = 1;
                    unlockPackHero(1040, 10, 80);
                    DataStore.gems = DataStore.clampAdd(DataStore.gems, 3000);
                    DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, 5);
                    break;
                case 3:
                    unlockPackHero(1003, 10, 70);
                    DataStore.meat = DataStore.clampAdd(DataStore.meat, 600);
                    break;
                case 4:
                    unlockPackHero(1012, 10, 90);
                    unlockPackHero(1033, 10, 90); // Poseidon (origId=1033)!
                    break;
                case 5:
                    unlockPackHero(1025, 10, 90);
                    unlockPackHero(1009, 10, 90); // Vampire Merlyn (origId=1009)!
                    break;
                case 6:
                    DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 350);
                    DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 80);
                    break;
            }
            syncSquadFromData();
            healEntireSquad();
            midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
            showToast("Đã nhận gói VIP Miễn phí!", PixFont.COL_GOLD);
        } else if (tab == 1) {
            int rndH = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
            int rndC = (rng.nextInt() & 0x7FFFFFFF) % DataStore.colCount;
            switch (idx) {
                case 0:
                    DataStore.gold = DataStore.clampAdd(DataStore.gold, 1800);
                    if (DataStore.colLv[rndC] < 5) DataStore.colLv[rndC]++;
                    midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
                    showToast(DataStore.colName[rndC] + " +1★ • +1800 Vàng", PixFont.COL_GREEN);
                    break;
                case 1:
                    DataStore.gold = DataStore.clampAdd(DataStore.gold, 4000);
                    DataStore.addHeroShards(rndH, 25);
                    DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 20);
                    midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_BASIC);
                    showToast(DataStore.heroName[rndH] + " +25 Mảnh", PixFont.COL_BLUE);
                    break;
                case 2:
                    for (int tries = 0; tries < 30; tries++) {
                        int c = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
                        if (DataStore.heroRarity[c] >= 2) { rndH = c; break; }
                    }
                    if (DataStore.heroLv[rndH] == 0) DataStore.heroLv[rndH] = 1;
                    DataStore.addHeroShards(rndH, 45);
                    grantRandomDroppedEquipment(3, false);
                    midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                    showToast(DataStore.heroName[rndH] + " +45 & Đồ Vàng!", PixFont.COL_GOLD);
                    break;
                case 3: {
                    int rndP = (rng.nextInt() & 0x7FFFFFFF) % DataStore.petCount;
                    if (DataStore.petLv[rndP] < 20) DataStore.petLv[rndP]++;
                    if (DataStore.activePet < 0) DataStore.activePet = rndP;
                    DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, 8);
                    midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                    showToast(DataStore.petName[rndP] + " Lv." + DataStore.petLv[rndP] + " +8 Trứng!", PixFont.COL_PURPLE);
                    break;
                }
                case 4: {
                    for (int tries = 0; tries < 40; tries++) {
                        int c = (rng.nextInt() & 0x7FFFFFFF) % DataStore.heroCount;
                        if (DataStore.heroRarity[c] == 3) { rndH = c; break; }
                    }
                    if (DataStore.heroLv[rndH] == 0) DataStore.heroLv[rndH] = 1;
                    DataStore.addHeroShards(rndH, 60);
                    grantRandomDroppedEquipment(4, false);
                    DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 50);
                    triggerScreenShake(8);
                    midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                    showToast("VIP: " + DataStore.heroName[rndH] + " & Đồ Thần Thoại!", PixFont.COL_VIP);
                    break;
                }
            }
            syncSquadFromData();
            healEntireSquad();
        } else {
            switch (idx) {
                case 0: DataStore.gems = DataStore.clampAdd(DataStore.gems, 12000); break;
                case 1: DataStore.gold = DataStore.clampAdd(DataStore.gold, 60000); break;
                case 2: DataStore.meat = DataStore.clampAdd(DataStore.meat, 12000); break;
                case 3:
                    DataStore.wood = DataStore.clampAdd(DataStore.wood, 6000);
                    DataStore.crystal = DataStore.clampAdd(DataStore.crystal, 2500);
                    break;
                case 4:
                    DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 30);
                    DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, 25);
                    DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 120);
                    DataStore.luckyTokens = DataStore.clampAdd(DataStore.luckyTokens, 15);
                    break;
            }
            midlet.playSfx(GuardianWarMIDlet.SFX_PICKUP);
            showToast("Đã nhận gói tài nguyên!", PixFont.COL_GOLD);
        }
        DataStore.saveGame();
    }

    private void executeSettingsOption(int idx) {
        switch (idx) {
            case 0:
                midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                showToast(saveProgress() ? "Đã lưu tiến độ Offline!" : "Lỗi lưu dữ liệu", PixFont.COL_GREEN);
                break;
            case 1:
                DataStore.bgmEnabled = !DataStore.bgmEnabled;
                if (DataStore.bgmEnabled) midlet.playBgm(playMode == MODE_WORLD && DataStore.isTownZone(DataStore.currentZone) ? 0 : 1);
                else midlet.stopBgm();
                break;
            case 2:
                DataStore.sfxEnabled = !DataStore.sfxEnabled;
                if (DataStore.sfxEnabled) midlet.playSfx(GuardianWarMIDlet.SFX_CLICK);
                break;
            case 3:
                DataStore.vipSkipAds = (DataStore.vipSkipAds == 0) ? 1 : 0;
                midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
                showToast(DataStore.vipSkipAds != 0 ? "Đặc quyền VIP: Đã bật" : "Đặc quyền VIP: Tắt", PixFont.COL_GOLD);
                break;
            case 4:
                menuState = UIRenderer.MENU_HELP;
                break;
            case 5:
                if (!saveProgress()) {
                    showToast("Không thể lưu", PixFont.COL_RED);
                    return;
                }
                DataStore.freeMenuAssets();
                clearTransientEntities();
                heldDirs = 0;
                menuState = UIRenderer.MENU_NONE;
                titleCursor = 0;
                appState = STATE_TITLE;
                midlet.stopBgm();
                break;
        }
    }

    private int autoFarmArmTicks;
    private boolean autoFarmEnteredChallenge;

    private void cycleAutoFarmMode() {
        DataStore.modAutoFarmMode = (DataStore.modAutoFarmMode + 1) & 3;
        manualSteerHoldTicks = 0;
        autoFarmArmTicks = 120;
        if (DataStore.modAutoFarmMode == 0 && autoFarmEnteredChallenge) {
            // Tắt Auto sau khi Auto tự đưa vào Phó Bản -> đưa đội về lại vùng đang đứng
            autoFarmEnteredChallenge = false;
            if (playMode != MODE_WORLD && playMode != MODE_TUTORIAL && menuState == UIRenderer.MENU_NONE) {
                loadWorldZone(DataStore.currentZone, 0);
            }
        }
        midlet.playSfx(GuardianWarMIDlet.SFX_LEVEL_UP);
        showToast("Auto Farm: " + UIRenderer.AUTO_FARM_MODES[DataStore.modAutoFarmMode], DataStore.modAutoFarmMode > 0 ? PixFont.COL_GOLD : PixFont.COL_WHITE);
    }

    private void executeModOption(int idx) {
        switch (idx) {
            case 0:
                cycleAutoFarmMode();
                return;
            case 1: DataStore.modGodMode = !DataStore.modGodMode; break;
            case 2:
                if (DataStore.modDmgMult == 1) DataStore.modDmgMult = 5;
                else if (DataStore.modDmgMult == 5) DataStore.modDmgMult = 20;
                else if (DataStore.modDmgMult == 20) DataStore.modDmgMult = 999;
                else DataStore.modDmgMult = 1;
                break;
            case 3:
                DataStore.modNoCooldown = !DataStore.modNoCooldown;
                if (DataStore.modNoCooldown) {
                    for (int s = 0; s < 6; s++) {
                        if (sqSkill1Cd[s] > 28) sqSkill1Cd[s] = 28;
                        if (sqSkill2Cd[s] > 36) sqSkill2Cd[s] = 36;
                    }
                    if (petSkillCd > 72) petSkillCd = 72;
                }
                break;
            case 4: DataStore.modFastSpeed = !DataStore.modFastSpeed; break;
            case 5: DataStore.modLuckyGacha = !DataStore.modLuckyGacha; UIRenderer.rollGachaCards(rng); break;
            case 6:
                DataStore.gold = DataStore.clampAdd(DataStore.gold, 99999);
                DataStore.gems = DataStore.clampAdd(DataStore.gems, 99999);
                DataStore.meat = DataStore.clampAdd(DataStore.meat, 99999);
                DataStore.wood = DataStore.clampAdd(DataStore.wood, 99999);
                DataStore.crystal = DataStore.clampAdd(DataStore.crystal, 99999);
                DataStore.refreshTickets = DataStore.clampAdd(DataStore.refreshTickets, 99);
                DataStore.scrolls = DataStore.clampAdd(DataStore.scrolls, 99);
                DataStore.petEggs = DataStore.clampAdd(DataStore.petEggs, 99);
                DataStore.awakenStones = DataStore.clampAdd(DataStore.awakenStones, 999);
                DataStore.enhStones = DataStore.clampAdd(DataStore.enhStones, 999);
                DataStore.pvpMedals = DataStore.clampAdd(DataStore.pvpMedals, 999);
                DataStore.bossBadges = DataStore.clampAdd(DataStore.bossBadges, 999);
                DataStore.luckyTokens = DataStore.clampAdd(DataStore.luckyTokens, 99);
                midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                showToast("Đã bơm +99.999 đủ 13 Tài nguyên!", PixFont.COL_GOLD);
                break;
            case 7:
                for (int i = 0; i < 8; i++) DataStore.townBldgBuilt[i] = 1;
                for (int z = 0; z < DataStore.zoneCount; z++) {
                    DataStore.zoneUnlocked[z] = 1;
                    DataStore.zoneInnerFogCleared[z] = 1;
                }
                checkQuestAutoCompletion();
                midlet.playSfx(GuardianWarMIDlet.SFX_BUILD);
                showToast("Đã xây đủ 8 Công trình & Mở 20 Vùng!", PixFont.COL_GOLD);
                break;
            case 8:
                DataStore.stBranch2Lv[0] = 3;
                for (int h = 0; h < DataStore.heroCount; h++) {
                    DataStore.heroLv[h] = 80;
                    if (DataStore.heroShards[h] < 300) DataStore.heroShards[h] = 300;
                }
                for (int p = 0; p < DataStore.petCount; p++) {
                    if (DataStore.petLv[p] < 15) DataStore.petLv[p] = 15;
                    if (DataStore.petAwaken[p] < 5) DataStore.petAwaken[p] = 5;
                }
                if (DataStore.activePet < 0 && DataStore.petCount > 0) DataStore.activePet = DataStore.petCount - 1;
                for (int c = 0; c < DataStore.colCount; c++) {
                    if (DataStore.colLv[c] < 5) DataStore.colLv[c] = 5;
                }
                for (int s = 0; s < 6; s++) {
                    int mythId = s * 6 + 5;
                    DataStore.eqOwned[mythId] = 1;
                    DataStore.equipped[s] = mythId;
                    DataStore.eqSlotRarity[s] = 4;
                    DataStore.eqSlotEnhLv[s] = 20;
                    DataStore.eqSlotSubType[s] = (byte) (s % 5);
                    DataStore.eqSlotSubVal[s] = 20;
                }
                DataStore.eqOwned[39] = 1;
                DataStore.equippedRing = 39;
                DataStore.eqSlotRarity[6] = 4;
                DataStore.eqSlotEnhLv[6] = 20;
                DataStore.eqSlotSubType[6] = 2;
                DataStore.eqSlotSubVal[6] = 18;
                DataStore.autoAssignBestSquad();
                syncSquadFromData();
                healEntireSquad();
                midlet.playSfx(GuardianWarMIDlet.SFX_GACHA_VIP);
                showToast("Full 56 Tướng Lv.80 ★VIP + Bộ Đỏ +20!", PixFont.COL_VIP);
                break;
        }
        DataStore.saveGame();
    }
}
