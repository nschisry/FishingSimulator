package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import screen.SparkleArt;

/**
 * จุดแสงเรืองใต้น้ำ: โผล่ตอนหมอกยามเช้า หมอกละ 1 จุด อยู่ได้ 40 วินาที
 * ถ้าทุ่นตกลงในวงแสง ปลาที่ได้จะเป็นปลาเรืองแสง (Shiny) แน่นอน
 *
 * คล้าย BubbleSpot (คลาสลูกของ Effect เหมือนกัน) แต่วาดเป็นแสงเรืองสีทองกับประกายดาว
 */
public class GlowSpot extends Effect {

    public static final double RADIUS = 36;

    public GlowSpot(double x, double y) {
        super(x, y, 40);
    }

    @Override
    public boolean isGroundLayer() {
        return true;
    }

    /** จุด (px, py) อยู่ในวงแสงหรือไม่ */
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
        // ค่อย ๆ ปรากฏใน 2 วินาทีแรก และค่อย ๆ หายใน 3 วินาทีสุดท้าย
        double alpha = Math.min(1, Math.min(age / 2.0, (lifetime - age) / 3.0));
        if (alpha <= 0) {
            return;
        }

        double pulse = 0.5 + 0.5 * Math.sin(age * 2.2);

        // แสงเรืองใต้น้ำ 3 ชั้น (นอกจาง → ในสว่าง)
        gc.setFill(Color.rgb(255, 230, 128, 0.18 * alpha * (0.7 + 0.3 * pulse)));
        gc.fillOval(x - RADIUS * 1.3, y - RADIUS * 0.6, RADIUS * 2.6, RADIUS * 1.2);

        gc.setFill(Color.rgb(255, 240, 170, 0.28 * alpha));
        gc.fillOval(x - RADIUS * 0.8, y - RADIUS * 0.36, RADIUS * 1.6, RADIUS * 0.72);

        gc.setFill(Color.rgb(255, 252, 225, 0.5 * alpha * (0.6 + 0.4 * pulse)));
        gc.fillOval(x - RADIUS * 0.3, y - RADIUS * 0.14, RADIUS * 0.6, RADIUS * 0.28);

        // ขอบวงบอกขอบเขตที่ต้องเหวี่ยงให้โดน
        gc.setStroke(Color.rgb(255, 230, 128, 0.4 * alpha));
        gc.setLineWidth(1.5);
        gc.strokeOval(x - RADIUS, y - RADIUS * 0.45, RADIUS * 2, RADIUS * 0.9);

        // ประกายดาวลอยขึ้นจากแสง (ใช้ SparkleArt เดียวกับปลาเรืองแสง)
        for (int i = 0; i < 5; i++) {
            double rise = (age * 10 + i * 9) % 30;
            double sx = x + Math.sin(i * 2.1 + age) * RADIUS * 0.6;
            double sy = y - rise;
            double fade = alpha * (1 - rise / 30);
            SparkleArt.drawStar(gc, sx, sy, 3 + (i % 2), SparkleArt.SHINY_COLOR, fade);
        }
    }
}
