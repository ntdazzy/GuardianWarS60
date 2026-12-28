import java.io.File;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;


/** Chỉ chạy với thư mục lưu thử riêng. Dùng mã trong JAR, không đặt gw.* trên classpath. */
public final class E72Checks extends GWTest {
    private static final HashMap<String,Method> methods = new HashMap<String,Method>();
    private static Method graphics;
    private static int tested;

    private static Object get(String name) throws Exception { return findField(name).get(canvas); }
    private static void set(String name, Object x) throws Exception { findField(name).set(canvas,x); }
    private static int[] ints(String name) throws Exception { return (int[])get(name); }
    private static byte[] bytes(String name) throws Exception { return (byte[])get(name); }
    private static Object call(String name, Object... args) throws Exception {
        return methods.get(name).invoke(canvas,args);
    }
    private static void ticks(int n) throws Exception {
        for (int i=0;i<n;i++) call("tick60");
    }
    private static void require(boolean ok,String name) {
        if (!ok) throw new AssertionError(name);
        tested++;
    }
    private static void pose(int x,int y) throws Exception {
        set("leaderX",x); set("leaderY",y);
        for (int i=0;i<6;i++) {
            ints("sqX")[i]=x+ints("FORM_DX")[i];
            ints("sqY")[i]=y+ints("FORM_DY")[i];
        }
        call("snapCameraImmediate");
        set("toastTicks",0); set("questBannerTicks",0);
    }
    private static void snap(String name) throws Exception {
        call("renderFrame",graphics.invoke(canvas));
        shot(name,name);
    }
    private static void startGame() throws Exception {
        call("clearTransientEntities");call("resetNewGame",true);
        set("appState",1); set("menuState",0); set("heldDirs",0);
        call("clearDialogue"); call("loadWorldZone",0,0);
        ((Random)get("rng")).setSeed(717L);
    }
    private static void fog() throws Exception {
        for (int z=1;z<20;z++) {
            startGame();
            call("loadWorldZone",z,0);
            set("modGodMode",true);
            int y=(int)val("bridgeY");
            int n=0, elite=0;
            for (boolean m:(boolean[])get("mobAlive")) if (m) n++;
            for (boolean m:(boolean[])get("elite")) if (m) elite++;
            require(n==(z<4?16:z<12?20:24) && elite==2,"mob count "+z);
            pose(470,y);
            set("wood",0);
            snap("locked-"+z);
            int hp=ints("mobHp")[n-1];
            call("damageEnemyTarget",0,n-1,999999,false);
            require(ints("mobHp")[n-1]==hp,"through fog "+z);
            set("heldDirs",8);ticks(40);set("heldDirs",0);
            require(val("leaderX")<=523,"locked river "+z);
            set("wood",99999);pose(504,y);
            int cost=(Integer)call("getInnerFogBridgeWoodReq",z);
            int t=0;
            while(bytes("zoneInnerFogCleared")[z]==0 && ++t<180) ticks(1);
            require(t<180 && bytes("zoneInnerFogCleared")[z]==1,"bridge "+z);
            require(val("wood")==99999-cost,"wood "+z);
            ticks(13);snap("opening-"+z);
            ticks(48);snap("cleared-"+z);
            pose(557,y);set("heldDirs",1);ticks(40);set("heldDirs",0);
            require(val("leaderY")>=y-32,"water "+z);
            if(z<19){
                pose(874,(int)val("exitY"));
                call("updateGatheringAndTownBuilding60Hz");
                require(bytes("zoneUnlocked")[z+1]==0,"boss skipped "+z);
                snap("gate-"+z);
                call("damageEnemyTarget",0,999,999999,false);
                ticks(99);
                require(bytes("zoneUnlocked")[z+1]==1,"gate "+z);
            }
            System.out.println("ZONE "+z+" mobs="+n+" elite="+elite+" bridge="+y+" price="+cost);
        }
    }
    private static void loot() throws Exception {
        startGame();
        call("loadWorldZone",1,0);
        for(int fx:new int[]{0,6,10,11,12}) {
            call("loadWorldZone",1,0);
            set("pendingHitFx",fx);call("damageEnemyTarget",0,0,3000,false);set("pendingHitFx",0);
            require(val("mobRespawn[0]")==540,"cooldown");
            long kills=val("totalKills");
            for(int i=0;i<570;i++){
                call("tickStatusEffects",3);call("updateMonstersAndBoss60Hz");
            }
            require(val("mobHp[0]")==val("mobMaxHp[0]") && val("totalKills")==kills &&
                val("mobDotT[0]")==0 && val("mobStunT[0]")==0,"revive "+fx);
        }
        call("damageEnemyTarget",0,4,999999,false);
        require(val("mobRespawn[4]")==1620,"elite respawn");
        startGame();
        call("spawnDrop",0,700,500,270);
        set("activeTowerType",3);
        call("executeSettingsOption",5);
        call("handleTitleConfirm");
        System.out.println("RMS gold="+val("gold")+" tower="+val("activeTowerType"));
        require(val("gold")==1300 && val("activeTowerType")==3,"save includes ground gold and tower");
        for (int i=0;i<24;i++) call("grantRandomDroppedEquipment",1,false);
        long g=val("gold"),stones=val("enhStones");
        call("grantRandomDroppedEquipment",3,true);
        require(val("gold")==g+350 && val("enhStones")==stones+4,"full bag");
        int gold=-1;
        for(int fl:new int[]{1,100}){
            startGame();
            set("darkTowerFloor",fl);
            call("startDungeonMode",0);
            call("onMobDefeated",0);
            if(gold>0)require(gold==ints("drpAmount")[0],"dungeon floor");
            gold=ints("drpAmount")[0];
        }
        startGame();
        call("startWorldBossMode");
        long before=val("gold"),badges=val("bossBadges");
        for(int i=0;i<10;i++)call("damageEnemyTarget",0,999,999999,false);
        require(val("gold")==before && val("totalKills")==0 && val("bossBadges")==badges,"duplicate boss loot");
        set("raidTimerTicks",1);ticks(1);
        require(val("bossBadges")>badges && val("playMode")==0,"end of raid");
    }
    private static void combat() throws Exception {
        startGame();
        call("executeModOption",8);call("loadWorldZone",1,0);
        call("clearTransientEntities");pose(350,270);
        for(int i=0;i<6;i++) call("spawnMob",i,0,false,410+i*7,260+i*4,30);
        call("pickTargets",6);
        HashSet<Integer> targets=new HashSet<Integer>();
        for(int id:ints("target")) if(id>=0)targets.add(id);
        require(targets.size()>=4,"all attacking one");
        System.out.println("TARGETS "+Arrays.toString(ints("target")));
        snap("formation");
        for(int h=0;h<56;h++) {
            for(int skill=0;skill<2;skill++){
                call("clearTransientEntities");
                pose(350,270);
                Arrays.fill(ints("sqHeroIdx"),-1);
                ints("sqHeroIdx")[0]=h;
                call("spawnMob",0,0,false,412,270,30);
                ints("mobHp")[0]=ints("mobMaxHp")[0]=10000000;
                set("activePet",-1);
                call("castHeroActiveSkill",0,h,skill==1,0,412,270);
                require(val("spellOwner[0]")==h,"sheet "+h);
                int code=h*2+skill+1;
                boolean drawn=false;
                for(int entry:ints("sig"))if(entry==code)drawn=true;
                require(drawn,"effect "+code);
                for(int i=0;i<12;i++){call("updateDropsAndFloats");call("updateWaves");}
                snap("hero-"+h+"-"+(skill+1));
                if(h==14 && skill==1) {
                    require(val("waveCount[0]")==1 && val("mobFreezeT[0]")>0,"rain stage 2");
                    int hp=ints("mobHp")[0];
                    for(int i=0;i<6;i++)call("updateWaves");
                    require(val("waveCount[0]")==0 && ints("mobHp")[0]<hp,"rain stage 3");
                }
            }
        }
        require(val("skillShown")==val("skillRequested") && val("lostVfx")==0,"lost effect");
        System.out.println("EFFECTS 56x2 requested="+val("skillRequested")+" shown="+val("skillShown"));
    }
    private static void extras() throws Exception {
        // 1. Trùm thế giới #2: Bạch tuộc bóng đêm + triệu hồi xúc tu + kỷ lục riêng
        startGame();
        call("executeModOption",8);
        set("activeWorldBoss",1);
        call("startWorldBossMode");
        require(val("bossIdx")==20 && ((Boolean)get("bossAlive")).booleanValue(),"wb2 dark octopus");
        set("bossSkillCd",1);ticks(2);
        int tentAlive=0;for(boolean a:(boolean[])get("mobAlive"))if(a)tentAlive++;
        require(tentAlive>=2,"wb2 summon tentacles");
        long bBefore=val("bossBadges");
        call("damageEnemyTarget",0,999,250000,true);
        require(val("bestWorldBoss2Dmg")>=250000,"wb2 best dmg");
        pose(430,185);
        snap("wb2-octopus");
        set("raidTimerTicks",1);ticks(1);
        require(val("bossBadges")>bBefore && val("playMode")==0,"wb2 reward");

        // 2. Đấu trường PvP: Buff 6 ô theo mùa + Bảng thống kê sau trận (MENU_PVP_STATS=18)
        startGame();
        call("executeModOption",8);
        set("pvpSeason",2);
        call("startPvpArenaMode",false);
        require(((Integer)call("getPvpSlotBuff",0)).intValue()==0 && ((Integer)call("getPvpSlotBuff",1)).intValue()==4,"pvp season 2 buffs");
        snap("pvp-buffs");
        for(int i=0;i<6;i++) call("damageEnemyTarget",i%2,i,5000000,true);
        call("updateSpecialArenaRules");
        require(val("menuState")==18 && ((long[])get("pvpHeroDmg"))[0]>0,"pvp stats modal");
        snap("pvp-stats");
        call("keyPressedLocked",-5);
        require(val("menuState")==0,"pvp stats close");

        // 3. Thương nhân 18 gói + 10 Công trình Tiền đồn W2/W3 + cộng chỉ số & lưu RMS
        startGame();
        bytes("zoneUnlocked")[10]=1;bytes("zoneUnlocked")[15]=1;
        set("gold",50000);set("gems",5000);set("wood",5000);set("crystal",500);
        int hp0=((Integer)call("getHeroMaxHp",0)).intValue();
        int atk0=((Integer)call("getHeroAtk",0)).intValue();
        call("openMenuByCode",11);
        set("mineTab",1);set("mineCursor",17);
        snap("merchant-18");
        int mkIdx=((Integer)call("findHeroByOrigId",1040)).intValue();
        long mkBefore=val("heroShards["+mkIdx+"]");
        call("keyPressedLocked",-5);
        require(val("gems")==4800 && val("heroShards["+mkIdx+"]")==mkBefore+15,"merchant deal 18");
        set("mineTab",2);set("mineCursor",0);
        call("keyPressedLocked",-5); // Xây Trại Tiền Đồn W2 (+8% Máu)
        set("mineCursor",5);
        call("keyPressedLocked",-5); // Xây Cổng Sa Mạc W3 (+10% Công)
        snap("outpost-w2w3");
        require(bytes("outpostBuilt")[0]==1 && bytes("outpostBuilt")[5]==1,"outposts built");
        require(((Integer)call("getHeroMaxHp",0)).intValue()>hp0 && ((Integer)call("getHeroAtk",0)).intValue()>atk0,"outpost global buffs");
        set("activeWorldBoss",1);set("pvpSeason",4);
        call("saveGame");
        call("resetNewGame",true);
        call("loadGame");
        require(bytes("outpostBuilt")[0]==1 && bytes("outpostBuilt")[5]==1 && val("activeWorldBoss")==1 && val("pvpSeason")==4,"rms v4 reload");

        // 4. Bản đồ nhiều lớp 2.5D: va chạm cột cổng + mái/vòm Y-sorted che nhân vật
        startGame();
        call("loadWorldZone",0,0);
        require(val("roofCount")>=5 && val("colliderCount")>=2,"village layers");
        require(!((Boolean)call("walkable",325,90)).booleanValue() && ((Boolean)call("walkable",360,90)).booleanValue(),"gate pillar collider");
        pose(360,96);
        snap("layer-village-gate");
        call("loadWorldZone",10,0);
        require(val("roofCount")>=2,"w2 roof arch");
        pose(488,(int)val("bridgeY")+4);
        snap("layer-w2-arch");
        System.out.println("EXTRAS PASS wb2+pvp+merchant18+outpost10+layers");
    }
    private static void rolls() throws Exception {
        startGame();
        call("openMenuByCode",3);
        int[] cards=ints("gachaCards"),qty=ints("gachaBaseFrags"),hero=new int[4];
        for(int i=0;i<56;i++)hero[bytes("heroRarity")[i]]=i;
        for(int r=0;r<4;r++) {
            call("rollGachaCards",get("rng"));
            cards[0]=hero[0];cards[1]=hero[r];cards[2]=hero[1];qty[1]=15+r;
            set("gold",99999);set("gems",99999);set("gachaAutoMode",0);
            if(r<2){((boolean[])get("gachaClaimed"))[0]=true;((boolean[])get("gachaClaimed"))[2]=true;}
            else set("gachaAutoMode",r);
            int id=cards[1];long before=val("heroShards["+id+"]"),spins=val("totalGachaSpins");
            if(r<2) call("keyPressedLocked",-5);else{set("gachaAutoDelay",0);ticks(1);}
            int left=(int)val("gachaSpinTicks");
            require(left>0 && val("gachaTargetCard")==1,"target");
            call("keyPressedLocked",114);
            require(val("gachaMult")==1,"changed multiplier");
            ticks(left-1);snap("spin-"+r);ticks(1);
            require(val("gachaBurstCard")==1 && val("gachaHighlight")==1 && val("totalGachaSpins")==spins+1,"wrong reveal");
            long gain=val("heroShards["+id+"]")-before;
            require(gain==qty[1],"fragments");
            System.out.println("WIN "+r+" hero="+id+" qty="+gain+" "+get("winName")+" "+get("winReward"));
            for(int step=0;step<5;step++){snap("win-"+r+"-"+step);ticks(5);}
            set("gachaAutoMode",0);call("closeReveal",get("rng"));ticks(1);
            require(val("totalGachaSpins")==spins+1,"double award");
        }
        for(int mode=2;mode<=3;mode++) {
            for(int n=0;n<1000;n++) {
                call("rollGachaCards",get("rng"));
                int k=n%3;
                for(int i=0;i<3;i++)cards[i]=hero[i==k?mode:i%2];
                set("gachaAutoMode",mode);
                call("startSingleGachaSpin",get("rng"));
                require(val("gachaTargetCard")==k,"filter "+n);
            }
            System.out.println("FILTER PASS "+mode+" 1000");
        }
        set("gachaAutoMode",0);call("rollGachaCards",get("rng"));call("keyPressedLocked",-5);
        long old=val("totalGachaSpins");call("keyPressedLocked",-7);
        require(val("totalGachaSpins")==old+1,"back");
        call("loadGame");
        require(val("totalGachaSpins")==old+1,"reload");
    }
    public static void main(String[] args) {
        try {
            File home=new File(System.getProperty("user.home"));
            if(!new File(home,".guardian-test-only").isFile())throw new IllegalStateException("Isolated test home required");
            outDir=args[1];new File(outDir).mkdirs();
            Thread t=new Thread(()->{try{E72Runner.main(new String[]{args[0],"0","Guardian War · Kiểm tra"});}
                                      catch(Exception ex){ex.printStackTrace();}});
            t.setDaemon(true); t.start();
            for(int i=0;i<250;i++){
                Thread.sleep(100);
                if(i>0 && i%15==0 && E72Runner.exec("STATUS").contains("launcher.Launcher"))E72Runner.exec("TAP -5");
                da=E72Runner.da();
                if(da!=null && da.getCurrent()!=null && da.getCurrent().getClass().getName().equals("gw.GWCanvas")){
                    canvas=da.getCurrent();break;
                }
            }
            require(canvas!=null,"start");
            ClassLoader loader=canvas.getClass().getClassLoader();
            for(String s:new String[]{"gw.GWCanvas","gw.DataStore","gw.UIRenderer"})
                for(Method m:Class.forName(s,true,loader).getDeclaredMethods()){m.setAccessible(true);methods.put(m.getName(),m);}
            graphics=Class.forName("javax.microedition.lcdui.game.GameCanvas").getDeclaredMethod("getGraphics");
            graphics.setAccessible(true);
            call("pauseLoop");Thread.sleep(200);
            synchronized(get("stateLock")) {
                fog();loot();rolls();combat();extras();
            }
            require(E72Runner.errs.isEmpty(),"runner");
            System.out.println("RESULT PASS="+tested+" frames="+shotNo+" "+E72Runner.metricsJson());
            System.exit(0);
        } catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
}

