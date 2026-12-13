package screen.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * ส่วนวาดประกายวิ้ง ๆ แบบ Pixel Art (ใช้ซ้ำได้หลายที่)
 *
 * - drawStar      วาดดาว 4 แฉก 1 ดวง (ใช้ใน Effect "Sparkle" ด้วย)
 * - drawSparkles  วาดดาวหลายดวงรอบกรอบสี่เหลี่ยม แต่ละดวงกะพริบไม่พร้อมกัน
 * - drawLightning วาดสายฟ้าซิกแซกรอบกรอบ กะพริบสลับกัน (ปลาไหลไฟฟ้า)
 *
 * ใช้กับปลาเรืองแสง (Shiny), ถ้วยบอส และปลาไหลไฟฟ้า
 */
public final class SparkleArt {

    /** สีประกายของปลาเรืองแสง (ทองอ่อน) */
    public static final Color SHINY_COLOR = Color.web("#FFE680");

    // ตำแหน่งดาวรอบกรอบ เป็นสัดส่วนของความกว้าง/สูง (0.0 - 1.0)
    // ค่าคงที่ ไม่สุ่ม จึงวาดซ้ำแล้วดาวอยู่ที่เดิม
    private static final double[][] SPOTS = {
            {0.10, 0.10}, {0.35, 0.00}, {0.62, 0.12}, {0.90, 0.05},
            {0.98, 0.55}, {0.78, 0.95}, {0.50, 0.88}, {0.22, 0.98},
            {0.02, 0.55}
    };

    /** สีสายฟ้าของปลาไหลไฟฟ้า (เหลือง และฟ้าขาว สลับกัน) */
    public static final Color ELECTRIC_COLOR = Color.web("#FFE84D");
    private static final Color ELECTRIC_WHITE = Color.web("#C8F6FF");

    // สายฟ้ารอบกรอบ: {จุดเริ่ม x, จุดเริ่ม y (สัดส่วน 0-1), ทิศ x, ทิศ y}
    private static final double[][] BOLTS = {
            {0.25, 0.20, -0.3, -1}, {0.60, 0.15, 0.3, -1}, {0.90, 0.45, 1, -0.2},
            {0.50, 0.85, -0.2, 1}, {0.12, 0.60, -1, 0.3}, {0.78, 0.80, 0.6, 1}
    };

    private SparkleArt() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    /**
     * วาดดาว 4 แฉก 1 ดวง
     *
     * @param x     จุดกลางแกน x
     * @param y     จุดกลางแกน y
     * @param arm   ความยาวแฉก (พิกเซล)
     * @param color สีของแฉก
     * @param alpha ความทึบ 0.0 - 1.0
     */
    public static void drawStar(GraphicsContext gc, double x, double y,
                                double arm, Color color, double alpha) {
        double px = Math.round(x);
        double py = Math.round(y);

        gc.setFill(Color.color(color.getRed(), color.getGreen(), color.getBlue(), alpha));

        // แฉกแนวนอนและแนวตั้ง (หนา 2 พิกเซล)
        gc.fillRect(px - arm, py - 1, arm * 2, 2);
        gc.fillRect(px - 1, py - arm, 2, arm * 2);

        // จุดกลางสีขาวให้ดูสว่าง
        gc.setFill(Color.rgb(255, 255, 255, alpha));
        gc.fillRect(px - 1, py - 1, 2, 2);
    }

