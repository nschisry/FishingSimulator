import javafx.animation.Animation;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import data.FishData;
import model.Bait;
import model.catchitem.Fish;
import model.FishCollection;
import model.Player;
import screen.GameScreen;
import screen.MenuBackground;
import screen.panel.MessageDialog;
import screen.SoundManager;
import screen.UIStyle;
import screen.VolumeControls;
import system.SaveManager;

import java.io.IOException;

/**
 * จุดเริ่มต้นของเกม (JavaFX Application)
 * สร้างหน้าต่างหลัก แสดงเมนู NEW GAME / CONTINUE GAME / DEMO MODE
 * แล้วสลับไปหน้าจอเกม (GameScreen) ตามปุ่มที่ผู้เล่นเลือก
 */
public class Main extends Application {

    private final SaveManager saveManager = new SaveManager();
    private MenuBackground menuBackground;

    // พื้นที่หน้าเมนู (ใช้วางกล่องข้อความทับ)
    private StackPane menuRoot;

    @Override
    public void start(Stage stage) {
        showMenu(stage);
    }

    /** หน้าเมนูหลัก (เรียกซ้ำได้เมื่อกลับจากเกม) */
    private void showMenu(Stage stage) {

        // ฉากหลังเคลื่อนไหว
        menuBackground = new MenuBackground();

        // Game Title
        Label title = new Label("FISHING SIMULATOR");
        title.setFont(UIStyle.font(52));
        title.setTextFill(Color.web("#FFF4D6"));
        title.setEffect(new DropShadow(0, 5, 5, Color.web("#3B2414")));

        Label subtitle = new Label("~ Cast . Reel . Collect ~");
        subtitle.setFont(UIStyle.font(18));
        subtitle.setTextFill(Color.web("#3B2414"));

        // ชื่อเกมลอยขึ้นลงเบา ๆ
        TranslateTransition floatTitle = new TranslateTransition(Duration.seconds(1.6), title);
        floatTitle.setFromY(-4);
        floatTitle.setToY(6);
        floatTitle.setAutoReverse(true);
        floatTitle.setCycleCount(Animation.INDEFINITE);
        floatTitle.play();

        // Menu Buttons
        Button continueButton = UIStyle.createButton("CONTINUE GAME");
        Button newGameButton = UIStyle.createButton("NEW GAME");
        Button demoButton = UIStyle.createButton("DEMO MODE");

        continueButton.setPrefWidth(240);
        newGameButton.setPrefWidth(240);
        demoButton.setPrefWidth(240);

        // ยังไม่มีเซฟ = กด Continue ไม่ได้
        continueButton.setDisable(!saveManager.hasSave());

        continueButton.setOnAction(event -> continueGame(stage));
        newGameButton.setOnAction(event -> confirmNewGame(stage));
        demoButton.setOnAction(event -> startDemo(stage));

        // กรอบไม้ใส่ปุ่ม
        VBox buttonPanel = new VBox(14, newGameButton, continueButton, demoButton);
        buttonPanel.setAlignment(Pos.CENTER);
        buttonPanel.setPadding(new Insets(22, 30, 22, 30));
        buttonPanel.setMaxWidth(320);
        UIStyle.stylePanel(buttonPanel);

        Label hint = new Label("WASD : Move    SPACE / Click : Cast & Reel    E : Interact");
        hint.setFont(UIStyle.font(13));
        hint.setTextFill(Color.web("#FFF4D6"));
        hint.setEffect(new DropShadow(0, 2, 2, Color.web("#3B2414")));

        // Layout
        // ปรับเสียงได้ตั้งแต่หน้าเมนู
        VolumeControls volumeControls = new VolumeControls(null);

        VBox menu = new VBox(18, title, subtitle, buttonPanel, hint, volumeControls);
        menu.setAlignment(Pos.CENTER);

        StackPane root = new StackPane(menuBackground, menu);
        root.setStyle("-fx-background-color: #355C4A;");
        menuRoot = root;

        // ให้ฉากหลังขยายตามขนาดหน้าต่าง
        menuBackground.widthProperty().bind(root.widthProperty());
        menuBackground.heightProperty().bind(root.heightProperty());
        menuBackground.start();

        // ใช้ Scene เดิมแล้วเปลี่ยนแค่เนื้อหาข้างใน (setRoot)
        // หน้าต่างจะคงขนาดเดิม ไม่ถูกย่อเมื่อสลับหน้า
        if (stage.getScene() == null) {
            Scene scene = new Scene(root, 1280, 720);
            UIStyle.applyTheme(scene);
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }

        stage.setTitle("Fishing Simulator");
        stage.show();

        SoundManager.startMusic();
    }

