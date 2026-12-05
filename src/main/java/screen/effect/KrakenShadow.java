package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * เงา Kraken ในทะเล (น้ำลึกใกล้ปลายสะพาน)
 *
 * ต่างจากเงาบอสทั่วไป (BossShadow) ตรงที่
 * 1. หนวด 6 เส้นโผล่ขึ้นจากน้ำก่อน (3 วินาทีแรก) แล้วขึ้น-ลงเป็นจังหวะ
 * 2. หลังจากนั้นเงาปลาหมึกยักษ์ค่อย ๆ ปรากฏใต้น้ำ
 *
 * ตำแหน่ง การว่ายวน และการเช็คว่าทุ่นตกในเงา ใช้ของคลาสแม่ทั้งหมด → override แค่ draw() (Polymorphism)
 */
public class KrakenShadow extends BossShadow {

    /** หนวดโผล่ขึ้นจนสุดภายในกี่วินาที */
    private static final double RISE_SECONDS = 3;

    // ตำแหน่งโคนหนวดรอบตัว (ห่างจากจุดกลางเงา)
    private static final double[][] TENTACLE_SPOTS = {
            {-70, -10}, {-45, 22}, {-15, -28}, {20, 26}, {50, -18}, {75, 12}
    };

    private static final Color TENTACLE = Color.web("#D0506A");
    private static final Color TENTACLE_DARK = Color.web("#9A3046");
    private static final Color SUCKER = Color.web("#FFC8C8");

    /**
     * @param x        จุดกลางที่เงาว่ายวนรอบ (พิกัดโลก)
     * @param y        จุดกลาง แกน y
     * @param lifetime อยู่นานกี่วินาที
     */
    public KrakenShadow(double x, double y, double lifetime) {
        super(x, y, lifetime);
    }

    @Override
    public void draw(GraphicsContext gc) {
        // ค่อย ๆ ปรากฏใน 2 วินาทีแรก และค่อย ๆ หายใน 3 วินาทีสุดท้าย (เหมือนคลาสแม่)
        double alpha = Math.min(1, Math.min(age / 2.0, (lifetime - age) / 3.0));
        if (alpha <= 0) {
            return;
        }

        double sx = getShadowX();
        double sy = getShadowY();

        drawBodyShadow(gc, sx, sy, alpha);

        // หนวดโผล่จากน้ำ: 3 วินาทีแรกค่อย ๆ ยกขึ้น แล้วขึ้นลงคนละจังหวะกัน
        double rise = Math.min(1, age / RISE_SECONDS);
        for (int i = 0; i < TENTACLE_SPOTS.length; i++) {
            double wave = 0.55 + 0.45 * Math.sin(age * 1.6 + i * 1.3);
            double height = 58 * rise * wave;

            drawTentacle(gc,
                    sx + TENTACLE_SPOTS[i][0], sy + TENTACLE_SPOTS[i][1],
                    height, i, alpha);
        }
    }

    /** เงาตัวปลาหมึกใต้น้ำ: ลำตัวกลมใหญ่ + หนวดยาวลากตามหลัง (เห็นชัดหลังหนวดโผล่ครบแล้ว) */
    private void drawBodyShadow(GraphicsContext gc, double sx, double sy, double alpha) {
        double bodyAlpha = alpha * Math.max(0, Math.min(1, (age - RISE_SECONDS) / 2.0));
        if (bodyAlpha <= 0) {
            return;
        }

        Color shadow = Color.rgb(25, 10, 30, 0.5 * bodyAlpha);
        gc.setFill(shadow);
        gc.fillOval(sx - 20, sy - 24, 80, 48);     // ลำตัว (หัวอยู่ทางขวา)

        // หนวดใต้น้ำ 8 เส้นลากไปทางซ้าย
        gc.setStroke(shadow);
        gc.setLineWidth(5);
        for (int i = 0; i < 8; i++) {
            double offset = (i - 3.5) * 5;
            double sway = Math.sin(age * 2 + i) * 8;
            gc.strokeLine(sx - 15, sy + offset * 0.6, sx - 75, sy + offset * 1.8 + sway);
        }

        // ตาเรืองแสงจาง ๆ 2 ข้าง
        gc.setFill(Color.rgb(255, 210, 90, 0.5 * bodyAlpha));
        gc.fillOval(sx + 30, sy - 12, 7, 7);
        gc.fillOval(sx + 30, sy + 5, 7, 7);
    }

    /**
     * หนวด 1 เส้นโผล่จากผิวน้ำ: ต่อกันเป็นชิ้นสี่เหลี่ยม เรียวขึ้นและโค้งไปมา มีปุ่มดูดด้านหนึ่ง
     *
     * @param baseX  โคนหนวด (ผิวน้ำ)
     * @param baseY  โคนหนวด แกน y
     * @param height สูงจากผิวน้ำกี่พิกเซล
     * @param index  ลำดับหนวด (ให้แต่ละเส้นโค้งไม่เหมือนกัน)
     */
    private void drawTentacle(GraphicsContext gc, double baseX, double baseY,
                              double height, int index, double alpha) {
        // วงน้ำรอบโคนหนวด
        gc.setStroke(Color.rgb(220, 240, 255, 0.5 * alpha));
        gc.setLineWidth(2);
        gc.strokeOval(baseX - 13, baseY - 4, 26, 8);

        if (height < 2) {
            return;
        }

        int pieces = 10;
        for (int k = 0; k <= pieces; k++) {
            double t = (double) k / pieces;                         // 0 = โคน, 1 = ปลาย
            double bend = Math.sin(t * 2.5 + age * 2 + index) * 7 * t;
            double px = baseX + bend;
            double py = baseY - t * height;
            double width = 13 * (1 - t * 0.6);

            gc.setFill((k % 2 == 0) ? withAlpha(TENTACLE, alpha) : withAlpha(TENTACLE_DARK, alpha));
            gc.fillRect(px - width / 2, py - height / pieces, width, height / pieces + 1);

            // ปุ่มดูดด้านซ้ายของหนวด ทุก 2 ชิ้น
            if (k % 2 == 1 && k < pieces) {
                gc.setFill(withAlpha(SUCKER, alpha));
                gc.fillRect(px - width / 2 + 1, py - 2, 3, 3);
            }
        }

        // ปลายหนวดม้วนเล็กน้อย
        double tipX = baseX + Math.sin(2.5 + age * 2 + index) * 7;
        double tipY = baseY - height;
        gc.setFill(withAlpha(TENTACLE_DARK, alpha));
        gc.fillRect(tipX, tipY - 4, 6, 4);
    }

    /** สีเดิมแต่จางลงตาม alpha */
    private Color withAlpha(Color color, double alpha) {
        return Color.color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }
}