    /**
     * วาดประกายหลายดวงรอบกรอบสี่เหลี่ยม (เช่น รอบรูปปลา)
     * ส่ง time ที่เปลี่ยนทุกเฟรม = กะพริบ, ส่งค่าคงที่ = ภาพนิ่ง
     *
     * @param x       มุมซ้ายบนของกรอบ
     * @param y       มุมซ้ายบนของกรอบ
     * @param width   ความกว้างกรอบ
     * @param height  ความสูงกรอบ
     * @param maxArm  แฉกยาวสุดของดาว (พิกเซล)
     * @param time    เวลา (วินาที) ใช้คำนวณจังหวะกะพริบ
     * @param color   สีของประกาย
     */
    public static void drawSparkles(GraphicsContext gc, double x, double y,
                                    double width, double height,
                                    double maxArm, double time, Color color) {
        for (int i = 0; i < SPOTS.length; i++) {
            // แต่ละดวงเริ่มจังหวะต่างกัน (i * 0.37) จึงไม่กะพริบพร้อมกัน
            double phase = (time * 1.2 + i * 0.37) % 1.0;

            // ความสว่างขึ้นแล้วลง: 0 → 1 → 0 ในหนึ่งรอบ
            double brightness = phase < 0.5 ? phase * 2 : (1 - phase) * 2;

            if (brightness < 0.15) {
                continue;   // ช่วงมืด ไม่ต้องวาด
            }

            double starX = x + SPOTS[i][0] * width;
            double starY = y + SPOTS[i][1] * height;
            double arm = 1 + (maxArm - 1) * brightness;

            drawStar(gc, starX, starY, arm, color, brightness);
        }
    }

    /** ปลาชนิดนี้มีประกายไฟฟ้าไหม */
    public static boolean isElectric(String fishName) {
        return "Electric Eel".equals(fishName);
    }

    /**
     * วาดสายฟ้าซิกแซกรอบกรอบสี่เหลี่ยม (เช่น รอบรูปปลาไหลไฟฟ้า)
     * แต่ละเส้นกะพริบไม่พร้อมกัน ส่ง time ที่เปลี่ยนทุกเฟรม = กะพริบ, ส่งค่าคงที่ = ภาพนิ่ง
     *
     * @param x      มุมซ้ายบนของกรอบ
     * @param y      มุมซ้ายบนของกรอบ
     * @param width  ความกว้างกรอบ
     * @param height ความสูงกรอบ
     * @param time   เวลา (วินาที)
     */
    public static void drawLightning(GraphicsContext gc, double x, double y,
                                     double width, double height, double time) {
        double segment = Math.max(2, height * 0.2);           // ความยาวแต่ละท่อนของสายฟ้า
        double thickness = Math.max(1, Math.round(height / 14)); // ความหนาเส้น

        for (int i = 0; i < BOLTS.length; i++) {
            // แต่ละเส้นเริ่มจังหวะต่างกัน ติดประมาณครึ่งหนึ่งของเวลา
            double phase = (time * 2.2 + i * 0.29) % 1.0;
            if (phase > 0.55) {
                continue;
            }

            Color color = (i % 2 == 0) ? ELECTRIC_COLOR : ELECTRIC_WHITE;
            gc.setStroke(color);
            gc.setLineWidth(thickness);

            double startX = x + BOLTS[i][0] * width;
            double startY = y + BOLTS[i][1] * height;

            // ทิศที่สายฟ้าพุ่งออก (ทำให้ยาว 1) และทิศตั้งฉากไว้ทำซิกแซก
            double length = Math.sqrt(BOLTS[i][2] * BOLTS[i][2] + BOLTS[i][3] * BOLTS[i][3]);
            double dirX = BOLTS[i][2] / length;
            double dirY = BOLTS[i][3] / length;
            double sideX = -dirY;
            double sideY = dirX;

            // 3 ท่อน หักซ้าย-ขวาสลับกัน
            for (int k = 0; k < 3; k++) {
                double side = (k % 2 == 0) ? 0.6 : -0.6;
                double nextX = startX + dirX * segment + sideX * segment * side;
                double nextY = startY + dirY * segment + sideY * segment * side;

                gc.strokeLine(startX, startY, nextX, nextY);
                startX = nextX;
                startY = nextY;
            }

            // ประกายสีขาวที่ปลายสายฟ้า
            gc.setFill(Color.WHITE);
            gc.fillRect(startX - thickness, startY - thickness, thickness * 2, thickness * 2);
        }
    }
}
