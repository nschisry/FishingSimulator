package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import system.WormDigging;

/**
 * กองดินริมแม่น้ำ กด E เพื่อขุดหาไส้เดือน (ได้ Basic Bait ฟรี)
 * ขุดแล้วต้องรอสักพักดินถึงจะกลับมาขุดได้อีก
 */
public class DigSpot extends WorldObject implements Interactable {

    private final WormDigging digging;
    private final Runnable onDig;

    public DigSpot(WormDigging digging, Runnable onDig) {
        super(1080, 770, 50, 10);    // ตำแหน่งในโลก (x, y) ใกล้หาด
        this.digging = digging;
        this.onDig = onDig;
    }

    /** นับเวลาคูลดาวน์ของการขุด */
    @Override
    public void update(double deltaTime) {
        digging.update(deltaTime);
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    @Override
    public boolean isNear(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return Math.sqrt(dx * dx + dy * dy) < 50;
    }

    @Override
    public String getPromptText() {
        if (digging.canDig()) {
            return "[E] Dig for worms";
        }
        return "Soil is resting... " + (int) Math.ceil(digging.getCooldownLeft()) + "s";
    }

    @Override
    public void interact() {
        onDig.run();
    }

    // ---------------------------------
    // วาดกองดิน
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.18));
        gc.fillOval(x - 30, y - 6, 60, 12);

        // พลั่วปักอยู่ข้าง ๆ
        gc.setFill(Color.web("#6B4423"));
        gc.fillRect(x + 22, y - 34, 3, 28);
        gc.setFill(Color.web("#9AA4AD"));
        gc.fillRect(x + 19, y - 10, 9, 8);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x + 19, y - 37, 9, 3);

        if (digging.canDig()) {
            // กองดินนูน พร้อมขุด
            gc.setFill(Color.web("#5C3D1E"));
            gc.fillRect(x - 22, y - 8, 40, 8);
            gc.fillRect(x - 16, y - 13, 28, 5);
            gc.fillRect(x - 8, y - 16, 14, 3);

            gc.setFill(Color.web("#7A5230"));
            gc.fillRect(x - 14, y - 11, 6, 2);
            gc.fillRect(x + 2, y - 7, 8, 2);

            // ไส้เดือนโผล่ขึ้นมาส่ายไปมา
            double wiggle = Math.sin(time * 6) * 2;
            gc.setFill(Color.web("#E88A9A"));
            gc.fillRect(x - 3 + wiggle, y - 22, 3, 7);
            gc.fillRect(x - 3, y - 17, 3, 3);
            gc.setFill(Color.web("#C46A7B"));
            gc.fillRect(x - 3 + wiggle, y - 23, 3, 2);
        } else {
            // หลุมที่เพิ่งขุด (แบนลง)
            gc.setFill(Color.web("#5C3D1E"));
            gc.fillRect(x - 22, y - 6, 40, 6);
            gc.setFill(Color.web("#3B2414"));
            gc.fillRect(x - 12, y - 4, 20, 3);
        }
    }
}