    // =================================
    // ปุ่มเมนู
    // =================================

    private void confirmNewGame(Stage stage) {
        String message = saveManager.hasSave()
                ? "Your saved game will be replaced!"
                : "Your new adventure is about to begin!";

        MessageDialog dialog = new MessageDialog(
                "Start a New Game?",
                message,
                "START",
                "CANCEL",
                () -> startNewGame(stage)
        );
        dialog.show(menuRoot);
    }

    private void startNewGame(Stage stage) {
        Player player = new Player();

        // บันทึกทันที เพื่อเขียนทับเซฟเก่า
        try {
            saveManager.save(player);
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }

        startGame(stage, player, false);
    }

    private void continueGame(Stage stage) {
        try {
            Player player = saveManager.load();
            startGame(stage, player, false);

        } catch (IOException e) {
            showLoadError(e.getMessage());
        } catch (RuntimeException e) {
            // ไฟล์เซฟเสียหาย เช่น ตัวเลขผิดรูปแบบ
            showLoadError(e.getMessage());
        }
    }

    private void showLoadError(String detail) {
        MessageDialog dialog = new MessageDialog(
                "Load Failed",
                "Could not load your saved game.\n" + detail,
                "OK",
                null,
                null
        );
        dialog.show(menuRoot);
    }

    /** โหมดทดลอง: เงินและเหยื่อเยอะ ไว้ลองทุกระบบ (ไม่บันทึกเกม) */
    private void startDemo(Stage stage) {
        Player player = new Player();
        player.addCoins(9500);

        for (Bait bait : player.getBaits()) {
            if (!bait.isUnlimited()) {
                bait.addQuantity(20);
            }
        }

        // เริ่มตอนเย็น จะได้เห็นฉากค่อย ๆ มืดลงเร็ว ๆ
        player.getClock().setTime(1, 17.5);

        // เปิดสมุดสะสมไว้ 14 ชนิด (ปลาแม่น้ำที่ตกยาก) ยังไม่ครบ 15 จึงไปทะเลไม่ได้
        // ตกปลาง่ายอีกตัวเดียวก็ครบ 15 → ซื้อตั๋วเรือไปเจอ Kraken ได้เลย (ไว้อัดวิดีโอ)
        String[] demoSpecies = {
                "Salmon", "Pike",
                "Peacock Bass", "Giant Snakehead", "Muskellunge", "Arapaima",
                "Sturgeon", "Alligator Gar", "Giant Freshwater Stingray", "Mekong Giant Catfish",
                "Golden Mahseer", "Golden Koi", "Golden Arowana", "Electric Eel"
        };
        FishCollection collection = player.getCollection();
        for (String name : demoSpecies) {
            Fish fish = FishData.createFish(name);
            collection.setRecord(name, 1, fish.getMinWeight());
        }
        // นับว่ารับรางวัลขั้น 5 และ 10 ชนิดไปแล้ว (ตกตัวที่ 15 จะได้รางวัลขั้นถัดไป)
        collection.setMilestonesClaimed(2);

        startGame(stage, player, true);
    }

    private void startGame(Stage stage, Player player, boolean demoMode) {

        // หยุดแอนิเมชันหน้าเมนูก่อนเข้าเกม
        menuBackground.stop();

        GameScreen gameScreen = new GameScreen(demoMode, () -> showMenu(stage));
        gameScreen.show(stage, player);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
