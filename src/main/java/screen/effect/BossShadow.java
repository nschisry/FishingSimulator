package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * เงาปลาบอสใต้น้ำ: เงาปลาดุกยักษ์สีเข้มว่ายวนช้า ๆ มีวงคลื่นรอบตัว
 * ถ้าทุ่นตกลงในเงา จะได้สู้กับบอส (เหมือน BubbleSpot แต่หายากกว่ามาก)
 */
public class BossShadow extends Effect {

    /** รัศมีที่นับว่าทุ่นตกในเงา (กว้างกว่าฟองน้ำนิดหน่อย เพราะเงาว่ายไปมา) */
    public static final double RADIUS = 55;

    // ว่ายวนเป็นวงรีรอบจุดกลาง
    private static final double SWIM_RANGE_X = 30;
    private static final double SWIM_RANGE_Y = 12;
    private static final double SWIM_SPEED = 0.4;

    /**
     * @param x        จุดกลางที่เงาว่ายวนรอบ (พิกัดโลก)
     * @param y        จุดกลาง แกน y
     * @param lifetime อยู่นานกี่วินาที
     */
    public BossShadow(double x, double y, double lifetime) {
        super(x, y, lifetime);
    }

    @Override
    public boolean isGroundLayer() {
        return true;
    }

    /** ตำแหน่งเงาตอนนี้ แกน x */
    public double getShadowX() {
        return x + Math.cos(age * SWIM_SPEED) * SWIM_RANGE_X;
    }

    /** ตำแหน่งเงาตอนนี้ แกน y */
    public double getShadowY() {
        return y + Math.sin(age * SWIM_SPEED) * SWIM_RANGE_Y;
    }

    /** จุด (px, py) อยู่ในเงาไหม */
    public boolean contains(double px, double py) {
        double dx = px - getShadowX();
        double dy = py - getShadowY();
        return Math.sqrt(dx * dx + dy * dy) <= RADIUS;
    }

    /** ใช้เงานี้ไปแล้ว (ทุ่นตกในเงา) ให้หายไปทันที */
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

        double sx = getShadowX();
        double sy = getShadowY();

        // หันหัวไปทางที่กำลังว่าย (ครึ่งรอบแรกไปซ้าย ครึ่งหลังไปขวา)
        boolean facingRight = Math.sin(age * SWIM_SPEED) > 0;
        double dir = facingRight ? 1 : -1;

        // วงคลื่นจาง ๆ ขยายออกเป็นจังหวะ
        for (int i = 0; i < 2; i++) {
            double wave = ((age * 0.5) + i * 0.5) % 1.0;
            double r = 40 + wave * 40;
            gc.setStroke(Color.rgb(200, 230, 255, 0.35 * alpha * (1 - wave)));
            gc.setLineWidth(2);
            gc.strokeOval(sx - r, sy - r * 0.4, r * 2, r * 0.8);
        }

        Color shadow = Color.rgb(15, 25, 35, 0.55 * alpha);
        gc.setFill(shadow);

        // ลำตัว
        gc.fillOval(sx - 50, sy - 13, 100, 26);

        // หาง (สามเหลี่ยมด้านตรงข้ามหัว)
        double tailX = sx - dir * 48;
        gc.fillPolygon(
                new double[]{tailX, tailX - dir * 26, tailX - dir * 26},
                new double[]{sy, sy - 15, sy + 15},
                3
        );

        // หนวดยาว 4 เส้นที่หัว (ลักษณะเด่นของ Old Whiskers)
        double headX = sx + dir * 48;
        gc.setStroke(shadow);
        gc.setLineWidth(3);
        double wiggle = Math.sin(age * 3) * 4;
        gc.strokeLine(headX, sy - 4, headX + dir * 30, sy - 14 + wiggle);
        gc.strokeLine(headX, sy - 1, headX + dir * 34, sy - 2 - wiggle);
        gc.strokeLine(headX, sy + 2, headX + dir * 32, sy + 10 + wiggle);
        gc.strokeLine(headX - dir * 4, sy + 5, headX + dir * 22, sy + 18 - wiggle);

        // ฟองอากาศผุดเหนือหัวเป็นระยะ
        for (int i = 0; i < 4; i++) {
            double rise = (age * 14 + i * 9) % 24;
            double bx = headX + Math.sin(i * 2.1 + age) * 8;
            double by = sy - 6 - rise;
            gc.setFill(Color.rgb(220, 240, 255, 0.6 * alpha * (1 - rise / 24)));
            gc.fillOval(bx - 2, by - 2, 4, 4);
        }
    }
}
