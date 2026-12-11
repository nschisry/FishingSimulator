package screen;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;

import screen.effect.BossShadow;
import screen.effect.KrakenShadow;
import screen.effect.BubbleSpot;
import screen.effect.GlowSpot;
import screen.effect.Effect;
import screen.effect.FloatingText;
import screen.effect.Sparkle;
import screen.background.RiverBackground;
import screen.background.SeaBackground;
import screen.background.WorldBackground;

import interfaces.Interactable;
import model.FishCollection;
import model.catchitem.OldWhiskers;
import model.map.GameMap;
import model.map.RiverMap;
import model.map.SeaMap;
import system.BossSpawner;
import data.BossData;
import model.catchitem.BossFish;
import model.catchitem.Kraken;
import system.Camera;
import system.CatchCelebration;
import system.GameClock;
import system.HotspotPlanner;
import system.Weather;
import system.WorldLayout;
import world.WorldObject;

import java.util.ArrayList;
import java.util.Random;
import java.util.function.DoubleConsumer;
import screen.art.SparkleArt;

/**
 * ฉากเกมหลัก (แผนที่แม่น้ำ หรือ ทะเล — เปลี่ยนด้วย changeMap)
 *
 * คลาสนี้ประกอบขึ้นจากชิ้นส่วนย่อย แต่ละชิ้นทำหน้าที่ของตัวเอง
 * - GameMap          ข้อมูลแผนที่ (ผิวน้ำ ท่าเรือ ปลาของแผนที่)
 * - WorldBackground  ฉากหลัง (RiverBackground / SeaBackground)
 * - PlayerCharacter  ตัวละคร (ตำแหน่ง ทิศ ท่าเดิน)
 * - RodAndBobber     คันเบ็ด สาย และทุ่น
 * - WorldObject      สิ่งก่อสร้าง (ร้านค้า บอร์ด กองไฟ ตู้ปลา กองดิน)
 * - Effect           เอฟเฟกต์ (น้ำกระเซ็น วงคลื่น ข้อความลอย)
 *
 * ตัว FishingWorld ทำแค่ 4 อย่าง
 * 1. รับปุ่มกดจากผู้เล่น
 * 2. อัปเดตทุกเฟรม (game loop)
 * 3. ตรวจว่าเดินไปตรงไหนได้ (ขอบน้ำ ท่าเรือ สิ่งก่อสร้าง)
 * 4. วาดทุกอย่างตามลำดับความลึก
 *
 * กล้องตามตัวละคร: โลกมีขนาดคงที่ 2400 x 1500 (WorldLayout) ใหญ่กว่าจอ
 * Canvas นี้เป็นแค่ "หน้าต่าง" ที่มองเห็นโลกบางส่วน
 * ตอนวาดจะเลื่อนทั้งฉากด้วย gc.translate(-cameraX, -cameraY) ให้ตัวละครอยู่กลางจอ
 * ทุกอย่างในเกม (ตัวละคร ทุ่น สิ่งก่อสร้าง เอฟเฟกต์) จึงเก็บตำแหน่งเป็นพิกัดโลกได้ตามปกติ
 */
public class FishingWorld extends Canvas {

    // ---------------------------------
    // ชิ้นส่วนของฉาก
    // ---------------------------------

    // แผนที่ที่อยู่ตอนนี้ และฉากหลังของแผนที่นั้น (เปลี่ยนได้ตอนล่องเรือ)
    private GameMap map = new RiverMap();
    private WorldBackground background = new RiverBackground(map);
    private final Camera camera = new Camera(WorldLayout.WORLD_WIDTH, WorldLayout.WORLD_HEIGHT);
    private final ArrayList<Effect> effects = new ArrayList<>();
    private final PlayerCharacter player = new PlayerCharacter();
    private final RodAndBobber rod = new RodAndBobber(player, effects);

    // สิ่งก่อสร้างในโลก (ร้านค้า บอร์ด) และสิ่งที่กด E ได้
    private final ArrayList<WorldObject> worldObjects = new ArrayList<>();
    private final ArrayList<Interactable> interactables = new ArrayList<>();
    private Interactable nearbyObject = null;

    // ---------------------------------
    // ปุ่มที่กดอยู่ และสถานะ
    // ---------------------------------

    private boolean up, down, left, right;

    private DoubleConsumer onCast;
    private boolean fishingInProgress = false;

    // กดปุ่มเดินระหว่างรอปลากิน (GameScreen จะยกเลิกการตกปลา)
    private Runnable onMoveWhileWaiting;

    // ล็อกการควบคุมตอนเปิดหน้าร้านค้า / สมุดสะสมปลา
    private boolean inputLocked = false;

    // ---------------------------------
    // เวลา สภาพอากาศ และจุดฟองน้ำ
    // ---------------------------------

    private GameClock clock = new GameClock();
    private final Weather weather = new Weather();
    private final Random random = new Random();
    private HotspotPlanner hotspotPlanner = new HotspotPlanner(random, map);

    // ตำแหน่งเริ่มต้นของเม็ดฝน (สุ่มครั้งเดียว แล้วเลื่อนตามเวลา)
    private static final int MAX_RAIN_DROPS = 280;
    private final double[] rainStartX = new double[MAX_RAIN_DROPS];
    private final double[] rainStartY = new double[MAX_RAIN_DROPS];

    private BubbleSpot bubbleSpot = null;
    private double bubbleTimer = 15;          // วินาทีก่อนฟองแรกจะผุด
    private boolean lastCastHotspot = false;  // ทุ่นล่าสุดตกในจุดฟองน้ำไหม

    // ---------------------------------
    // หมอกยามเช้า: จุดแสงเรือง 1 จุดต่อหมอก (ทุ่นตกในวง = ได้ปลาเรืองแสงแน่นอน)
    // ---------------------------------
    private GlowSpot glowSpot = null;
    private boolean glowSpawnedThisFog = false;  // หมอกรอบนี้มีจุดแสงไปแล้วหรือยัง
    private double glowTimer = 0;                // วินาทีก่อนจุดแสงจะโผล่ (หลังหมอกลง)
    private boolean lastCastGlow = false;        // ทุ่นล่าสุดตกในจุดแสงไหม
    private double foghornTimer = 8;             // เสียงหวูดเรือดังมาไกล ๆ ตอนหมอก

