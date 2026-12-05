package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * หยดน้ำกระเซ็น 1 หยด พุ่งขึ้นแล้วตกลงตามแรงโน้มถ่วง
 */
public class SplashParticle extends Effect {

    private static final double GRAVITY = 420;

    private double velocityX;
    private double velocityY;
    private final double size;

    public SplashParticle(double x, double y,
                          double velocityX, double velocityY,
                          double size, double lifetime) {
        super(x, y, lifetime);
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.size = size;
    }

    @Override
    protected void onUpdate(double deltaTime) {
        velocityY += GRAVITY * deltaTime;
        x += velocityX * deltaTime;
        y += velocityY * deltaTime;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double alpha = 1 - getProgress();

        // วาดเป็นสี่เหลี่ยมเล็ก ๆ ให้เข้ากับสไตล์ Pixel Art
        gc.setFill(Color.rgb(225, 246, 255, alpha));
        gc.fillRect(Math.round(x), Math.round(y), size, size);
    }
}
