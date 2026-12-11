package screen;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.util.Duration;

import exception.MissingIngredientException;
import exception.NotEnoughCoinsException;
import exception.OutOfBaitException;
import exception.SeaLockedException;
import model.Bait;
import model.catchitem.CatchItem;
import model.catchitem.Fish;
import model.Food;
import model.catchitem.JunkItem;
import model.Player;
import model.Recipe;
import model.buff.Buff;
import model.map.GameMap;
import model.map.RiverMap;
import model.map.SeaMap;
import model.quest.Quest;

import system.CookingSystem;
import system.FishingSystem;
import system.GameClock;
import system.Weather;
import system.WormDigging;
import system.SaveManager;
import system.ShopSystem;

import world.Aquarium;
import world.Boat;
import world.BossTrophy;
import world.Campfire;
import world.DigSpot;
import world.NoticeBoard;
import world.QuestBoard;
import world.ShopBuilding;
import world.WorldObject;

import java.io.IOException;
import java.util.ArrayList;
import screen.art.FishArt;
import screen.art.ItemArt;
import screen.panel.AquariumPanel;
import screen.panel.CollectionPanel;
import screen.panel.CookingPanel;
import screen.panel.InventoryPanel;
import screen.panel.MessageDialog;
import screen.panel.QuestPanel;
import screen.panel.ShopPanel;

/**
 * หน้าจอหลักของเกม
 *
 * ประกอบด้วย
 * - แถบด้านบน: เงิน เหยื่อ ปุ่มต่าง ๆ
 * - ตรงกลาง: โลกของเกม (FishingWorld) และหน้าต่างที่เปิดทับ (ร้านค้า สมุดสะสมปลา)
 * - แถบด้านล่าง: วิธีเล่น และสถานะ
 */
public class GameScreen {

    private final FishingSystem fishingSystem = new FishingSystem();
    private final ShopSystem shopSystem = new ShopSystem();
    private final WormDigging wormDigging = new WormDigging();
    private final CookingSystem cookingSystem = new CookingSystem();

    // Timeline ของ HUD ทำงานทุก 0.5 วินาที (ใช้นับเวลาบัฟด้วย)
    private static final double HUD_TICK = 0.5;

    // ตำแหน่งร้านค้าและกองไฟบนหาดแผนที่ทะเล (พิกัดโลก)
    private static final double SEA_SHOP_X = 900;
    private static final double SEA_SHOP_Y = 560;
    private static final double SEA_CAMPFIRE_X = 1500;
    private static final double SEA_CAMPFIRE_Y = 600;
    private static final double SEA_TROPHY_X = 1320;
    private static final double SEA_TROPHY_Y = 600;

    private final boolean demoMode;
    private final SaveManager saveManager;
    private final Runnable onExitToMenu;

    private Stage stage;
    private Player player;

    // แผนที่ที่อยู่ตอนนี้ (แม่น้ำ / ทะเล)
    private GameMap currentMap;

    // หน้าจอ
    private Scene scene;
    private FishingWorld world;
    private StackPane gameArea;

    private Label coinsLabel;
    private Label statusLabel;
    private Label catchResultLabel;
    private ComboBox<Bait> baitComboBox;
    private Button inventoryButton;
    private Button collectionButton;
    private Button menuButton;
    private Button cancelButton;

    private VBox resultPanel;
    private SequentialTransition resultAnimation;

    // การตกปลา
    private Timeline waitTimeline;
    private boolean hotspotCast = false;
    private boolean glowCast = false;     // ทุ่นตกในจุดแสงเรือง (หมอก) = ได้ปลาเรืองแสงแน่นอน

    // สภาพอากาศที่แสดงล่าสุด (ใช้ดูว่าอากาศเพิ่งเปลี่ยน จะได้บอกผู้เล่น)
    private String shownWeather = Weather.CLEAR;
    private boolean bossCast = false;    // ทุ่นตกในเงาบอส

    // เวลาและสภาพอากาศบนแถบด้านบน (อัปเดตทุกครึ่งวินาที)
    private Label timeLabel;
    private Label weatherLabel;
    private Timeline hudTimeline;
    private boolean rainSoundOn = false;

    // ป้ายบัฟจากอาหาร มุมซ้ายบนของฉากเกม (ซ่อนเมื่อไม่มีบัฟ)
    private VBox buffBox;
    private boolean fishing = false;

    // หน้าต่างที่เปิดทับอยู่ (ร้านค้า / สมุดสะสมปลา)
    private Node openPanel;

    // ชั้นเอฟเฟกต์ทับทั้งหน้าจอ: ของลอยเข้ากระเป๋า / เหรียญ / ป้ายเควสเสร็จ
    private RewardEffects rewardEffects;
    private FlowPane topBarPane;

    // ค่าครั้งก่อน ไว้เทียบว่าได้อะไรเพิ่ม (checkRewards)
    private boolean rewardsReady = false;
    private int lastCoins;
    private int lastFishCount;
    private int lastJunkCount;
    private int lastFoodCount;
    private int[] lastBaitCounts = new int[0];
    private final ArrayList<Quest> knownCompleteQuests = new ArrayList<>();

    // แถบปุ่มวาร์ปด้านซ้าย + สิ่งก่อสร้างที่วาร์ปไปได้ (แผนที่ทะเลไม่มีตู้ปลา/บอร์ดเควส = null)
    private QuickTravelBar travelBar;
    private boolean traveling = false;
    private WorldObject shopObject;
    private WorldObject campfireObject;
    private WorldObject aquariumObject;
    private WorldObject questBoardObject;

    /**
     * @param demoMode     true = โหมดทดลอง (ไม่บันทึกเกม)
     * @param onExitToMenu สิ่งที่ทำเมื่อกดกลับเมนูหลัก
     */
    public GameScreen(boolean demoMode, Runnable onExitToMenu) {
        this.demoMode = demoMode;
        this.onExitToMenu = onExitToMenu;
        this.saveManager = demoMode ? null : new SaveManager();
    }

