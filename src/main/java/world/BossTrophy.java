package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.FishCollection;
import screen.FishArt;
import screen.SparkleArt;

/**
 * แท่นถ้วยรางวัลปลาบอส (ข้างตู้ปลา)
 *
 * - ยังจับบอสไม่ได้: แท่นหินว่าง ป้าย "?" → กด E เปิดสมุดสะสมดูคำใบ้ในช่อง Boss
 * - จับได้แล้ว: รูปปั้นบอสสีทองบนแท่น มีประกายวิ้ง ๆ และเรืองแสงตอนกลางคืน
 *
 * เป็นรางวัลแบบ "โชว์ความสำเร็จ" แทนเงิน (เงินในเกมหาง่ายอยู่แล้ว)
 */
public class BossTrophy extends WorldObject implements Interactable {

    private static final Color GOLD = Color.web("#F2C14E");
    private static final Color GOLD_DARK = Color.web("#A8741A");

    private final String bossName;
    private final FishCollection collection;
    private final Runnable onOpen;

    /**
     * @param bossName   ชื่อบอสของถ้วยนี้
     * @param collection สมุดสะสมปลา (ใช้ดูว่าจับบอสได้แล้วหรือยัง)
     * @param onOpen     เมื่อกด E (GameScreen เปิดสมุดสะสม)
     */
    public BossTrophy(String bossName, FishCollection collection, Runnable onOpen) {
        this(bossName, 1170, 400, collection, onOpen);    // แม่น้ำ: ข้างตู้ปลา
    }

    /**
     * ถ้วยที่วางตำแหน่งเองได้ (ใช้กับแผนที่ทะเล)
     *
     * @param bossName   ชื่อบอสของถ้วยนี้
     * @param x          ตำแหน่งในโลก แกน x
     * @param y          ตำแหน่งในโลก แกน y
     * @param collection สมุดสะสมปลา
     * @param onOpen     เมื่อกด E
     */
    public BossTrophy(String bossName, double x, double y, FishCollection collection, Runnable onOpen) {
        super(x, y, 48, 14);
        this.bossName = bossName;
        this.collection = collection;
        this.onOpen = onOpen;
    }

    /** จับบอสตัวนี้ได้แล้วหรือยัง */
    public boolean isUnlocked() {
        return collection.hasDiscovered(bossName);
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    @Override
    public boolean isNear(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return Math.sqrt(dx * dx + dy * dy) < 55;
    }

    @Override
    public String getPromptText() {
        if (isUnlocked()) {
            return "[E] " + bossName + " trophy";
        }
        return "[E] Empty trophy stand (hint)";
    }

    @Override
    public void interact() {
        onOpen.run();
    }

    // ---------------------------------
    // วาด
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(x - 30, y - 6, 60, 12);

        // แท่นหิน 2 ชั้น
        gc.setFill(Color.web("#6E6A62"));
        gc.fillRect(x - 24, y - 16, 48, 16);
        gc.setFill(Color.web("#8C877D"));
        gc.fillRect(x - 20, y - 26, 40, 10);
        gc.setFill(Color.web("#A8A296"));
        gc.fillRect(x - 20, y - 26, 40, 2);

        // ป้ายชื่อบนแท่น
        gc.setFill(isUnlocked() ? GOLD_DARK : Color.web("#4E4A44"));
        gc.fillRect(x - 10, y - 12, 20, 7);

        if (isUnlocked()) {
            drawStatue(gc, time);
        } else {
            drawQuestionMark(gc);
        }
    }

    /** รูปปั้นบอสสีทอง (ใช้รูปจาก FishArt เป็นเงาสีเดียว 2 ชั้น ให้ดูนูน) */
    private void drawStatue(GraphicsContext gc, double time) {
        double pixel = 1.2;
        double statueX = x - FishArt.GRID_W * pixel / 2;
        double statueY = y - 26 - FishArt.GRID_H * pixel - 2;

        // ฐานเสาเล็ก ๆ ใต้ปลา
        gc.setFill(GOLD_DARK);
        gc.fillRect(x - 3, y - 30, 6, 6);

        FishArt.draw(gc, bossName, statueX + 1, statueY + 1, pixel, GOLD_DARK);
        FishArt.draw(gc, bossName, statueX, statueY, pixel, GOLD);

        // ประกายกะพริบรอบรูปปั้น
        SparkleArt.drawSparkles(gc,
                statueX, statueY - 4,
                FishArt.GRID_W * pixel, FishArt.GRID_H * pixel + 8,
                3, time, SparkleArt.SHINY_COLOR);
    }

    /** แท่นว่าง: เครื่องหมาย ? สีเทาลอยเหนือแท่น */
    private void drawQuestionMark(GraphicsContext gc) {
        gc.setFill(Color.web("#B8B2A6"));
        double qx = x - 5;
        double qy = y - 52;

        gc.fillRect(qx, qy, 10, 3);
        gc.fillRect(qx + 8, qy + 2, 3, 6);
        gc.fillRect(qx + 4, qy + 7, 5, 3);
        gc.fillRect(qx + 4, qy + 9, 3, 5);
        gc.fillRect(qx + 4, qy + 17, 3, 3);
    }

    /** กลางคืน: รูปปั้นทองเรืองแสงอ่อน ๆ */
    @Override
    public void drawNightLight(GraphicsContext gc, double darkness) {
        if (!isUnlocked() || darkness <= 0.05) {
            return;
        }

        double strength = darkness / 0.55;
        gc.setFill(Color.rgb(255, 210, 110, 0.12 * strength));
        gc.fillOval(x - 50, y - 70, 100, 70);
    }
}