    // ---------------------------------
    // พายุ: ฟ้าแลบ (จอขาววาบ) + ฟ้าร้อง
    // ---------------------------------
    private double lightningTimer = 3;   // วินาทีก่อนฟ้าแลบครั้งถัดไป
    private double lightningFlash = 0;   // ความสว่างของแสงวาบ 0 - 1 (ค่อย ๆ จาง)

    // ---------------------------------
    // ปลาบอส Old Whiskers (เงาโผล่กลางคืนที่ฝนตก คืนละไม่เกิน 1 ครั้ง)
    // ---------------------------------

    // ตัวสุ่มเงาบอส แยกบอสละ 1 ตัว (Old Whiskers, Kraken) ใช้ตัวที่ตรงกับแผนที่ตอนนี้
    // สร้างครั้งเดียวตอนเริ่มเกม → เปลี่ยนแผนที่ไปกลับ cooldown/คืนที่สุ่มแล้วไม่รีเซ็ต
    private final ArrayList<BossSpawner> bossSpawners = createBossSpawners();
    private BossShadow bossShadow = null;
    private boolean lastCastBoss = false;     // ทุ่นล่าสุดตกในเงาบอสไหม
    private boolean demoBoss = false;         // Demo Mode: บังคับฝนตกคืนแรกให้บอสโผล่
    private FishCollection collection = null; // สมุดสะสม (ดูว่าเคยจับบอสแล้วหรือยัง)

    // ตัวจับเวลาที่วาดฉากทุกเฟรม (เก็บไว้เพื่อหยุดตอนออกจากเกม)
    private final AnimationTimer timer;
    private double time = 0;

    public FishingWorld() {
        super(800, 600);

        // เริ่มเกมที่แม่น้ำ = ไม่มีพายุ (ล่องเรือไปทะเลแล้ว changeMap จะเปิดให้)
        weather.setStormsAllowed(map.hasStorms());

        setFocusTraversable(true);
        setupControls();

        for (int i = 0; i < MAX_RAIN_DROPS; i++) {
            rainStartX[i] = random.nextDouble() * 3000;
            rainStartY[i] = random.nextDouble() * 3000;
        }

        timer = new AnimationTimer() {
            private long lastTime = 0;

            @Override
            public void handle(long now) {
                if (lastTime == 0) {
                    lastTime = now;
                    return;
                }

                // ป้องกันกระตุกหนักเมื่อหน้าต่างค้าง
                double deltaTime = Math.min(0.05, (now - lastTime) / 1_000_000_000.0);
                lastTime = now;

                update(deltaTime);
                drawWorld();
            }
        };

        drawWorld();
        timer.start();
    }

    // =================================
    // 1. รับปุ่มกด
    // =================================

