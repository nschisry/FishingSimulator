package screen;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.ArrayList;

/**
 * ชั้นเอฟเฟกต์ตอนได้ของ วางทับทั้งหน้าจอ (ไม่รับคลิก ของข้างใต้กดได้ตามปกติ)
 *
 * - ปลา / เหยื่อ / ของ ลอยจากตัวละครเข้าปุ่ม INVENTORY แล้วปุ่มเด้ง
 * - เหรียญลอยเข้าตัวเลข Coins พร้อมข้อความ +จำนวน
 * - ป้ายแจ้งเตือน "QUEST COMPLETE!" เลื่อนเข้ามุมขวาบน (หลายข้อขึ้นต่อกันทีละอัน)
 *
 * ใช้ Transition ของ JavaFX ทั้งหมด (แบบเดียวกับจอมืดตอนนอนที่กองไฟ)
 */
public class RewardEffects extends Pane {

    // ป้ายแจ้งเตือนที่รอขึ้น (ขึ้นทีละอัน)
    private final ArrayList<String> waitingToasts = new ArrayList<>();
    private boolean toastShowing = false;

    // ระยะจากขอบบนของป้ายแจ้งเตือน (ให้อยู่ใต้แถบด้านบน)
    private double toastTop = 80;

    public RewardEffects() {
        setMouseTransparent(true);
        setPickOnBounds(false);
    }

    /** ตั้งระยะจากขอบบนของป้ายแจ้งเตือน (GameScreen ส่งความสูงแถบด้านบนมา) */
    public void setToastTop(double toastTop) {
        this.toastTop = toastTop;
    }

    // =================================
    // ของลอยเข้าเป้าหมาย
    // =================================

    /**
     * รูปของโผล่ขึ้นที่จุดเริ่ม แล้วพุ่งเข้าเป้าหมาย (ปุ่ม INVENTORY / ตัวเลข Coins) จากนั้นเป้าหมายเด้ง
     *
     * @param icon   รูปที่ลอย (Canvas จาก FishArt / ItemArt หรือวงกลมเหรียญ)
     * @param sceneX จุดเริ่ม แกน x (พิกัดของ Scene)
     * @param sceneY จุดเริ่ม แกน y (พิกัดของ Scene)
     * @param target ปลายทาง
     * @param delay  รอกี่วินาทีก่อนเริ่ม (ให้ของหลายชิ้นลอยไม่พร้อมกัน)
     */
    public void flyIcon(Node icon, double sceneX, double sceneY, Node target, double delay) {
        Point2D start = sceneToLocal(sceneX, sceneY);
        Point2D end = getCenter(target);

        if (start == null || end == null) {
            return;
        }

        // วางรูปให้จุดกึ่งกลางอยู่ที่จุดเริ่ม
        Bounds size = icon.getBoundsInLocal();
        icon.setLayoutX(start.getX() - size.getWidth() / 2);
        icon.setLayoutY(start.getY() - size.getHeight() / 2);
        icon.setOpacity(0);
        getChildren().add(icon);

        // 1. โผล่ขึ้นมาและลอยขึ้นนิดหน่อย
        FadeTransition appear = new FadeTransition(Duration.seconds(0.15), icon);
        appear.setFromValue(0);
        appear.setToValue(1);

        TranslateTransition rise = new TranslateTransition(Duration.seconds(0.25), icon);
        rise.setByY(-30);

        ParallelTransition popUp = new ParallelTransition(appear, rise);

        // 2. พุ่งเข้าเป้าหมาย พร้อมย่อลง (ช้าตอนแรก เร็วตอนท้าย)
        TranslateTransition fly = new TranslateTransition(Duration.seconds(0.6), icon);
        fly.setToX(end.getX() - start.getX());
        fly.setToY(end.getY() - start.getY());
        fly.setInterpolator(Interpolator.EASE_IN);

        ScaleTransition shrink = new ScaleTransition(Duration.seconds(0.6), icon);
        shrink.setToX(0.4);
        shrink.setToY(0.4);

        ParallelTransition flyAway = new ParallelTransition(fly, shrink);

        SequentialTransition all = new SequentialTransition(
                new PauseTransition(Duration.seconds(delay)), popUp, flyAway);
        all.setOnFinished(event -> {
            getChildren().remove(icon);
            bump(target);
        });
        all.play();
    }

