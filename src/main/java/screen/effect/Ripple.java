package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * วงคลื่นบนผิวน้ำ ขยายออกแล้วค่อย ๆ จางหาย
 */
public class Ripple extends Effect {

    private final double maxRadius;

    public Ripple(double x, double y, double maxRadius, double lifetime) {
        super(x, y, lifetime);
        this.maxRadius = maxRadius;
    }

    @Override
    public boolean isGroundLayer() {
        return true;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double p = getProgress();
        double radius = 3 + maxRadius * p;

        gc.setStroke(Color.rgb(255, 255, 255, 0.65 * (1 - p)));
        gc.setLineWidth(2);

        // วงรีแบน ๆ เพื่อให้ดูเหมือนมองผิวน้ำจากด้านบนเฉียง ๆ
        gc.strokeOval(x - radius, y - radius * 0.45, radius * 2, radius * 0.9);
    }
}