    private void setupControls() {
        setOnKeyPressed(event -> {
            KeyCode key = event.getCode();

            switch (key) {
                // เช็กก่อนตั้งค่า: ปุ่มที่ยังไม่ได้กดอยู่ = กดใหม่จริง
                case W, UP -> {
                    checkMoveWhileWaiting(up);
                    if (!isMoveLocked()) up = true;
                }
                case S, DOWN -> {
                    checkMoveWhileWaiting(down);
                    if (!isMoveLocked()) down = true;
                }
                case A, LEFT -> {
                    checkMoveWhileWaiting(left);
                    if (!isMoveLocked()) left = true;
                }
                case D, RIGHT -> {
                    checkMoveWhileWaiting(right);
                    if (!isMoveLocked()) right = true;
                }
                case SPACE -> startCharging();
                case E -> tryInteract();
                case ESCAPE -> cancelCast();
            }
        });

        setOnKeyReleased(event -> {
            KeyCode key = event.getCode();

            switch (key) {
                case W, UP -> up = false;
                case S, DOWN -> down = false;
                case A, LEFT -> left = false;
                case D, RIGHT -> right = false;
                case SPACE -> releaseCast();
            }
        });

        setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                startCharging();
            } else if (event.getButton() == MouseButton.SECONDARY) {
                // คลิกขวาระหว่างชาร์จ = ยกเลิกการเหวี่ยง
                cancelCast();
            }
        });

        setOnMouseReleased(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                releaseCast();
            }
        });
    }

    private boolean isLocked() {
        return rod.isBusy() || inputLocked;
    }

    /** เดินไม่ได้: ทุ่นกำลังลอย ปลากิน ดึงปลา หรือเปิดหน้าต่างอยู่ (ตอนชาร์จพลังเดินได้) */
    private boolean isMoveLocked() {
        return rod.isMovementLocked() || inputLocked;
    }

    /**
     * กดปุ่มเดินระหว่างรอปลากิน = ยกเลิกการตกปลา (เหมือนกด CANCEL FISHING, ไม่เสียเหยื่อ)
     *
     * @param alreadyHeld ปุ่มนี้กดค้างอยู่แล้วหรือยัง
     *                    (กดค้างมาตั้งแต่ตอนชาร์จ / ระบบส่งปุ่มซ้ำตอนกดค้าง = ไม่นับ)
     */
    private void checkMoveWhileWaiting(boolean alreadyHeld) {
        if (alreadyHeld) {
            return;
        }

        if (fishingInProgress && !rod.isBusy() && onMoveWhileWaiting != null) {
            onMoveWhileWaiting.run();
        }
    }

    private void stopMovement() {
        up = false;
        down = false;
        left = false;
        right = false;
    }

    private void startCharging() {
        if (isLocked() || fishingInProgress) {
            return;
        }

        // ไม่หยุดเดิน: ชาร์จพลังไปพร้อมเดินได้ ปล่อยปุ่มแล้วเหวี่ยงไปทางที่หันอยู่
        player.stopShowingFish();
        rod.startCharging();
    }

    private void releaseCast() {
        if (rod.isCharging()) {
            rod.cast();
        }
    }

    /**
     * ยกเลิกการเหวี่ยงระหว่างกดค้างชาร์จพลัง (กด ESC หรือคลิกขวา)
     * ไม่เสียเหยื่อ เพราะเหยื่อถูกใช้ตอนทุ่นตกน้ำเท่านั้น
     */
    private void cancelCast() {
        if (!rod.isCharging()) {
            return;
        }

        rod.cancelCharging();
        effects.add(new FloatingText(
                player.getX(), player.getY() - 50,
                "Cast cancelled",
                Color.web("#D8C9A3")
        ));
    }

    /** กด E: ถ้ายืนใกล้อะไรที่โต้ตอบได้ ให้เรียก interact() ของสิ่งนั้น */
    private void tryInteract() {
        if (isLocked() || fishingInProgress || nearbyObject == null) {
            return;
        }

        nearbyObject.interact();
    }

    // =================================
    // เมธอดที่ GameScreen / FishingMinigame เรียกใช้
    // =================================

    /** หยุดวาดฉาก (เรียกตอนกลับเมนู ไม่งั้นฉากเก่าจะทำงานค้างอยู่เบื้องหลัง) */
    public void stopAnimation() {
        timer.stop();
    }

    /** เพิ่มสิ่งก่อสร้างลงในโลก ถ้าโต้ตอบได้ก็เก็บไว้ในรายการ interactables ด้วย */
    public void addWorldObject(WorldObject object) {
        worldObjects.add(object);

        if (object instanceof Interactable) {
            interactables.add((Interactable) object);
        }
    }

    // =================================
    // เปลี่ยนแผนที่
    // =================================

    /**
     * เปลี่ยนไปแผนที่ใหม่ (ล่องเรือ หรือโหลดเซฟที่อยู่ทะเล)
     * ฉากหลังและจุดฟองน้ำเปลี่ยนตามแผนที่ สิ่งก่อสร้างเดิมถูกเอาออก
     * (GameScreen ใส่สิ่งก่อสร้างของแผนที่ใหม่เองด้วย addWorldObject)
     * ผู้เล่นยืนที่ปลายท่าเรือข้างเรือ ส่วนเวลาและฝนเดินต่อเนื่อง
     *
     * @param newMap แผนที่ใหม่
     */
    public void changeMap(GameMap newMap) {
        map = newMap;

        // ฉากหลังตามชนิดแผนที่
        if (newMap instanceof SeaMap) {
            background = new SeaBackground(newMap);
        } else {
            background = new RiverBackground(newMap);
        }
        hotspotPlanner = new HotspotPlanner(random, newMap);

        // พายุเกิดเฉพาะแผนที่ที่มีพายุ (ทะเล) — แม่น้ำมีแค่ฝน
        weather.setStormsAllowed(newMap.hasStorms());

        // เอาสิ่งก่อสร้างและเอฟเฟกต์ของแผนที่เก่าออก
        worldObjects.clear();
        interactables.clear();
        nearbyObject = null;
        effects.clear();

        bubbleSpot = null;
        bubbleTimer = 15;
        glowSpot = null;
        lastCastGlow = false;
        bossShadow = null;
        lastCastHotspot = false;
        lastCastBoss = false;

        player.setPosition(newMap.getArrivalX(), newMap.getArrivalY());
    }

    /** แผนที่ที่อยู่ตอนนี้ */
    public GameMap getMap() {
        return map;
    }

    /** วาร์ปตัวละครไปยืนที่ตำแหน่งนี้ หันหน้าขึ้น (แถบปุ่มวาร์ปด้านซ้าย) */
    public void warpPlayer(double x, double y) {
        stopMovement();
        player.stopShowingFish();
        player.setPosition(x, y);
        player.faceUp();
    }

    /**
     * ตำแหน่งเหนือหัวตัวละครบนจอ (พิกัดของ Canvas นี้)
     * ใช้เป็นจุดเริ่มของเอฟเฟกต์ของลอยเข้ากระเป๋า
     */
    public double[] getPlayerScreenPosition() {
        double screenX = player.getX() - camera.getX();
        double screenY = player.getY() - 50 - camera.getY();
        return new double[]{screenX, screenY};
    }

    /** ล็อก/ปลดล็อกการควบคุม (ตอนเปิดหน้าต่างอื่นทับ) */
    public void setInputLocked(boolean locked) {
        this.inputLocked = locked;

        if (locked) {
            stopMovement();
            rod.cancelCharging();
        }
    }

    /**
     * ชูปลาโชว์ (กดปุ่ม SHOW ในกระเป๋า) พร้อมข้อความชื่อปลาลอยขึ้นและประกายรอบปลา
     *
     * @param fishName ชื่อปลา
     * @param info     ข้อความบรรทัดที่สอง เช่น น้ำหนัก
     * @param rarity   ระดับความหายาก (ใช้กำหนดจำนวนประกาย)
     * @param color    สีตามความหายาก
     * @param shiny    เป็นตัวเรืองแสงหรือไม่
     */
    public void showFish(String fishName, String info, String rarity, Color color, boolean shiny) {
        player.showFish(fishName, CatchCelebration.SHOW_SECONDS, shiny);

        double px = player.getX();
        double py = player.getY();

        effects.add(new FloatingText(px, py - 70, fishName, color));
        effects.add(new FloatingText(px, py - 50, info, Color.web("#FFF4D6")));

        if (shiny) {
            showShinyText();
        }

        spawnSparkles(CatchCelebration.getSparkleCount(rarity, shiny), color);
    }

    /**
     * ฉลองตอนดึงปลาขึ้นมาได้: ชูปลาค้างไว้ช่วงรอ 3 วินาทีก่อนเหวี่ยงใหม่
     * ข้อความ "+ ชื่อปลา" ลอยอยู่เหนือปลาที่ชู และมีประกายตามความหายาก
     */
    private void celebrateCatch(String fishName, String rarity, Color color, boolean shiny) {
        player.showFish(fishName, CatchCelebration.SHOW_SECONDS, shiny);

        // ปลาถูกวาดเหนือหัวที่ประมาณ y - 54 ถึง y - 30 จึงให้ข้อความอยู่สูงกว่านั้น
        effects.add(new FloatingText(player.getX(), player.getY() - 70, "+ " + fishName, color));

        if (shiny) {
            showShinyText();
        }

        spawnSparkles(CatchCelebration.getSparkleCount(rarity, shiny), color);
    }

    /** ข้อความ "SHINY!" สีทอง ลอยเหนือชื่อปลา */
    private void showShinyText() {
        effects.add(new FloatingText(
                player.getX(), player.getY() - 92,
                "SHINY!",
                SparkleArt.SHINY_COLOR
        ));
    }

    /**
     * สร้างประกายกระจายรอบปลาที่ชูอยู่เหนือหัว
     * สลับสีขาวกับสีตามความหายาก และสุ่มระยะ/อายุให้แต่ละดวงไม่พร้อมกัน
     *
     * @param count จำนวนประกาย
     * @param color สีตามความหายาก
     */
    private void spawnSparkles(int count, Color color) {
        double centerX = player.getX();
        double centerY = player.getY() - 44;   // กลางตัวปลาที่ชู

        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            double distance = 14 + random.nextDouble() * 22;
            double speed = 12 + random.nextDouble() * 18;

            double startX = centerX + Math.cos(angle) * distance;
            double startY = centerY + Math.sin(angle) * distance * 0.7;

            // ดวงคู่ = สีความหายาก, ดวงคี่ = สีขาวอมเหลือง
            Color sparkleColor = (i % 2 == 0) ? color : Color.web("#FFF4D6");

            effects.add(new Sparkle(
                    startX, startY,
                    Math.cos(angle) * speed, Math.sin(angle) * speed - 10,
                    2 + random.nextInt(3),
                    0.8 + random.nextDouble() * 1.6,
                    sparkleColor
            ));
        }
    }

    /** ข้อความลอยเหนือหัวตัวละคร (เช่น "+2 Basic Bait") */
    public void showMessage(String text, Color color) {
        effects.add(new FloatingText(player.getX(), player.getY() - 50, text, color));
    }

    /** ใช้นาฬิกาของผู้เล่น (เวลาจะเดินต่อจากที่เซฟไว้) */
    public void setClock(GameClock clock) {
        this.clock = clock;
    }

    public GameClock getClock() {
        return clock;
    }

    public boolean isNight() {
        return clock.isNight();
    }

    /** ทุ่นอยู่ในน้ำลึกไหม (ใช้กับเควสจับปลาในน้ำลึก) */
    public boolean isBobberInDeepWater() {
        return map.isDeepWater(rod.getBobberY());
    }

    public boolean isRaining() {
        return weather.isRaining();
    }

    /** สภาพอากาศตอนนี้ Weather.CLEAR / RAIN / STORM / FOG */
    public String getWeatherType() {
        return weather.getType();
    }

    /**
     * ตอนนี้ปลากลางคืนออกได้ไหม: กลางคืน หรือมีหมอก (ฟ้าครึ้มเหมือนกลางคืน)
     * ใช้ตอนสุ่มปลา ส่วนเควสกลางคืนยังนับเฉพาะกลางคืนจริง (isNight)
     */
    public boolean isNightFishTime() {
        return clock.isNight() || weather.isFoggy();
    }

    /** ทุ่นล่าสุดตกในจุดแสงเรือง (หมอก) ไหม */
    public boolean wasGlowCast() {
        return lastCastGlow;
    }

    /** ทุ่นล่าสุดตกในจุดฟองน้ำไหม */
    public boolean wasHotspotCast() {
        return lastCastHotspot;
    }

    /** เรียกเมื่อทุ่นตกน้ำ พร้อมระยะเหวี่ยง 0.0 - 1.0 */
    public void setOnCast(DoubleConsumer onCast) {
        this.onCast = onCast;
    }

    public void setFishingInProgress(boolean fishingInProgress) {
        this.fishingInProgress = fishingInProgress;
    }

    /** เรียกเมื่อกดปุ่มเดินระหว่างรอปลากิน */
    public void setOnMoveWhileWaiting(Runnable onMoveWhileWaiting) {
        this.onMoveWhileWaiting = onMoveWhileWaiting;
    }

    /** ระยะเหวี่ยงเพิ่มจากคันเบ็ด (อัปเกรดคันเบ็ดแล้วเรียกใหม่) */
    public void setCastBonus(double castBonus) {
        rod.setCastBonus(castBonus);
    }

    /** ปลากำลังกินเหยื่อ */
    public void setBiting(boolean biting) {
        if (biting) {
            stopMovement();
        }
        rod.setBiting(biting);
    }

    /**
     * อัปเดตภาพระหว่างดึงปลา
     *
     * @param distance      ระยะปลาตอนนี้ 0-100 (%)
     * @param startDistance ระยะปลาตอนเริ่มดึง (ตรงกับจุดที่ทุ่นตก)
     * @param tension       ความตึงสาย 0-100 (%)
     * @param pulling       ผู้เล่นกำลังกดดึงอยู่หรือไม่
     */
    /** บอกชื่อปลาที่ติดเบ็ด ให้เบ็ดวาดเอฟเฟกต์ของปลาบางชนิดได้ (เช่น สายฟ้าของปลาไหลไฟฟ้า) */
    public void setReelingFish(String fishName) {
        rod.setReelingFish(fishName);
    }

    public void setReelState(double distance, double startDistance,
                             double tension, boolean pulling) {
        rod.setReelState(distance, startDistance, tension, pulling);
    }

    /** ยกเลิกการตกปลาทั้งรอบ */
    public void cancelFishing() {
        rod.reset();
        fishingInProgress = false;
        stopMovement();
    }

    /**
     * จบการตกปลา พร้อมเอฟเฟกต์
     * ถ้าตกได้ ตัวละครจะชูปลาโชว์ช่วงรอก่อนเหวี่ยงใหม่ (ปลาหลุด = ไม่ชู)
     *
     * @param caught   จับได้หรือไม่
     * @param fishName ชื่อปลา (ใช้แสดงข้อความลอยและรูปปลาที่ชู)
     * @param rarity   ระดับความหายาก (ใช้กำหนดจำนวนประกาย)
     * @param color    สีข้อความตามความหายาก
     * @param shiny    เป็นตัวเรืองแสงหรือไม่ (มีประกายเพิ่ม)
     */
    public void finishFishing(boolean caught, String fishName, String rarity,
                              Color color, boolean shiny) {
        rod.finish(caught);
        stopMovement();

        if (CatchCelebration.shouldShowFish(caught)) {
            celebrateCatch(fishName, rarity, color, shiny);
        }
    }

    // =================================
    // 2. อัปเดตทุกเฟรม
    // =================================

    private void update(double deltaTime) {
        time += deltaTime;

        // อัปเดตสิ่งก่อสร้างแต่ละชิ้น (polymorphism) ตำแหน่งเป็นพิกัดโลกคงที่ ไม่ต้องคำนวณใหม่
        for (WorldObject object : worldObjects) {
            object.update(deltaTime);
        }

        findNearbyObject();
        updatePlayer(deltaTime);

        // เบ็ดและทุ่น: ถ้าทุ่นเพิ่งตกน้ำ แจ้ง GameScreen ให้เริ่มรอปลา
        // ส่งขนาดโลก (ไม่ใช่ขนาดจอ) ทุ่นจึงตกได้ทุกที่ในโลก ระยะเหวี่ยงยังคิดสูตรเดิม
        boolean landed = rod.update(deltaTime, time,
                background.getWaterY(), WorldLayout.WORLD_WIDTH, WorldLayout.WORLD_HEIGHT);

        if (landed) {
            lastCastHotspot = checkHotspot();
            lastCastGlow = checkGlowSpot();
            lastCastBoss = checkBossShadow();

            if (onCast != null) {
                onCast.accept(rod.getDistanceRatio());
            }
        }

        clock.update(deltaTime);
        weather.update(deltaTime, clock.getHour());
        updateBubbleSpot(deltaTime);
        updateGlowSpot(deltaTime);
        updateStorm(deltaTime);
        updateBossShadow(deltaTime);
        updateEffects(deltaTime);
    }

    // =================================
    // จุดฟองน้ำ
    // =================================

    /** ผุดฟองน้ำจุดใหม่ เมื่อจุดเดิมหายไปและถึงเวลา */
    private void updateBubbleSpot(double deltaTime) {
        if (bubbleSpot != null && bubbleSpot.isAlive()) {
            return;
        }

        // หมอก: ฟองน้ำปกติไม่ขึ้น (มีแต่จุดแสงเรือง) — ข้อเสียของหมอก
        if (weather.isFoggy()) {
            return;
        }

        bubbleTimer -= deltaTime;

        if (bubbleTimer <= 0) {
            spawnBubbleSpot();
            bubbleTimer = 20 + random.nextDouble() * 20;   // จุดต่อไปอีก 20-40 วินาที
        }
    }

    /**
     * ผุดฟองน้ำเฉพาะที่เหวี่ยงถึง (น้ำริมฝั่ง หรือน้ำลึกใกล้ท่าเรือ)
     * กติกาการเลือกตำแหน่งอยู่ใน system/HotspotPlanner
     */
    private void spawnBubbleSpot() {
        double[] spot = hotspotPlanner.randomSpot();

        bubbleSpot = new BubbleSpot(spot[0], spot[1]);
        effects.add(bubbleSpot);
    }

    /** ทุ่นตกในวงฟองไหม ถ้าใช่ใช้จุดนั้นไปเลย */
    private boolean checkHotspot() {
        if (bubbleSpot == null || !bubbleSpot.isAlive()) {
            return false;
        }

        if (!bubbleSpot.contains(rod.getBobberX(), rod.getBobberY())) {
            return false;
        }

        bubbleSpot.consume();
        effects.add(new FloatingText(
                rod.getBobberX(), rod.getBobberY() - 20,
                "Hot spot!",
                Color.web("#FFD966")
        ));
        return true;
    }

    // =================================
    // หมอก: จุดแสงเรือง + เสียงหวูดเรือ
    // =================================

    /** ตอนหมอก: จุดแสงโผล่ 1 จุดต่อหมอก (หลังหมอกลง 8-15 วินาที) */
    private void updateGlowSpot(double deltaTime) {
        if (!weather.isFoggy()) {
            // หมอกจาง → พร้อมสำหรับหมอกรอบหน้า
            glowSpawnedThisFog = false;
            glowTimer = 8 + random.nextDouble() * 7;
            return;
        }

        // เสียงหวูดเรือดังมาไกล ๆ ทุก 25-40 วินาที
        foghornTimer -= deltaTime;
        if (foghornTimer <= 0) {
            SoundManager.play("foghorn");
            foghornTimer = 25 + random.nextDouble() * 15;
        }

        if (glowSpawnedThisFog) {
            return;
        }

        glowTimer -= deltaTime;
        if (glowTimer <= 0) {
            double[] spot = hotspotPlanner.randomSpot();
            glowSpot = new GlowSpot(spot[0], spot[1]);
            effects.add(glowSpot);
            glowSpawnedThisFog = true;

            effects.add(new FloatingText(player.getX(), player.getY() - 60,
                    "Something glows in the fog...", Color.web("#FFE680")));
        }
    }

    /** ทุ่นตกในวงแสงไหม ถ้าใช่ใช้จุดนั้นไปเลย */
    private boolean checkGlowSpot() {
        if (glowSpot == null || !glowSpot.isAlive()) {
            return false;
        }

        if (!glowSpot.contains(rod.getBobberX(), rod.getBobberY())) {
            return false;
        }

        glowSpot.consume();
        effects.add(new FloatingText(
                rod.getBobberX(), rod.getBobberY() - 20,
                "Glowing water!",
                Color.web("#FFE680")
        ));
        return true;
    }

    // =================================
    // พายุ: ฟ้าแลบ + ฟ้าร้อง
    // =================================

    private void updateStorm(double deltaTime) {
        // แสงวาบค่อย ๆ จาง
        lightningFlash = Math.max(0, lightningFlash - deltaTime * 2.5);

        if (!weather.isStorm()) {
            return;
        }

        lightningTimer -= deltaTime;
        if (lightningTimer <= 0) {
            lightningFlash = 1.0;
            SoundManager.play("thunder");
            lightningTimer = 5 + random.nextDouble() * 6;   // ครั้งต่อไปอีก 5-11 วินาที
        }
    }

    // =================================
    // เงาปลาบอส
    // =================================

    /**
     * ถามตัวตัดสิน (BossSpawner) ทุกเฟรมว่าเงาบอสควรโผล่ไหม
     * Demo Mode: ถ้าเป็นกลางคืนและบอสยังไม่เคยโผล่ ให้ฝนตกเลย (ไว้อัดวิดีโอ)
     */
    private void updateBossShadow(double deltaTime) {
        // แผนที่นี้มีบอสตัวไหน (ไม่มี = ไม่ต้องทำอะไร)
        BossSpawner spawner = findSpawner(map.getBossName());
        if (spawner == null) {
            return;
        }

        // Demo Mode: กลางคืนแรกบังคับอากาศให้บอสโผล่ได้
        // Old Whiskers = ฝนตก, Kraken = พายุ
        boolean demoNight = demoBoss && clock.isNight() && !spawner.hasAppeared();
        if (demoNight && spawner.getBoss() instanceof OldWhiskers && !weather.isRaining()) {
            weather.startRain(70);
        }
        if (demoNight && spawner.getBoss() instanceof Kraken && !weather.isStorm()) {
            weather.startStorm(70);
        }

        // เคยจับบอสแล้ว = โอกาสโผล่ลดลง
        if (collection != null) {
            spawner.setCaughtBefore(collection.hasDiscovered(spawner.getBoss().getName()));
        }

        int nightNumber = BossSpawner.getNightNumber(clock.getDay(), clock.getHour());
        boolean appear = spawner.update(deltaTime, clock.isNight(), weather.getType(), nightNumber);

        if (appear) {
            spawnBossShadow(spawner.getBoss());
        }
    }

    /** สร้างตัวสุ่มเงาให้บอสทุกตัวใน BossData */
    private ArrayList<BossSpawner> createBossSpawners() {
        ArrayList<BossSpawner> list = new ArrayList<>();

        for (BossFish boss : BossData.getAllBosses()) {
            list.add(new BossSpawner(boss, random));
        }
        return list;
    }

    /** ตัวสุ่มของบอสชื่อนี้ (ไม่มี = null) */
    private BossSpawner findSpawner(String bossName) {
        for (BossSpawner spawner : bossSpawners) {
            if (spawner.getBoss().getName().equals(bossName)) {
                return spawner;
            }
        }
        return null;
    }

    /**
     * เงาบอสโผล่ในที่ที่เหวี่ยงถึง
     * - Kraken: น้ำลึกใกล้ปลายสะพาน + หนวดโผล่ขึ้นจากน้ำ (KrakenShadow)
     * - บอสอื่น: ที่เดียวกับฟองน้ำ (BossShadow)
     */
    private void spawnBossShadow(BossFish boss) {
        String message;

        if (boss instanceof Kraken) {
            double[] spot = hotspotPlanner.randomDeepSpot();
            bossShadow = new KrakenShadow(spot[0], spot[1], BossSpawner.SHADOW_SECONDS);
            message = "Tentacles rise near the end of the pier...";
        } else {
            double[] spot = hotspotPlanner.randomSpot();
            bossShadow = new BossShadow(spot[0], spot[1], BossSpawner.SHADOW_SECONDS);
            message = "Something huge is lurking in the river...";
        }

        effects.add(bossShadow);
        effects.add(new FloatingText(
                player.getX(), player.getY() - 60,
                message,
                Color.web("#9FD8FF")
        ));
    }

    /** ทุ่นตกในเงาบอสไหม ถ้าใช่เงาหายไปเลย (ได้ลองสู้ครั้งเดียว) */
    private boolean checkBossShadow() {
        if (bossShadow == null || !bossShadow.isAlive()) {
            return false;
        }

        if (!bossShadow.contains(rod.getBobberX(), rod.getBobberY())) {
            return false;
        }

        bossShadow.consume();
        effects.add(new FloatingText(
                rod.getBobberX(), rod.getBobberY() - 20,
                "!!!",
                Color.web("#FF5E7E")
        ));
        return true;
    }

    /** ทุ่นล่าสุดตกในเงาบอสไหม (GameScreen ใช้ตัดสินว่าจะได้บอส) */
    public boolean wasBossCast() {
        return lastCastBoss;
    }

    /** ชื่อบอสของแผนที่นี้ (แม่น้ำ = Old Whiskers, ทะเล = Kraken) */
    public String getBossName() {
        return map.getBossName();
    }

    /** สมุดสะสมของผู้เล่น (ใช้ดูว่าเคยจับบอสแล้วหรือยัง) */
    public void setCollection(FishCollection collection) {
        this.collection = collection;
    }

    /** อากาศกลับเป็นแจ่มใสทันที ฝน/พายุ/หมอกหยุดหมด (ใช้ตอนนอนข้ามเวลาที่กองไฟ) */
    public void stopRain() {
        weather.stopRain();
    }

    /** เอาเงาบอสที่ค้างอยู่ออก (ใช้ตอนนอนข้ามเวลา: เช้าแล้วบอสต้องไม่อยู่ต่อ) */
    public void clearBossShadow() {
        if (bossShadow != null) {
            bossShadow.consume();
            bossShadow = null;
        }
    }

    /** Demo Mode: คืนแรกฝนตกและเงาบอสโผล่แน่นอน */
    public void setDemoBoss(boolean demoBoss) {
        this.demoBoss = demoBoss;

        // บอสทุกตัวโผล่แน่นอนครั้งแรก (Kraken ต้องซื้อตั๋วไปทะเลก่อน — Demo มีเงินพอ)
        for (BossSpawner spawner : bossSpawners) {
            spawner.setGuaranteed(demoBoss);
        }
    }

    /** หาสิ่งที่ผู้เล่นยืนอยู่ใกล้ (ใช้ interface ไม่ต้องสนว่าเป็นร้านหรือบอร์ด) */
    private void findNearbyObject() {
        nearbyObject = null;

        for (Interactable object : interactables) {
            if (object.isNear(player.getX(), player.getFeetY())) {
                nearbyObject = object;
                break;
            }
        }
    }

    private void updateEffects(double deltaTime) {
        // วนจากท้ายไปหน้า เพื่อให้ลบเอฟเฟกต์ที่หมดอายุออกระหว่างวนได้
        for (int i = effects.size() - 1; i >= 0; i--) {
            Effect effect = effects.get(i);
            effect.update(deltaTime);

            if (!effect.isAlive()) {
                effects.remove(i);
            }
        }
    }

    // =================================
    // 3. ตรวจว่าเดินไปตรงไหนได้
    // =================================

    private void updatePlayer(double deltaTime) {
        player.updateShow(deltaTime);

        // ตอนชาร์จพลังเดินได้ แต่ตอนรอปลา / ดึงปลา ยืนนิ่ง (ทุ่นอยู่ในน้ำแล้ว)
        if (isMoveLocked() || fishingInProgress) {
            player.stand();
            return;
        }

        // ตัวละครบอกว่าอยากเดินไปไหน
        double[] next = player.getNextPosition(deltaTime, up, down, left, right);
        double newX = next[0];
        double newY = next[1];

        double oldX = player.getX();
        double oldY = player.getY();

        double waterY = background.getWaterY();
        double shoreLimit = waterY - 55;

        double dockMinX = background.getDockLeft() + 14;
        double dockMaxX = background.getDockRight() - 14;

        // ถ้ายืนอยู่บนท่าเรือ ห้ามเดินออกด้านข้างตกน้ำ
        boolean wasOnDock = oldY > shoreLimit;
        if (wasOnDock) {
            newX = Math.max(dockMinX, Math.min(dockMaxX, newX));
        }

        // ขอบซ้าย/ขวาของโลก
        newX = Math.max(30, Math.min(WorldLayout.WORLD_WIDTH - 30, newX));

        // เดินลงท่าเรือได้ ถ้าอยู่ในแนวท่าเรือ
        boolean inDockLane = newX >= dockMinX && newX <= dockMaxX;
        double maxY = inDockLane ? background.getDockEnd() - 20 : shoreLimit;

        newY = Math.max(40, Math.min(maxY, newY));

        // ชนสิ่งก่อสร้าง: ลองขยับทีละแกน ถ้าแกนไหนชนก็ไม่ขยับแกนนั้น
        if (isBlocked(newX, oldY)) {
            newX = oldX;
        }
        if (isBlocked(newX, newY)) {
            newY = oldY;
        }

        player.setPosition(newX, newY);
    }

    /** ตรวจว่าเท้าตัวละครที่ตำแหน่งนี้ชนสิ่งก่อสร้างไหม */
    private boolean isBlocked(double x, double y) {
        for (WorldObject object : worldObjects) {
            if (object.blocks(x, y + 12)) {
                return true;
            }
        }
        return false;
    }

    // =================================
    // 4. วาดทุกอย่างตามลำดับความลึก
    // =================================

    private void drawWorld() {
        GraphicsContext gc = getGraphicsContext2D();

        // กล้องเลื่อนตามตัวละคร แล้วบอกฉากหลังว่าจอเห็นส่วนไหน (วาดเฉพาะส่วนนั้น)
        camera.follow(player.getX(), player.getY(), getWidth(), getHeight());
        background.setView(camera.getX(), camera.getY(), getWidth(), getHeight());

        // พื้นนอกโลก (เห็นเฉพาะตอนจอใหญ่กว่าโลก)
        gc.setFill(Color.web("#2F6B33"));
        gc.fillRect(0, 0, getWidth(), getHeight());

        // ---------- วาดในพิกัดโลก ----------
        // save() จำสถานะเดิมไว้, translate() เลื่อนจุด (0, 0) ของการวาดตามกล้อง
        gc.save();
        gc.translate(-camera.getX(), -camera.getY());

        // ชั้นพื้น + วงคลื่นบนน้ำ
        background.drawGround(gc, time);
        drawRainRipples(gc);
        drawEffects(gc, true);

        // ต้นไม้และสิ่งก่อสร้างที่อยู่ด้านหลังตัวละคร
        background.drawObjects(gc, time, player.getFeetY(), true);
        drawWorldObjects(gc, true);

        rod.drawBobber(gc);

        // หันขึ้น: คันเบ็ดอยู่หลังตัวละคร
        if (player.getDirection().equals("UP")) {
            rod.drawRod(gc);
            player.draw(gc, time);
        } else {
            player.draw(gc, time);
            rod.drawRod(gc);
        }

        // ต้นไม้และสิ่งก่อสร้างที่อยู่ด้านหน้าตัวละคร
        background.drawObjects(gc, time, player.getFeetY(), false);
        drawWorldObjects(gc, false);

        drawEffects(gc, false);
        background.drawSky(gc, time);

        // กลับมาวาดในพิกัดจอ
        gc.restore();

        // ---------- ความมืดและฝน ทับทั้งจอ (พิกัดจอ) ----------
        drawDarkness(gc);
        drawFog(gc);
        drawRain(gc);
        drawLightning(gc);

        // ---------- ป้ายต่าง ๆ อยู่บนสุด (ติดตัวละคร จึงวาดในพิกัดโลกอีกครั้ง) ----------
        gc.save();
        gc.translate(-camera.getX(), -camera.getY());
        rod.drawIndicators(gc);
        drawInteractPrompt(gc);
        gc.restore();
    }

    /** กลางคืน: ฉากมืดลงเป็นโทนน้ำเงิน แล้ววาดไฟของสิ่งก่อสร้างทับ */
    private void drawDarkness(GraphicsContext gc) {
        double darkness = clock.getDarkness();

        // ฝนตกทำให้มืดลงอีกนิด พายุมืดกว่านั้นอีก
        darkness += 0.12 * weather.getRainStrength();
        darkness += 0.13 * weather.getStormStrength();

        if (darkness <= 0) {
            return;
        }

        // ความมืดคลุมทั้งจอ (พิกัดจอ)
        gc.setFill(Color.rgb(10, 20, 60, Math.min(0.65, darkness)));
        gc.fillRect(0, 0, getWidth(), getHeight());

        // ไฟของสิ่งก่อสร้างอยู่ที่ตำแหน่งในโลก จึงต้องเลื่อนตามกล้องก่อนวาด
        gc.save();
        gc.translate(-camera.getX(), -camera.getY());
        for (WorldObject object : worldObjects) {
            object.drawNightLight(gc, clock.getDarkness());
        }
        gc.restore();
    }

    /** เม็ดฝนตกเป็นเส้นเฉียง */
    private void drawRain(GraphicsContext gc) {
        double strength = weather.getRainStrength();
        if (strength <= 0) {
            return;
        }

        // พายุ: เม็ดฝนหนาขึ้นและเฉียงมากขึ้น (ลมแรง)
        double storm = weather.getStormStrength();
        double slant = 5 + 9 * storm;

        gc.setStroke(Color.rgb(210, 230, 255, 0.6 * strength));
        gc.setLineWidth(1.5 + storm);

        int drops = (int) (MAX_RAIN_DROPS * strength);
        double width = getWidth() + 100;
        double height = getHeight() + 40;

        for (int i = 0; i < drops; i++) {
            // เม็ดฝนตกลงมาเรื่อย ๆ แล้ววนกลับขึ้นไปด้านบน (ใช้ % หารเอาเศษ)
            double x = (rainStartX[i] + time * (60 + 120 * storm)) % width - 50;
            double y = (rainStartY[i] + time * 520) % height - 20;
            gc.strokeLine(x, y, x - slant, y + 18);
        }
    }

    /** ฟ้าแลบตอนพายุ: จอขาววาบแล้วค่อย ๆ จาง */
    private void drawLightning(GraphicsContext gc) {
        if (lightningFlash <= 0) {
            return;
        }
        gc.setFill(Color.rgb(235, 240, 255, 0.55 * lightningFlash));
        gc.fillRect(0, 0, getWidth(), getHeight());
    }

    /**
     * หมอก: ม่านขาวบาง ๆ คลุมจอ + ก้อนหมอกลอยเลื่อนช้า ๆ
     * ก้อนหมอกเลื่อนตามกล้องครึ่งหนึ่ง (ดูมีระยะลึก) และวนซ้ำด้วย %
     */
    private void drawFog(GraphicsContext gc) {
        double fog = weather.getFogStrength();
        if (fog <= 0) {
            return;
        }

        gc.setFill(Color.rgb(225, 232, 238, 0.42 * fog));
        gc.fillRect(0, 0, getWidth(), getHeight());

        double width = getWidth() + 600;
        gc.setFill(Color.rgb(240, 244, 248, 0.26 * fog));
        for (int i = 0; i < 10; i++) {
            double drift = time * (8 + i % 3 * 4) - camera.getX() * 0.5;
            double x = ((i * 233 + drift) % width + width) % width - 300;
            double y = (i * 97) % (getHeight() + 100) - 60 - camera.getY() * 0.1 % 60;
            gc.fillOval(x, y, 380, 110);
        }
    }

    /** จุดกระเพื่อมบนผิวน้ำตอนฝนตก (กระจายทั่วแม่น้ำในโลก วาดเฉพาะที่อยู่ในจอ) */
    private void drawRainRipples(GraphicsContext gc) {
        double strength = weather.getRainStrength();
        if (strength <= 0) {
            return;
        }

        double waterY = background.getWaterY();
        double waterHeight = WorldLayout.WORLD_HEIGHT - waterY;

        gc.setStroke(Color.rgb(230, 245, 255, 0.5 * strength));
        gc.setLineWidth(1);

        // แม่น้ำใหญ่ขึ้นจากเดิม จึงเพิ่มจำนวนจุดให้ความหนาแน่นใกล้เคียงเดิม
        int count = (int) (360 * strength);
        for (int i = 0; i < count; i++) {
            double phase = (time * 1.5 + i * 0.37) % 1.0;
            double x = (i * 131.7 + Math.floor(time * 1.5 + i * 0.37) * 59) % WorldLayout.WORLD_WIDTH;
            double y = waterY + 10 + (i * 71.9) % (waterHeight - 15);
            double r = 2 + phase * 7;

            // อยู่นอกจอ ไม่ต้องวาด
            if (x < camera.getX() - 10 || x > camera.getX() + getWidth() + 10
                    || y < camera.getY() - 10 || y > camera.getY() + getHeight() + 10) {
                continue;
            }

            gc.strokeOval(x - r, y - r * 0.4, r * 2, r * 0.8);
        }
    }

    /** วาดเอฟเฟกต์ (บนผิวน้ำ หรือ ลอยอยู่ด้านบน) */
    private void drawEffects(GraphicsContext gc, boolean groundLayer) {
        for (Effect effect : effects) {
            if (effect.isGroundLayer() == groundLayer) {
                effect.draw(gc);
            }
        }
    }

    /** วาดสิ่งก่อสร้าง เรียงตามความลึกเทียบกับตัวละคร */
    private void drawWorldObjects(GraphicsContext gc, boolean behindPlayer) {
        for (WorldObject object : worldObjects) {
            boolean isBehind = object.getY() <= player.getFeetY();

            if (isBehind == behindPlayer) {
                object.draw(gc, time);
            }
        }
    }

    /** ป้าย "[E] ..." เหนือหัวตัวละคร เมื่อยืนใกล้สิ่งที่โต้ตอบได้ */
    private void drawInteractPrompt(GraphicsContext gc) {
        if (nearbyObject == null || isLocked() || fishingInProgress) {
            return;
        }

        String text = nearbyObject.getPromptText();
        double boxWidth = text.length() * 8 + 16;
        double x = player.getX() - boxWidth / 2;
        double y = player.getY() - 66 + Math.sin(time * 4) * 2;

        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 2, y - 2, boxWidth + 4, 24);
        gc.setFill(Color.web("#F4E3B5"));
        gc.fillRect(x, y, boxWidth, 20);

        gc.setFont(UIStyle.font(13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillText(text, player.getX(), y + 15);
        gc.setTextAlign(TextAlignment.LEFT);
    }
}