    public void show(Stage stage, Player player) {
        this.stage = stage;
        this.player = player;

        // โลกของเกม
        world = new FishingWorld();
        world.setCastBonus(player.getReelStats().getCastBonus());

        // เวลาในเกมเดินต่อจากที่เซฟไว้
        world.setClock(player.getClock());
        world.setCollection(player.getCollection());   // บอสโผล่ยากขึ้นหลังจับได้แล้ว
        world.setOnCast(distanceRatio -> startWaiting(distanceRatio));

        // กดปุ่มเดินระหว่างรอปลากิน = ยกเลิกการตกปลา (ปลากินแล้ว waitTimeline เป็น null = ไม่ยกเลิก)
        world.setOnMoveWhileWaiting(() -> {
            if (waitTimeline != null) {
                cancelWaiting();
            }
        });

        // Demo Mode: คืนแรกฝนตกและเงาบอสโผล่แน่นอน (ไว้อัดวิดีโอ)
        if (demoMode) {
            world.setDemoBoss(true);
        }

        // แผนที่ที่อยู่ตอนออกเกมครั้งก่อน (เซฟเก่า = แม่น้ำ, เริ่มที่หน้ากองไฟ)
        currentMap = GameMap.createMap(player.getMapId());
        if (currentMap instanceof SeaMap) {
            world.changeMap(currentMap);
        }
        fishingSystem.setMap(currentMap);

        // สิ่งก่อสร้างที่กด E ได้ ของแผนที่นี้
        addMapObjects();

        gameArea = new StackPane(world);

        // ฉากเกมหดได้เสมอ (ถ้าแถบด้านบนขึ้น 2 แถวบนจอเล็ก ฉากจะเตี้ยลง ไม่ดันแถบด้านล่างหลุดจอ)
        gameArea.setMinSize(0, 0);

        gameArea.widthProperty().addListener((obs, oldValue, newValue) ->
                world.setWidth(newValue.doubleValue())
        );
        gameArea.heightProperty().addListener((obs, oldValue, newValue) -> {
            world.setHeight(newValue.doubleValue());

            // หน้าต่างเปลี่ยนขนาดระหว่างเปิดหน้าต่างซ้อน: ย่อ/ขยายหน้าต่างนั้นให้พอดีอีกครั้ง
            if (openPanel != null) {
                fitPanelToArea(openPanel);
            }
        });
        gameArea.setOnMouseClicked(event -> {
            if (openPanel == null) {
                world.requestFocus();
            }
        });

        createResultPanel();
        createBuffBox();
        refreshTravelBar();

        BorderPane root = new BorderPane();
        topBarPane = createTopBar();
        root.setTop(topBarPane);
        root.setCenter(gameArea);
        root.setBottom(createBottomBar());

        // ชั้นเอฟเฟกต์ทับทั้งหน้าจอ (ของลอยจากฉากเกมขึ้นไปที่ปุ่มบนแถบด้านบนได้)
        rewardEffects = new RewardEffects();
        StackPane screenRoot = new StackPane(root, rewardEffects);
        topBarPane.heightProperty().addListener((obs, oldValue, newValue) ->
                rewardEffects.setToastTop(newValue.doubleValue() + 12)
        );

        // ใช้ Scene เดิมของหน้าต่าง แล้วเปลี่ยนแค่เนื้อหาข้างใน (setRoot)
        // ถ้าสร้าง Scene ใหม่พร้อมกำหนดขนาด หน้าต่างจะถูกย่อลงเหลือขนาดนั้น
        if (stage.getScene() == null) {
            scene = new Scene(screenRoot, 1280, 720);
            UIStyle.applyTheme(scene);
            stage.setScene(scene);
        } else {
            scene = stage.getScene();
            scene.setRoot(screenRoot);
        }

        stage.setTitle("Fishing Simulator");
        stage.setMaximized(true);
        stage.show();

        // ปิดหน้าต่างเกม = บันทึกอัตโนมัติ
        stage.setOnCloseRequest(event -> saveGame(false));

        SoundManager.startMusic();
        startHudClock();
        Platform.runLater(() -> world.requestFocus());
    }

    /**
     * ใส่สิ่งก่อสร้างของแผนที่ที่อยู่ตอนนี้
     * - ทุกแผนที่มีเรือที่ปลายท่าเรือ
     * - ทะเล: ร้านค้าริมหาด + กองไฟ (ขายปลา นอน ทำอาหารได้โดยไม่ต้องกลับแม่น้ำ)
     * - แม่น้ำ: หมู่บ้านเต็ม (ร้าน บอร์ด กองดิน กองไฟ ตู้ปลา บอร์ดเควส ถ้วยบอส)
     */
    private void addMapObjects() {
        // เรือ: ไปทะเล (ครั้งแรกซื้อตั๋ว) / กลับแม่น้ำ
        world.addWorldObject(new Boat(currentMap, player, () -> useBoat()));

        if (currentMap instanceof SeaMap) {
            shopObject = new ShopBuilding(SEA_SHOP_X, SEA_SHOP_Y, () -> openShop());
            campfireObject = new Campfire(SEA_CAMPFIRE_X, SEA_CAMPFIRE_Y,
                    player.getClock(), () -> openCampfireMenu());
            aquariumObject = null;
            questBoardObject = null;

            world.addWorldObject(shopObject);
            world.addWorldObject(campfireObject);
            // ถ้วย Kraken ระหว่างร้านกับกองไฟฝั่งทะเล
            world.addWorldObject(new BossTrophy(world.getBossName(), SEA_TROPHY_X, SEA_TROPHY_Y,
                    player.getCollection(), () -> openCollection()));
            return;
        }

        // เก็บไว้ในตัวแปรด้วย เพื่อให้แถบปุ่มวาร์ปรู้ตำแหน่ง
        shopObject = new ShopBuilding(() -> openShop());
        campfireObject = new Campfire(player.getClock(), () -> openCampfireMenu());
        aquariumObject = new Aquarium(player.getCollection(), player.getTank(), () -> openAquarium());
        questBoardObject = new QuestBoard(player.getQuests(), () -> openQuestBoard());

        world.addWorldObject(shopObject);
        world.addWorldObject(new NoticeBoard(() -> openCollection()));
        world.addWorldObject(new DigSpot(wormDigging, () -> digWorms()));
        // กองไฟ: กด E แล้วเลือกพักผ่อน หรือทำอาหาร
        world.addWorldObject(campfireObject);
        // ตู้ปลา: เลือกปลาโชว์ (สมุดสะสมปลาเปิดที่บอร์ดหรือปุ่มบน HUD)
        world.addWorldObject(aquariumObject);
        // บอร์ดเควส: ดูเควส 3 ข้อและรับรางวัล
        world.addWorldObject(questBoardObject);
        // ถ้วยบอส: แท่นว่าง (กด E = คำใบ้) / จับบอสได้แล้วมีรูปปั้นทอง (กด E = เปิดสมุดสะสม)
        world.addWorldObject(new BossTrophy(world.getBossName(), player.getCollection(), () -> openCollection()));
    }

    /** อัปเดตเวลาและสภาพอากาศบนแถบด้านบน ทุกครึ่งวินาที */
    private void startHudClock() {
        hudTimeline = new Timeline(new KeyFrame(Duration.seconds(HUD_TICK), event -> {
            updateTimeAndWeather();
            updateBuff();
        }));
        hudTimeline.setCycleCount(Timeline.INDEFINITE);
        hudTimeline.play();
        updateTimeAndWeather();
        refreshBuffBox();
    }

    private void updateTimeAndWeather() {
        timeLabel.setText(world.getClock().getTimeText());

        String weatherType = world.getWeatherType();
        String text = world.isNight() ? "NIGHT" : "DAY";
        if (weatherType.equals(Weather.STORM)) {
            text += " · STORM";
        } else if (weatherType.equals(Weather.RAIN)) {
            text += " · RAIN";
        } else if (weatherType.equals(Weather.FOG)) {
            text += " · FOG";
        }
        weatherLabel.setText(text);

        // บอกผู้เล่นเมื่อพายุเข้า / หมอกลง
        if (!weatherType.equals(shownWeather)) {
            shownWeather = weatherType;
            if (!fishing && weatherType.equals(Weather.STORM)) {
                statusLabel.setText("A storm is coming! Fish bite very fast... and something stirs at sea.");
            } else if (!fishing && weatherType.equals(Weather.FOG)) {
                statusLabel.setText("Morning fog! Night fish are out, and something may glow in the water.");
            }
        }
        weatherLabel.setTextFill(world.isNight() ? Color.web("#9FB8FF") : Color.web(UIStyle.GOLD));

        // เปิด/ปิดเสียงฝนเมื่อฝนเริ่มหรือหยุด
        if (world.isRaining() != rainSoundOn) {
            rainSoundOn = world.isRaining();
            SoundManager.setRain(rainSoundOn);

            if (rainSoundOn && !fishing && weatherType.equals(Weather.RAIN)) {
                statusLabel.setText("It's raining! Fish bite faster.");
            }
        }
    }

