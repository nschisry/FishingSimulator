package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * จุดตกปลาพิเศษ: ฟองน้ำผุดขึ้นบนผิวน้ำ อยู่ได้ 25 วินาที
 * ถ้าทุ่นตกลงในวงฟอง จะได้ปลาหายากขึ้น
 */
public class BubbleSpot extends Effect {

    public static final double RADIUS = 40;

    public BubbleSpot(double x, double y) {
        super(x, y, 25);
    }

    @Override
    public boolean isGroundLayer() {
        return true;
    }

    /** จุด (px, py) อยู่ในวงฟองหรือไม่ */
    public boolean contains(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return Math.sqrt(dx * dx + dy * dy) <= RADIUS;
    }

    /** ใช้จุดนี้ไปแล้ว ให้หายไปทันที */
    public void consume() {
        age = lifetime;
    }

    @Override
    public void draw(GraphicsContext gc) {
        // ค่อย ๆ ปรากฏใน 1 วินาทีแรก และค่อย ๆ หายใน 2 วินาทีสุดท้าย
        double alpha = Math.min(1, Math.min(age / 1.0, (lifetime - age) / 2.0));
        if (alpha <= 0) {
            return;
        }

        // วงแสงกระพริบ บอกขอบเขตของจุด
        double pulse = 0.5 + 0.5 * Math.sin(age * 3);
        gc.setStroke(Color.rgb(255, 230, 120, 0.35 * alpha * (0.6 + 0.4 * pulse)));
        gc.setLineWidth(2);
        gc.strokeOval(x - RADIUS, y - RADIUS * 0.45, RADIUS * 2, RADIUS * 0.9);

        // ฟองอากาศลอยขึ้น
        for (int i = 0; i < 9; i++) {
            double bx = x + Math.sin(i * 1.7 + age * 1.5) * RADIUS * 0.6;
            double rise = (age * 18 + i * 7) % 16;
            double by = y + Math.cos(i * 2.3) * RADIUS * 0.25 - rise;
            double size = 3 + (i % 3);

            gc.setFill(Color.rgb(235, 250, 255, 0.85 * alpha * (1 - rise / 16)));
            gc.fillOval(bx - size / 2, by - size / 2, size, size);
        }
    }
}
