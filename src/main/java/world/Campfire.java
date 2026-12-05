package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import system.GameClock;

/**
 * กองไฟกับเต็นท์ กด E แล้วเลือก
 * - REST: พักผ่อนข้ามเวลา (กลางวันพักจนถึงกลางคืน / กลางคืนนอนจนถึงเช้า)
 * - COOK: ย่างปลาทำอาหารบัฟ
 * หน้าต่างเลือกอยู่ใน GameScreen คลาสนี้แค่บอกว่ากด E แล้ว
 */
public class Campfire extends WorldObject implements Interactable {

    private final GameClock clock;
    private final Runnable onUse;

    /**
     * @param clock เวลาในเกม (ใช้เปลี่ยนข้อความ Rest / Sleep)
     * @param onUse เมื่อกด E (GameScreen เปิดหน้าต่างเลือก REST / COOK)
     */
    public Campfire(GameClock clock, Runnable onUse) {
        this(1260, 530, clock, onUse);    // ตำแหน่งในโลก (x, y) กลางหมู่บ้าน
    }

    /**
     * กองไฟที่ตำแหน่งอื่น (ใช้กับกองไฟบนหาดในแผนที่ทะเล)
     *
     * @param x     ตำแหน่งในโลก แกน x
     * @param y     ตำแหน่งในโลก แกน y
     * @param clock เวลาในเกม
     * @param onUse เมื่อกด E
     */
    public Campfire(double x, double y, GameClock clock, Runnable onUse) {
        super(x, y, 70, 14);
        this.clock = clock;
        this.onUse = onUse;
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    @Override
    public boolean isNear(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return Math.sqrt(dx * dx + dy * dy) < 60;
    }

    @Override
    public String getPromptText() {
        if (clock.isNight()) {
            return "[E] Campfire: Sleep / Cook";
        }
        return "[E] Campfire: Rest / Cook";
    }

    @Override
    public void interact() {
        onUse.run();
    }

    // ---------------------------------
    // วาดเต็นท์และกองไฟ
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        drawTent(gc);

        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(x - 22, y - 6, 44, 12);

        // หินล้อมกองไฟ
        gc.setFill(Color.web("#8A8F96"));
        gc.fillRect(x - 18, y - 6, 8, 6);
        gc.fillRect(x - 6, y - 4, 8, 5);
        gc.fillRect(x + 8, y - 6, 8, 6);

        // ฟืน
        gc.setFill(Color.web("#6B4423"));
        gc.fillRect(x - 14, y - 10, 28, 4);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 10, y - 13, 20, 3);

        // เปลวไฟกะพริบ (ใช้ sin ให้สูงต่ำสลับกัน)
        double flicker1 = Math.sin(time * 9) * 3;
        double flicker2 = Math.sin(time * 7 + 1) * 3;

        gc.setFill(Color.web("#E8562A"));
        gc.fillRect(x - 9, y - 24 + flicker1, 8, 12 - flicker1);
        gc.fillRect(x + 1, y - 26 + flicker2, 8, 14 - flicker2);

        gc.setFill(Color.web("#FFB238"));
        gc.fillRect(x - 6, y - 20 + flicker2, 5, 8 - flicker2);
        gc.fillRect(x + 2, y - 21 + flicker1, 5, 9 - flicker1);

        gc.setFill(Color.web("#FFF1A8"));
        gc.fillRect(x - 2, y - 16, 4, 4);

        // ประกายไฟลอยขึ้น
        for (int i = 0; i < 3; i++) {
            double phase = (time * 0.8 + i * 0.33) % 1.0;
            double sx = x - 4 + i * 4 + Math.sin(time * 3 + i) * 3;
            double sy = y - 26 - phase * 30;
            gc.setFill(Color.rgb(255, 200, 90, 1 - phase));
            gc.fillRect(sx, sy, 2, 2);
        }
    }

    /** เต็นท์ด้านหลังกองไฟ */
    private void drawTent(GraphicsContext gc) {
        double tx = x - 52;
        double ty = y - 14;

        // ตัวเต็นท์เป็นขั้นบันได (สามเหลี่ยมแบบ Pixel Art)
        gc.setFill(Color.web("#D9822B"));
        for (int i = 0; i < 6; i++) {
            gc.fillRect(tx - 24 + i * 4, ty - 6 - i * 6, 48 - i * 8, 6);
        }

        // ประตูเต็นท์
        gc.setFill(Color.web("#7A3E12"));
        for (int i = 0; i < 3; i++) {
            gc.fillRect(tx - 7 + i * 2, ty - 6 - i * 6, 14 - i * 4, 6);
        }

        // ขอบล่าง
        gc.setFill(Color.web("#A85F1C"));
        gc.fillRect(tx - 24, ty, 48, 2);
    }

    /** กองไฟสว่างตอนกลางคืน */
    @Override
    public void drawNightLight(GraphicsContext gc, double darkness) {
        if (darkness <= 0.05) {
            return;
        }

        double strength = darkness / 0.55;

        gc.setFill(Color.rgb(255, 170, 80, 0.10 * strength));
        gc.fillOval(x - 90, y - 80, 180, 120);
        gc.setFill(Color.rgb(255, 190, 100, 0.18 * strength));
        gc.fillOval(x - 40, y - 45, 80, 55);
        gc.setFill(Color.web("#FFD27A"));
        gc.fillRect(x - 6, y - 20, 12, 8);
    }
}