    // =================================
    // สร้างหน้าจอ
    // =================================

    /**
     * แถบด้านบน ใช้ FlowPane = เรียงของต่อกันเหมือน HBox
     * แต่ถ้าจอแคบจนที่ไม่พอ จะขึ้นแถวใหม่เอง (ไม่ตัดข้อความเป็น ...)
     */
    private FlowPane createTopBar() {
        coinsLabel = UIStyle.createLabel("", 17);

        Circle coinIcon = new Circle(9, Color.web(UIStyle.GOLD));
        coinIcon.setStroke(Color.web("#B8860B"));
        coinIcon.setStrokeWidth(2);

        HBox coinBox = new HBox(6, coinIcon, coinsLabel);

        // เวลาในเกม และ กลางวัน/กลางคืน/ฝน
        timeLabel = UIStyle.createLabel("", 15);
        weatherLabel = UIStyle.createLabel("", 13);
        VBox timeBox = new VBox(0, timeLabel, weatherLabel);
        timeBox.setAlignment(Pos.CENTER);
        coinBox.setAlignment(Pos.CENTER);

        // ป้ายบนแถบด้านบนห้ามขึ้นบรรทัดใหม่/ถูกตัด (ถ้าที่ไม่พอ FlowPane จะย้ายไปแถวใหม่ทั้งชิ้น)
        timeLabel.setMinWidth(Region.USE_PREF_SIZE);
        weatherLabel.setMinWidth(Region.USE_PREF_SIZE);
        coinsLabel.setMinWidth(Region.USE_PREF_SIZE);

        baitComboBox = new ComboBox<>();
        UIStyle.styleComboBox(baitComboBox);
        baitComboBox.setFocusTraversable(false);

        // รูปเหยื่อที่เลือกอยู่ (เปลี่ยนตามที่เลือกใน ComboBox)
        Canvas baitIcon = new Canvas(32, 32);
        baitComboBox.valueProperty().addListener((obs, oldBait, newBait) -> {
            baitIcon.getGraphicsContext2D().clearRect(0, 0, 32, 32);
            if (newBait != null) {
                ItemArt.draw(baitIcon.getGraphicsContext2D(), newBait.getName(), 0, 0, 2);
            }
        });

        inventoryButton = createHudButton("INVENTORY");
        // กดซ้ำตอนเปิดอยู่ = ปิด, เปิดหน้าต่างอื่นอยู่ = สลับมาหน้านี้
        inventoryButton.setOnAction(event -> {
            if (openPanel instanceof InventoryPanel) {
                closeOverlay();
            } else {
                showInventory();
            }
        });

        collectionButton = createHudButton("COLLECTION");
        collectionButton.setOnAction(event -> {
            if (openPanel instanceof CollectionPanel) {
                closeOverlay();
            } else {
                openCollection();
            }
        });

        // ปุ่มเปิด/ปิดเสียง + แถบปรับความดัง (ปรับเสร็จแล้วคืนโฟกัสให้ฉากเกม)
        VolumeControls volumeControls = new VolumeControls(() -> world.requestFocus());

        menuButton = createHudButton(demoMode ? "MENU" : "SAVE & MENU");
        menuButton.setOnAction(event -> exitToMenu());

        FlowPane topBar = new FlowPane(16, 6);
        topBar.setAlignment(Pos.CENTER);
        topBar.setRowValignment(javafx.geometry.VPos.CENTER);
        topBar.setPadding(new Insets(10));
        topBar.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #A0703C, #7A5230);"
                        + "-fx-border-color: transparent transparent " + UIStyle.WOOD_DARK + " transparent;"
                        + "-fx-border-width: 0 0 4 0;"
        );

        if (demoMode) {
            Label demoLabel = UIStyle.createLabel("DEMO MODE", 15);
            demoLabel.setTextFill(Color.web("#FF9E7A"));
            topBar.getChildren().add(demoLabel);
        }

        topBar.getChildren().addAll(
                timeBox,
                coinBox,
                UIStyle.createLabel("Bait:", 15),
                baitIcon,
                baitComboBox,
                inventoryButton,
                collectionButton,
                volumeControls,
                menuButton
        );

        // บอกความกว้างจริงให้ FlowPane รู้ว่าต้องขึ้นแถวใหม่ตรงไหน
        topBar.widthProperty().addListener((obs, oldValue, newValue) ->
                topBar.setPrefWrapLength(newValue.doubleValue())
        );

        refreshHud();

        // เลือก Basic Bait เป็นค่าเริ่มต้น
        baitComboBox.setValue(player.findBait("Basic Bait"));

