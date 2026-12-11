package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import screen.art.SparkleArt;

/**
 * ประกายวิ้ง ๆ รูปกากบาท 4 แฉกแบบ Pixel Art
 * ลอยออกจากจุดเกิดช้า ๆ กะพริบ (ขนาดเปลี่ยนไปมา) แล้วจางหาย
 *
 * ใช้ตอนชูปลาโชว์ (ตกได้ หรือกดปุ่ม SHOW)
 */
public class Sparkle extends Effect {

    private final double velocityX;
    private final double velocityY;
    private final double size;
    private final Color color;

    /**
     * @param x         ตำแหน่งเริ่มต้นแกน x
     * @param y         ตำแหน่งเริ่มต้นแกน y
     * @param velocityX ความเร็วแกน x (พิกเซล/วินาที)
     * @param velocityY ความเร็วแกน y (พิกเซล/วินาที)
     * @param size      ความยาวแฉก (พิกเซล)
     * @param lifetime  อายุ (วินาที)
     * @param color     สีของประกาย
     */
    public Sparkle(double x, double y, double velocityX, double velocityY,
                   double size, double lifetime, Color color) {
        super(x, y, lifetime);
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.size = size;
        this.color = color;
    }

    @Override
    protected void onUpdate(double deltaTime) {
        // ลอยออกช้า ๆ ไม่ตกลงเหมือนหยดน้ำ
        x += velocityX * deltaTime;
        y += velocityY * deltaTime;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double alpha = 1 - getProgress();

        // กะพริบ: แฉกยาวสลับสั้นทุก 0.15 วินาที
        boolean bright = (age / 0.15) % 2 < 1;
        double arm = bright ? size : size * 0.5;

        // ใช้ส่วนวาดดาวชุดเดียวกับปลาเรืองแสง
        SparkleArt.drawStar(gc, x, y, arm, color, alpha);
    }
}