    /**
     * เหรียญทองหลายเหรียญลอยเข้าตัวเลข Coins + ข้อความ "+จำนวน" สีทองใต้ตัวเลข
     *
     * @param amount เงินที่ได้
     */
    public void flyCoins(int amount, double sceneX, double sceneY, Node coinTarget) {
        // ได้มากก็มีเหรียญมาก (2 ถึง 8 เหรียญ)
        int count = Math.min(8, 2 + amount / 150);

        for (int i = 0; i < count; i++) {
            Circle coin = new Circle(7, Color.web("#FFD34D"));
            coin.setStroke(Color.web("#B8860B"));
            coin.setStrokeWidth(2);

            // กระจายจุดเริ่มเล็กน้อย ไม่ให้ซ้อนกันเป็นเหรียญเดียว
            double offsetX = (i % 4) * 12 - 18;
            double offsetY = (i / 4) * 10;
            flyIcon(coin, sceneX + offsetX, sceneY + offsetY, coinTarget, i * 0.07);
        }

        showFloatingText("+" + amount, coinTarget);
        SoundManager.play("coin");
    }

    /** ข้อความสีทองลอยขึ้นแล้วจางหาย ใต้เป้าหมาย */
    private void showFloatingText(String text, Node target) {
        Point2D center = getCenter(target);
        if (center == null) {
            return;
        }

        Label label = UIStyle.createLabel(text, 18);
        label.setTextFill(Color.web(UIStyle.GOLD));
        label.setLayoutX(center.getX() - 20);
        label.setLayoutY(center.getY() + 14);
        getChildren().add(label);

        TranslateTransition up = new TranslateTransition(Duration.seconds(1.2), label);
        up.setByY(-26);

        FadeTransition fade = new FadeTransition(Duration.seconds(1.2), label);
        fade.setFromValue(1);
        fade.setToValue(0);

        ParallelTransition floating = new ParallelTransition(up, fade);
        floating.setDelay(Duration.seconds(0.6));
        floating.setOnFinished(event -> getChildren().remove(label));
        floating.play();
    }

    /** เป้าหมายขยายแล้วหดกลับ (บอกว่าของเข้าแล้ว) */
    private void bump(Node target) {
        ScaleTransition bump = new ScaleTransition(Duration.seconds(0.1), target);
        bump.setFromX(1);
        bump.setFromY(1);
        bump.setToX(1.15);
        bump.setToY(1.15);
        bump.setAutoReverse(true);
        bump.setCycleCount(2);
        bump.play();
    }

    /** จุดกึ่งกลางของ node ในพิกัดของชั้นนี้ (ยังไม่อยู่บนจอ = null) */
    private Point2D getCenter(Node node) {
        if (node.getScene() == null) {
            return null;
        }
        Bounds bounds = node.localToScene(node.getBoundsInLocal());
        return sceneToLocal(
                bounds.getMinX() + bounds.getWidth() / 2,
                bounds.getMinY() + bounds.getHeight() / 2);
    }

    // =================================
    // ป้ายแจ้งเตือนเควสเสร็จ
    // =================================

    /** แจ้งว่าเควสเสร็จ (ถ้ามีป้ายขึ้นอยู่ ให้ต่อคิว) */
    public void showQuestToast(String questDescription) {
        waitingToasts.add(questDescription);

        if (!toastShowing) {
            showNextToast();
        }
    }

    /** ป้ายเลื่อนเข้าจากขวา → ค้าง 2.5 วิ → จางหาย → ขึ้นป้ายถัดไป */
    private void showNextToast() {
        if (waitingToasts.isEmpty()) {
            toastShowing = false;
            return;
        }
        toastShowing = true;

        String description = waitingToasts.remove(0);

        Label title = UIStyle.createLabel("QUEST COMPLETE!", 16);
        title.setTextFill(Color.web(UIStyle.GOLD));

        Label descriptionLabel = UIStyle.createLabel(description, 13);

        Label hint = UIStyle.createLabel("Claim your reward at the Quest Board", 11);
        hint.setTextFill(Color.web("#D8C9A3"));

        double width = 300;
        VBox toast = new VBox(3, title, descriptionLabel, hint);
        toast.setPadding(new Insets(10, 16, 10, 16));
        toast.setPrefWidth(width);
        toast.setStyle(
                "-fx-background-color: rgba(58, 38, 20, 0.95);"
                        + "-fx-background-radius: 8;"
                        + "-fx-border-color: " + UIStyle.GOLD + ";"
                        + "-fx-border-width: 2;"
                        + "-fx-border-radius: 8;"
        );
        toast.setLayoutX(getWidth() - width - 16);
        toast.setLayoutY(toastTop);
        toast.setTranslateX(width + 40);   // เริ่มนอกจอทางขวา
        getChildren().add(toast);

        TranslateTransition slideIn = new TranslateTransition(Duration.seconds(0.35), toast);
        slideIn.setToX(0);

        PauseTransition stay = new PauseTransition(Duration.seconds(2.5));

        FadeTransition fadeOut = new FadeTransition(Duration.seconds(0.4), toast);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        SequentialTransition sequence = new SequentialTransition(slideIn, stay, fadeOut);
        sequence.setOnFinished(event -> {
            getChildren().remove(toast);
            showNextToast();
        });

        SoundManager.play("upgrade");
        sequence.play();
    }
}