        return topBar;
    }

    private Button createHudButton(String text) {
        Button button = UIStyle.createButton(text);
        button.setFocusTraversable(false);
        return button;
    }

    /** แถบด้านล่าง (วิธีเล่น + ข้อความสถานะ) — จอแคบจะขึ้นแถวใหม่แบบแถบด้านบน */
    private FlowPane createBottomBar() {
        Label instruction = new Label(
                "WASD: Move | Hold & Release SPACE / Click: Cast | E: Interact"
        );
        instruction.setTextFill(Color.web("#D8EBC8"));
        instruction.setFont(UIStyle.font(13));
        UIStyle.allowWrap(instruction);

        statusLabel = new Label("Walk to the river and cast your fishing rod!");
        statusLabel.setFont(UIStyle.font(15));
        statusLabel.setTextFill(Color.web(UIStyle.GOLD));
        UIStyle.allowWrap(statusLabel);

        cancelButton = createHudButton("CANCEL FISHING");
        cancelButton.setVisible(false);
        cancelButton.setManaged(false);
        cancelButton.setOnAction(event -> cancelWaiting());

        FlowPane bottomBar = new FlowPane(20, 4, instruction, statusLabel, cancelButton);
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.setRowValignment(javafx.geometry.VPos.CENTER);
        bottomBar.widthProperty().addListener((obs, oldValue, newValue) ->
                bottomBar.setPrefWrapLength(newValue.doubleValue())
        );
        bottomBar.setPadding(new Insets(10));
        bottomBar.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #4E7D42, #3A5F31);"
                        + "-fx-border-color: #2A4523 transparent transparent transparent;"
                        + "-fx-border-width: 4 0 0 0;"
        );

        return bottomBar;
    }

    /** กรอบแสดงผลปลาที่จับได้ (ซ่อนไว้ก่อน) */
    private void createResultPanel() {
        catchResultLabel = new Label();
        catchResultLabel.setFont(UIStyle.font(17));
        catchResultLabel.setTextFill(Color.WHITE);
        catchResultLabel.setWrapText(true);
        catchResultLabel.setAlignment(Pos.CENTER);
        catchResultLabel.setTextAlignment(TextAlignment.CENTER);

        resultPanel = new VBox(8, catchResultLabel);
        resultPanel.setAlignment(Pos.CENTER);
        resultPanel.setPadding(new Insets(15));
        resultPanel.setMaxWidth(380);
        resultPanel.setMaxHeight(Region.USE_PREF_SIZE);
        UIStyle.stylePanel(resultPanel);

        resultPanel.setVisible(false);
        resultPanel.setManaged(false);
        resultPanel.setMouseTransparent(true);

        gameArea.getChildren().add(resultPanel);
        StackPane.setAlignment(resultPanel, Pos.TOP_CENTER);
        StackPane.setMargin(resultPanel, new Insets(15));
    }

    /** ป้ายบัฟจากอาหาร มุมซ้ายบนของฉากเกม: ไอคอนอาหาร + ชื่อ + เวลาที่เหลือ */
    private void createBuffBox() {
        // กินได้หลายอย่าง: 1 แถวต่อ 1 บัฟ (สร้างแถวใหม่ทุกครั้งที่อัปเดตใน refreshBuffBox)
        buffBox = new VBox(6);
        buffBox.setAlignment(Pos.CENTER_LEFT);
        buffBox.setPadding(new Insets(6, 12, 6, 8));
        buffBox.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        buffBox.setMouseTransparent(true);
        UIStyle.stylePanel(buffBox);

        gameArea.getChildren().add(buffBox);
        StackPane.setAlignment(buffBox, Pos.TOP_LEFT);
        StackPane.setMargin(buffBox, new Insets(12));
    }

    /** นับเวลาบัฟ (ทุก 0.5 วินาที) หยุดนับตอนเปิดหน้าต่างร้าน/กระเป๋า/ทำอาหาร */
    private void updateBuff() {
        if (openPanel == null && player.updateBuff(HUD_TICK)) {
            // บัฟหมด: ระยะเหวี่ยงกลับเป็นค่าเดิม (ถ้าเป็น Fish Soup)
            world.setCastBonus(player.getReelStats().getCastBonus());
            world.showMessage("Buff wore off", Color.web("#D8C9A3"));

            if (!fishing) {
                statusLabel.setText("Your food buff wore off. Cook again at the campfire!");
            }
        }
        refreshBuffBox();
    }

    /** อัปเดตป้ายบัฟ 1 แถวต่อ 1 บัฟ (ไม่มีบัฟ = ซ่อน, เหลือไม่ถึง 10 วินาที = ตัวแดง) */
    private void refreshBuffBox() {
        ArrayList<Buff> buffs = player.getBuffs();

        buffBox.setVisible(!buffs.isEmpty());
        buffBox.getChildren().clear();

        for (Buff buff : buffs) {
            Canvas icon = new Canvas(32, 32);
            GraphicsContext gc = icon.getGraphicsContext2D();
            ItemArt.draw(gc, buff.getFoodName(), 0, 0, 2);

            Label label = UIStyle.createLabel(buff.getFoodName() + "  " + buff.getTimeText() + "\n" + buff.getDescription(), 13);
            label.setTextFill(buff.getRemainingSeconds() <= 10 ? Color.web("#FF6B6B") : Color.web(UIStyle.GOLD));

            HBox row = new HBox(8, icon, label);
            row.setAlignment(Pos.CENTER_LEFT);
            buffBox.getChildren().add(row);
        }
    }

    /** อัปเดตเงินและจำนวนเหยื่อบนแถบด้านบน */
    private void refreshHud() {
        coinsLabel.setText("Coins: " + player.getCoins());

        // ตั้งค่าเป็น null ก่อน เพื่อบังคับให้ ComboBox แสดงจำนวนเหยื่อใหม่
        Bait selected = baitComboBox.getValue();
        baitComboBox.setValue(null);
        baitComboBox.getItems().setAll(player.getBaits());
        baitComboBox.setValue(selected);

        checkRewards();
    }

    /**
     * เทียบของกับครั้งก่อนที่อัปเดต HUD แล้วเล่นเอฟเฟกต์ของที่ได้เพิ่ม
     * - เงินเพิ่ม = เหรียญลอยเข้าตัวเลข Coins
     * - ปลา / ขยะ / อาหาร / เหยื่อ เพิ่ม = รูปของลอยเข้าปุ่ม INVENTORY
     * - เควสเพิ่งเสร็จ = ป้ายแจ้งเตือนมุมขวาบน
     * ครั้งแรก (เริ่มเกม) แค่จำค่าไว้ ไม่มีเอฟเฟกต์
     */
    private void checkRewards() {
        ArrayList<Bait> baits = player.getBaits();
        ArrayList<Fish> fishes = player.getInventory().getFishes();
        ArrayList<JunkItem> junkItems = player.getInventory().getJunkItems();
        ArrayList<Food> foods = player.getInventory().getFoods();

        if (rewardsReady && rewardEffects != null) {
            double[] start = getRewardStart();
            double delay = 0.3;

            if (player.getCoins() > lastCoins) {
                rewardEffects.flyCoins(player.getCoins() - lastCoins, start[0], start[1], coinsLabel);
            }

            // ของที่ได้ล่าสุดอยู่ท้ายรายการเสมอ
            if (fishes.size() > lastFishCount) {
                Fish fish = fishes.get(fishes.size() - 1);
                rewardEffects.flyIcon(FishArt.createCanvas(fish.getName(), 2, fish.isShiny()),
                        start[0], start[1], inventoryButton, delay);
                delay += 0.15;
            }
            if (junkItems.size() > lastJunkCount) {
                delay = flyItemIcon(junkItems.get(junkItems.size() - 1).getName(), start, delay);
            }
            if (foods.size() > lastFoodCount) {
                delay = flyItemIcon(foods.get(foods.size() - 1).getName(), start, delay);
            }
            for (int i = 0; i < baits.size() && i < lastBaitCounts.length; i++) {
                if (baits.get(i).getQuantity() > lastBaitCounts[i]) {
                    delay = flyItemIcon(baits.get(i).getName(), start, delay);
                }
            }

            for (Quest quest : player.getQuests().getQuests()) {
                if (quest.isComplete() && !knownCompleteQuests.contains(quest)) {
                    rewardEffects.showQuestToast(quest.getDescription());
                }
            }
        }

        // จำค่าไว้เทียบครั้งหน้า
        lastCoins = player.getCoins();
        lastFishCount = fishes.size();
        lastJunkCount = junkItems.size();
        lastFoodCount = foods.size();
        lastBaitCounts = new int[baits.size()];
        for (int i = 0; i < baits.size(); i++) {
            lastBaitCounts[i] = baits.get(i).getQuantity();
        }
        knownCompleteQuests.clear();
        for (Quest quest : player.getQuests().getQuests()) {
            if (quest.isComplete()) {
                knownCompleteQuests.add(quest);
            }
        }
        rewardsReady = true;
    }

    /** รูปของจาก ItemArt ลอยเข้าปุ่ม INVENTORY (ไม่มีรูป = ข้าม) แล้วคืนเวลารอของชิ้นถัดไป */
    private double flyItemIcon(String itemName, double[] start, double delay) {
        if (!ItemArt.hasIcon(itemName)) {
            return delay;
        }
        rewardEffects.flyIcon(ItemArt.createCanvas(itemName, 2), start[0], start[1], inventoryButton, delay);
        return delay + 0.15;
    }

    /** จุดเริ่มของเอฟเฟกต์ (พิกัด Scene): กลางหน้าต่างที่เปิดอยู่ หรือเหนือหัวตัวละคร */
    private double[] getRewardStart() {
        if (openPanel != null) {
            javafx.geometry.Bounds bounds = openPanel.localToScene(openPanel.getBoundsInLocal());
            return new double[]{
                    bounds.getMinX() + bounds.getWidth() / 2,
                    bounds.getMinY() + bounds.getHeight() / 2
            };
        }

        double[] position = world.getPlayerScreenPosition();
        javafx.geometry.Point2D point = world.localToScene(position[0], position[1]);
        return new double[]{point.getX(), point.getY()};
    }

    private void setFishingControlsDisabled(boolean disabled) {
        baitComboBox.setDisable(disabled);
        inventoryButton.setDisable(disabled);
        collectionButton.setDisable(disabled);
        menuButton.setDisable(disabled);
    }

    // =================================
    // การตกปลา
    // =================================

    /** 1. เหวี่ยงเบ็ดเสร็จ: เริ่มรอปลากินเหยื่อ */
    private void startWaiting(double distanceRatio) {
        Bait selectedBait = baitComboBox.getValue();

        if (selectedBait == null) {
            statusLabel.setText("Please select bait!");
            world.cancelFishing();
            return;
        }

        // ตรวจว่ายังมีเหยื่อเหลือไหม
        try {
            selectedBait.checkAvailable();
        } catch (OutOfBaitException e) {
            statusLabel.setText(e.getMessage());
            world.cancelFishing();
            return;
        }

        fishing = true;
        hideResultPanel();
        setFishingControlsDisabled(true);
        world.setFishingInProgress(true);

        cancelButton.setVisible(true);
        cancelButton.setManaged(true);

        // กด ESC เพื่อยกเลิกระหว่างรอ
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && waitTimeline != null) {
                cancelWaiting();
                event.consume();
            }
        });

        // บัฟจากอาหาร มีผลกับเวลารอปลา โอกาสปลาหายาก และโอกาสได้ขยะ
        fishingSystem.setActiveBuffs(player.getBuffs());

        // ทุ่นตกในเงาบอส / จุดฟองน้ำไหม / ฝนตกไหม
        bossCast = world.wasBossCast();
        hotspotCast = world.wasHotspotCast();
        glowCast = world.wasGlowCast();
        String weatherType = world.getWeatherType();

        // บอสกินเบ็ดเร็ว 3 วินาที (เงาอยู่ตรงนั้นแล้ว) ปลาปกติรอตามเหยื่อและอากาศ (ฝน/พายุเร็วขึ้น)
        int waitTime = bossCast ? 3 : fishingSystem.getWaitTime(selectedBait, weatherType);
        final int[] elapsedTime = {0};

        String prefix = "";
        if (bossCast) {
            prefix = "The water is shaking... ";
        } else if (glowCast) {
            prefix = "GLOWING WATER! ";
        } else if (hotspotCast) {
            prefix = "HOT SPOT! ";
        } else if (weatherType.equals(Weather.STORM)) {
            prefix = "Storm! ";
        } else if (weatherType.equals(Weather.RAIN)) {
            prefix = "Rain! ";
        }
        final String waitText = prefix + "Waiting for fish...";

        statusLabel.setText(waitText + " Time: 00:00");

        waitTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            elapsedTime[0]++;

            statusLabel.setText(String.format(
                    waitText + " Time: %02d:%02d",
                    elapsedTime[0] / 60,
                    elapsedTime[0] % 60
            ));

            if (elapsedTime[0] >= waitTime) {
                onFishBite(selectedBait, distanceRatio);
            }
        }));

        waitTimeline.setCycleCount(waitTime);
        waitTimeline.play();
    }

    /** ยกเลิกระหว่างรอปลา */
    private void cancelWaiting() {
        if (waitTimeline != null) {
            waitTimeline.stop();
            waitTimeline = null;
        }

        scene.setOnKeyPressed(null);
        world.cancelFishing();

        cancelButton.setVisible(false);
        cancelButton.setManaged(false);

        fishing = false;
        setFishingControlsDisabled(false);
        statusLabel.setText("Fishing cancelled. You can cast again!");

        Platform.runLater(() -> world.requestFocus());
    }

    /** 2. ปลากินเหยื่อ: สุ่มปลาแล้วเปิดมินิเกม */
    private void onFishBite(Bait bait, double distanceRatio) {
        waitTimeline.stop();
        waitTimeline = null;

        cancelButton.setVisible(false);
        cancelButton.setManaged(false);

        // สุ่มของที่ติดเบ็ด: ส่วนใหญ่เป็นปลา (ตามเวลาและจุดฟองน้ำ) บางครั้งเป็นขยะหรือหีบสมบัติ
        CatchItem item;

        if (bossCast) {
            // ทุ่นตกในเงาบอส: ได้สู้กับบอสแน่นอน
            item = fishingSystem.catchBoss(world.getBossName());
            statusLabel.setText(world.getBossName().toUpperCase() + " IS ON THE LINE!");
        } else {
            // หมอกทำให้ปลากลางคืนออกได้ (isNightFishTime = กลางคืน หรือ หมอก)
            boolean nightFish = world.isNightFishTime();

            if (glowCast) {
                // ทุ่นตกในจุดแสงเรือง: ได้ปลาแน่นอน (ไม่มีขยะ/หีบ) และเป็นปลาเรืองแสง
                Fish fish = fishingSystem.catchFish(bait, distanceRatio, nightFish, hotspotCast);
                fish.setShiny(true);
                item = fish;
            } else {
                item = fishingSystem.catchSomething(bait, distanceRatio, nightFish, hotspotCast);
            }
            statusLabel.setText("A FISH IS BITING!");
        }
        SoundManager.play("bite");

        // บอกมินิเกมว่าตกได้ตอนกลางคืนไหม / ในน้ำลึกไหม (ใช้นับเควส)
        FishingMinigame minigame = new FishingMinigame();
        minigame.setCatchPlace(world.isNight(), world.isBobberInDeepWater());

        minigame.show(
                stage,
                player,
                item,
                bait,
                distanceRatio,
                catchResultLabel,
                () -> refreshHud(),          // เมื่อใช้เหยื่อ
                () -> onFishingFinished()    // เมื่อจบมินิเกม
        );
    }

    /** 3. จบมินิเกม: แสดงผล บันทึก แล้วรอ 3 วินาทีก่อนเหวี่ยงใหม่ */
    private void onFishingFinished() {
        showResultPanel();
        refreshHud();
        saveGame(false);

        final int[] remaining = {3};
        statusLabel.setText("Next cast in 3 seconds");

        Timeline cooldown = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            remaining[0]--;
            if (remaining[0] > 0) {
                statusLabel.setText("Next cast in " + remaining[0] + " seconds");
            }
        }));

        cooldown.setCycleCount(3);
        cooldown.setOnFinished(event -> {
            fishing = false;
            world.setFishingInProgress(false);
            setFishingControlsDisabled(false);
            statusLabel.setText("Ready! You can cast again.");

            if (openPanel == null) {
                Platform.runLater(() -> world.requestFocus());
            }
        });

        cooldown.play();
    }

    // =================================
    // หน้าต่างที่เปิดทับ (ร้านค้า / สมุดสะสมปลา)
    // =================================

    private void openShop() {
        openOverlay(new ShopPanel(player, shopSystem, () -> closeOverlay(), () -> refreshHud()));
        statusLabel.setText("Welcome to the shop!");
    }

    private void openCollection() {
        if (fishing) {
            return;
        }
        openOverlay(new CollectionPanel(player, () -> closeOverlay()));
    }

    /** หน้าเลือกปลาโชว์ในตู้ปลา (เปลี่ยนแล้วเซฟทันที) */
    private void openAquarium() {
        if (fishing) {
            return;
        }
        openOverlay(new AquariumPanel(player, () -> closeOverlay(), () -> saveGame(false)));
    }

    /** หน้าบอร์ดเควส (รับรางวัลแล้วอัปเดต HUD และเซฟทันที) */
    private void openQuestBoard() {
        if (fishing) {
            return;
        }
        openOverlay(new QuestPanel(player, () -> closeOverlay(), () -> {
            refreshHud();
            saveGame(false);
        }));
    }

    private void openOverlay(Node panel) {
        if (fishing) {
            return;
        }

        // เปิดหน้าต่างเมนูอื่นอยู่ = ปิดอันเก่าก่อน แล้วเปิดอันใหม่ทันที
        // (มินิเกมย่างปลา / หน้าต่างอื่น ๆ สลับไม่ได้ กันกดพลาดกลางมินิเกม)
        if (openPanel != null) {
            if (!isMenuPanel(openPanel)) {
                return;
            }
            closeOverlay();
        }

        openPanel = panel;
        world.setInputLocked(true);

        fitPanelToArea(panel);
        gameArea.getChildren().add(panel);
        StackPane.setAlignment(panel, Pos.CENTER);
        panel.requestFocus();
    }

    /** หน้าต่างเมนูที่สลับไปหน้าอื่นได้ทันที (ไม่มีอะไรค้างระหว่างทำ) */
    private boolean isMenuPanel(Node panel) {
        return panel instanceof InventoryPanel
                || panel instanceof CollectionPanel
                || panel instanceof ShopPanel
                || panel instanceof AquariumPanel
                || panel instanceof QuestPanel
                || panel instanceof CookingPanel;
    }

    /**
     * หน้าต่างซ้อน (ร้าน กระเป๋า สมุดสะสม ฯลฯ) ห้ามใหญ่กว่าพื้นที่ฉากเกม
     * จอเล็ก = หน้าต่างเตี้ย/แคบลง ส่วนรายการข้างในเลื่อนได้ด้วย ScrollPane อยู่แล้ว
     */
    private void fitPanelToArea(Node panel) {
        if (!(panel instanceof Region)) {
            return;
        }
        Region region = (Region) panel;

        double areaWidth = gameArea.getWidth() - 20;
        double areaHeight = gameArea.getHeight() - 20;
        if (areaWidth <= 0 || areaHeight <= 0) {
            return;   // ยังไม่รู้ขนาดจอ (ตอนเริ่มเกม)
        }

        // ขนาดที่หน้าต่างอยากได้ (เช่น 760 x 580) แต่ไม่เกินพื้นที่ที่มี
        region.setMaxWidth(Math.min(region.prefWidth(-1), areaWidth));
        region.setMaxHeight(Math.min(region.prefHeight(-1), areaHeight));
    }

    /** เปลี่ยนหน้าต่างที่เปิดอยู่เป็นหน้าใหม่ทันที (ไม่คืนการควบคุมให้ฉากเกมระหว่างเปลี่ยน) */
    private void replaceOverlay(Node panel) {
        gameArea.getChildren().remove(openPanel);
        openPanel = panel;

        fitPanelToArea(panel);
        gameArea.getChildren().add(panel);
        StackPane.setAlignment(panel, Pos.CENTER);
        panel.requestFocus();
    }

    private void closeOverlay() {
        if (openPanel == null) {
            return;
        }

        gameArea.getChildren().remove(openPanel);
        openPanel = null;

        world.setInputLocked(false);

        // คันเบ็ดอาจถูกอัปเกรด หรือเพิ่งกิน Fish Soup ระยะเหวี่ยงจึงต้องอัปเดต
        world.setCastBonus(player.getReelStats().getCastBonus());

        refreshHud();
        saveGame(false);
        statusLabel.setText("Walk to the water and cast your fishing rod!");

        Platform.runLater(() -> world.requestFocus());
    }

    /** หน้ากระเป๋า: อุปกรณ์ เหยื่อ และปลาที่จับได้ */
    private void showInventory() {
        openOverlay(new InventoryPanel(player, () -> closeOverlay(), fish -> showOffFish(fish), food -> eatFood(food)));
    }

    // =================================
    // ชูปลาโชว์ / ขุดไส้เดือน / พักที่กองไฟ
    // =================================

    /** กดปุ่ม SHOW ในกระเป๋า: ปิดกระเป๋าแล้วตัวละครชูปลาขึ้นมาอวด */
    private void showOffFish(Fish fish) {
        closeOverlay();

        world.showFish(
                fish.getName(),
                String.format("%.2f kg  ·  %s", fish.getWeight(), fish.getRarity()),
                fish.getRarity(),
                UIStyle.rarityColor(fish.getRarity()),
                fish.isShiny()
        );

        SoundManager.play("catch");
        statusLabel.setText("Look at this " + fish.getName() + "!");
    }

    /** กด E ที่กองดิน: ได้ Basic Bait ฟรี 1-3 ชิ้น */
    private void digWorms() {
        int amount = wormDigging.dig(player);

        if (amount == 0) {
            int seconds = (int) Math.ceil(wormDigging.getCooldownLeft());
            statusLabel.setText("The soil needs to rest. Try again in " + seconds + " seconds.");
            return;
        }

        world.showMessage("+" + amount + " Basic Bait", Color.web("#E88A9A"));
        SoundManager.play("coin");
        statusLabel.setText("You dug up " + amount + " worm(s)! (Basic Bait +" + amount + ")");
        refreshHud();
    }

    /** กด E ที่กองไฟ: เลือกพักผ่อน (REST / SLEEP) หรือทำอาหาร (COOK) */
    private void openCampfireMenu() {
        if (fishing || openPanel != null) {
            return;
        }

        boolean night = player.getClock().isNight();

        MessageDialog dialog = new MessageDialog(
                "CAMPFIRE",
                night ? "Sleep until morning, or grill some fish for a buff?"
                        : "Rest until night, or grill some fish for a buff?",
                night ? "SLEEP" : "REST", () -> restAtCampfire(),
                "COOK", () -> openCooking(),
                "CANCEL"
        );

        // ระหว่างกล่องเปิด ตัวละครเดินไม่ได้ ปิดแล้วคืนการควบคุม
        world.setInputLocked(true);
        dialog.setOnClosed(() -> {
            world.setInputLocked(false);
            world.requestFocus();
        });
        dialog.show(gameArea);
    }

    // =================================
    // ทำอาหารที่กองไฟ
    // =================================

    /** หน้าสูตรอาหาร */
    private void openCooking() {
        openOverlay(new CookingPanel(player, cookingSystem, () -> closeOverlay(), recipe -> startGrilling(recipe)));
        statusLabel.setText("What shall we cook?");
    }

    /** กด COOK: เปลี่ยนจากหน้าสูตรอาหารเป็นมินิเกมย่างปลา */
    private void startGrilling(Recipe recipe) {
        GrillingMinigame minigame = new GrillingMinigame(
                recipe,
                getGrillFishName(recipe),
                !player.getInventory().isFoodFull(),
                result -> finishCooking(recipe, result, false),
                result -> finishCooking(recipe, result, true),
                () -> {
                    closeOverlay();
                    statusLabel.setText("Cooking cancelled. Nothing was used.");
                }
        );

        replaceOverlay(minigame);
        statusLabel.setText("Grilling " + recipe.getName() + "... flip it when it turns golden!");
    }

    /** ชื่อปลาที่จะวาดบนไม้ย่าง: ปลาหลักของสูตร หรือปลาตัวแรกที่จะใช้ (null = ไม่ใช้ปลา) */
    private String getGrillFishName(Recipe recipe) {
        Fish mainFish = cookingSystem.findMainFish(recipe, player.getInventory());
        if (mainFish != null) {
            return mainFish.getName();
        }

        ArrayList<Fish> extraFish = cookingSystem.findExtraFish(recipe, player.getInventory(), null);
        if (!extraFish.isEmpty()) {
            return extraFish.get(0).getName();
        }
        return null;
    }

    /**
     * ย่างเสร็จ: หักวัตถุดิบ ได้อาหาร 1 จาน (จำผลการย่าง PERFECT / GOOD / BURNT ไว้)
     *
     * @param keep true = เก็บเข้ากระเป๋าไว้กินทีหลัง, false = กินเลย
     */
    private void finishCooking(Recipe recipe, String result, boolean keep) {
        try {
            Food food = cookingSystem.cook(recipe, player, result);

            if (keep && player.getInventory().addFood(food)) {
                closeOverlay();
                SoundManager.play("coin");
                statusLabel.setText(food.getName() + " (" + result + ") is in your bag. "
                        + "Eat it any time from INVENTORY.");
            } else {
                // กินเลย (หรือถุงเต็มพอดี เก็บไม่ได้ ก็กินเลย ไม่ให้เสียของ)
                eatFood(food);
            }
        } catch (MissingIngredientException e) {
            closeOverlay();
            statusLabel.setText(e.getMessage());
        }
        refreshBuffBox();
    }

    /** กินอาหาร 1 จาน (จานที่เพิ่งย่าง หรือจานที่เก็บไว้ในกระเป๋า): ได้บัฟซ้อนกับบัฟชนิดอื่นที่มีอยู่ */
    private void eatFood(Food food) {
        Buff buff = player.eatFood(food);

        // ปิดหน้าต่าง = อัปเดตระยะเหวี่ยง (Fish Soup) และเซฟเกม
        closeOverlay();

        world.showMessage(buff.getFoodName() + "! " + buff.getDescription(), Color.web(UIStyle.GOLD));
        SoundManager.play("upgrade");
        statusLabel.setText("You ate " + buff.getFoodName() + " (" + food.getResult() + "): "
                + buff.getDescription() + " for " + buff.getTimeText() + "!");
        refreshBuffBox();
    }

    /**
     * กด E ที่กองไฟ → REST: จอค่อย ๆ มืด ข้ามเวลา แล้วค่อย ๆ สว่างกลับ
     * กลางวันพักถึง 19:30 / กลางคืนนอนถึง 06:00
     */
    private void restAtCampfire() {
        GameClock clock = player.getClock();
        boolean night = clock.isNight();
        double targetHour = night ? 6.0 : 19.5;

        statusLabel.setText(night ? "Sleeping..." : "Resting by the fire...");

        fadeThroughBlack(
                () -> {
                    // ตอนจอมืดสนิท ค่อยเปลี่ยนเวลา
                    clock.skipTo(targetHour);

                    // นอนไปหลายชั่วโมงแล้ว ฝนก็หยุด (กันการพาฝนกลางวันไปเป็นคืนฝนตกเพื่อเรียกบอส)
                    world.stopRain();
                    // เงาบอสที่โผล่ก่อนนอนต้องหายไปด้วย (บอสโผล่เฉพาะคืนที่ฝนตก)
                    world.clearBossShadow();
                    updateTimeAndWeather();
                },
                () -> statusLabel.setText(night
                        ? "Good morning! A new day of fishing begins."
                        : "Night has fallen. Night-only fish are out!")
        );
    }

    /**
     * จอค่อย ๆ มืด → ทำ whenDark ตอนมืดสนิท → จอค่อย ๆ สว่างกลับ → ทำ whenDone แล้วเซฟเกม
     * ใช้ร่วมกันระหว่างพักที่กองไฟ และล่องเรือเปลี่ยนแผนที่
     *
     * @param whenDark สิ่งที่ทำตอนจอมืดสนิท (เปลี่ยนเวลา / เปลี่ยนแผนที่)
     * @param whenDone สิ่งที่ทำเมื่อจอสว่างแล้ว (แสดงข้อความ)
     */
    private void fadeThroughBlack(Runnable whenDark, Runnable whenDone) {
        fadeThroughBlack(whenDark, whenDone, 0.8, 0.6);
    }

    /**
     * จอมืดแล้วสว่างกลับ แบบกำหนดความเร็วเอง (วาร์ปใช้แบบเร็ว)
     *
     * @param fadeSeconds  เวลาที่จอค่อย ๆ มืด (และค่อย ๆ สว่าง)
     * @param pauseSeconds เวลาที่จอมืดค้างไว้
     */
    private void fadeThroughBlack(Runnable whenDark, Runnable whenDone,
                                  double fadeSeconds, double pauseSeconds) {
        world.setInputLocked(true);

        // แผ่นสีดำทับฉากเกม
        Region blackScreen = new Region();
        blackScreen.setStyle("-fx-background-color: black;");
        blackScreen.setOpacity(0);
        blackScreen.setMouseTransparent(true);
        gameArea.getChildren().add(blackScreen);

        FadeTransition fadeOut = new FadeTransition(Duration.seconds(fadeSeconds), blackScreen);
        fadeOut.setFromValue(0);
        fadeOut.setToValue(1);

        PauseTransition pause = new PauseTransition(Duration.seconds(pauseSeconds));

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(fadeSeconds), blackScreen);
        fadeIn.setFromValue(1);
        fadeIn.setToValue(0);

        fadeOut.setOnFinished(event -> whenDark.run());

        SequentialTransition sequence = new SequentialTransition(fadeOut, pause, fadeIn);
        sequence.setOnFinished(event -> {
            gameArea.getChildren().remove(blackScreen);
            world.setInputLocked(false);
            saveGame(false);
            whenDone.run();
            world.requestFocus();
        });

        sequence.play();
    }

    // =================================
    // เรือ: ซื้อตั๋ว และล่องเรือเปลี่ยนแผนที่
    // =================================

    /** กด E ที่เรือ: อยู่ทะเล = กลับแม่น้ำ / มีตั๋วแล้ว = ไปทะเล / ยังไม่มีตั๋ว = ถามซื้อ */
    private void useBoat() {
        if (fishing || openPanel != null) {
            return;
        }

        if (currentMap instanceof SeaMap) {
            sailTo(new RiverMap());
            return;
        }

        if (player.isSeaUnlocked()) {
            sailTo(new SeaMap());
            return;
        }

        MessageDialog dialog = new MessageDialog(
                "BOAT TO THE SEA",
                "A one-time ticket costs " + SeaMap.TICKET_PRICE + " coins.\n"
                        + "You must discover " + SeaMap.REQUIRED_SPECIES + " fish species first"
                        + " (you have " + player.getDiscoveredCount() + ").\n"
                        + "After that, the boat is free forever.",
                "BUY TICKET", "CANCEL",
                () -> buySeaTicket()
        );

        // ระหว่างกล่องเปิด ตัวละครเดินไม่ได้ ปิดแล้วคืนการควบคุม
        world.setInputLocked(true);
        dialog.setOnClosed(() -> {
            world.setInputLocked(false);
            world.requestFocus();
        });
        dialog.show(gameArea);
    }

    /** กด BUY TICKET: จ่ายเงินแล้วล่องเรือไปทะเลทันที (ปลายังไม่ครบ / เงินไม่พอ = แจ้งเตือน ไม่หักเงิน) */
    private void buySeaTicket() {
        try {
            shopSystem.buySeaTicket(player);
            refreshHud();
            SoundManager.play("coin");
            sailTo(new SeaMap());
        } catch (SeaLockedException e) {
            // ค้นพบปลายังไม่ครบ (ตรวจก่อนเรื่องเงิน)
            statusLabel.setText(e.getMessage());
            world.showMessage("Discover " + e.getRequired() + " species first! ("
                    + e.getHave() + "/" + e.getRequired() + ")", Color.web("#FF6B6B"));
            SoundManager.play("fail");
        } catch (NotEnoughCoinsException e) {
            statusLabel.setText(e.getMessage());
            world.showMessage("Not enough coins for the ticket!", Color.web("#FF6B6B"));
            SoundManager.play("fail");
        }
    }

    /** ล่องเรือไปแผนที่ใหม่: จอมืด → เปลี่ยนแผนที่และสิ่งก่อสร้าง → จอสว่าง */
    private void sailTo(GameMap target) {
        statusLabel.setText("Sailing to the " + target.getDisplayName() + "...");
        SoundManager.play("splash");
        hideResultPanel();

        fadeThroughBlack(
                () -> {
                    currentMap = target;
                    player.setMapId(target.getId());

                    world.changeMap(target);
                    addMapObjects();
                    fishingSystem.setMap(target);
                    refreshTravelBar();
                },
                () -> {
                    if (target instanceof SeaMap) {
                        world.showMessage("Welcome to the Sea!", Color.web("#7FE3F0"));
                        statusLabel.setText("Welcome to the Sea! New fish live here. Take the boat to go back.");
                    } else {
                        world.showMessage("Back to the River", Color.web("#9FE07B"));
                        statusLabel.setText("Back at the river village.");
                    }
                }
        );
    }

    // =================================
    // แถบปุ่มวาร์ปด้านซ้าย
    // =================================

    /** สร้างแถบปุ่มวาร์ปใหม่ตามแผนที่ (ทะเลมีปุ่มน้อยกว่า) */
    private void refreshTravelBar() {
        if (travelBar != null) {
            gameArea.getChildren().remove(travelBar);
        }

        travelBar = new QuickTravelBar(currentMap instanceof SeaMap, place -> travelTo(place));

        // ใส่ไว้ถัดจากฉากเกม (ใต้หน้าต่างที่เปิดทับ)
        gameArea.getChildren().add(1, travelBar);
        StackPane.setAlignment(travelBar, Pos.CENTER_LEFT);
        StackPane.setMargin(travelBar, new Insets(12));
    }

    /** กดปุ่มวาร์ป: จอมืดแวบหนึ่ง แล้วตัวละครไปยืนหน้าที่หมาย (กด E เปิดเอง) */
    private void travelTo(String place) {
        if (traveling) {
            return;
        }
        if (fishing) {
            statusLabel.setText("Finish fishing first!");
            return;
        }

        // เปิดหน้าต่างเมนูอยู่ = ปิดก่อน (มินิเกม / หน้าต่างอื่น = ไม่วาร์ป)
        if (openPanel != null) {
            if (!isMenuPanel(openPanel)) {
                return;
            }
            closeOverlay();
        }

        double[] spot = getTravelSpot(place);
        if (spot == null) {
            return;
        }

        traveling = true;
        hideResultPanel();
        statusLabel.setText("Going to the " + place.toLowerCase() + "...");

        fadeThroughBlack(
                () -> world.warpPlayer(spot[0], spot[1]),
                () -> {
                    traveling = false;
                    statusLabel.setText("Press E to use the " + place.toLowerCase() + ".");
                },
                0.25, 0.1
        );
    }

    /**
     * จุดยืนของแต่ละที่หมาย (ตำแหน่งตัวละคร)
     * - สิ่งก่อสร้าง: ใต้ฐาน 18 px (เท้าห่างฐาน 30 px) อยู่ในระยะกด E ของทุกชิ้น และไม่ชนฐาน
     * - เรือ: ปลายท่าเรือ (จุดเดียวกับตอนล่องเรือมาถึง)
     *
     * @return {x, y} หรือ null ถ้าแผนที่นี้ไม่มีที่หมายนั้น
     */
    private double[] getTravelSpot(String place) {
        if (place.equals(QuickTravelBar.BOAT)) {
            return new double[]{currentMap.getArrivalX(), currentMap.getArrivalY()};
        }

        WorldObject target = null;
        if (place.equals(QuickTravelBar.SHOP)) {
            target = shopObject;
        } else if (place.equals(QuickTravelBar.CAMPFIRE)) {
            target = campfireObject;
        } else if (place.equals(QuickTravelBar.AQUARIUM)) {
            target = aquariumObject;
        } else if (place.equals(QuickTravelBar.QUESTS)) {
            target = questBoardObject;
        }

        if (target == null) {
            return null;
        }
        return new double[]{target.getX(), target.getY() + 18};
    }

    // =================================
    // บันทึกเกม / กลับเมนู
    // =================================

    /** บันทึกเกม (โหมดทดลองไม่บันทึก) */
    private void saveGame(boolean showMessage) {
        if (saveManager == null) {
            return;
        }

        try {
            saveManager.save(player);
            if (showMessage) {
                statusLabel.setText("Game saved!");
            }
        } catch (IOException e) {
            statusLabel.setText("Could not save the game: " + e.getMessage());
        }
    }

    private void exitToMenu() {
        if (fishing) {
            return;
        }

        saveGame(true);
        stage.setOnCloseRequest(null);

        // หยุดฉากเกม นาฬิกา และเสียงฝนก่อนกลับเมนู
        world.stopAnimation();
        hudTimeline.stop();
        SoundManager.setRain(false);
        onExitToMenu.run();
    }

    // =================================
    // แอนิเมชันกรอบผลปลา
    // =================================

    /** เลื่อนกรอบลงมาพร้อมค่อย ๆ ปรากฏ ค้างไว้ 3 วินาที แล้วจางหาย */
    private void showResultPanel() {
        if (resultAnimation != null) {
            resultAnimation.stop();
        }

        resultPanel.setManaged(true);
        resultPanel.setVisible(true);
        resultPanel.setOpacity(0);
        resultPanel.setTranslateY(-30);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(250), resultPanel);
        fadeIn.setToValue(1);

        TranslateTransition slideIn = new TranslateTransition(Duration.millis(250), resultPanel);
        slideIn.setToY(0);

        PauseTransition stay = new PauseTransition(Duration.seconds(3));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(400), resultPanel);
        fadeOut.setToValue(0);

        resultAnimation = new SequentialTransition(
                new ParallelTransition(fadeIn, slideIn),
                stay,
                fadeOut
        );

        resultAnimation.setOnFinished(event -> {
            resultPanel.setVisible(false);
            resultPanel.setManaged(false);
        });

        resultAnimation.play();
    }

    private void hideResultPanel() {
        if (resultAnimation != null) {
            resultAnimation.stop();
        }

        resultPanel.setVisible(false);
        resultPanel.setManaged(false);
    }
}
