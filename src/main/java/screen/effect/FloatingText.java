package screen.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * ข้อความที่ลอยขึ้นแล้วจางหาย เช่น "+ Carp"
 */
public class FloatingText extends Effect {

    private final String text;
    private final Color color;

    public FloatingText(double x, double y, String text, Color color) {
        super(x, y, 1.6);
        this.text = text;
        this.color = color;
    }

    @Override
    protected void onUpdate(double deltaTime) {
        y -= 28 * deltaTime;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double alpha = 1 - getProgress();

        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 18));
        gc.setTextAlign(TextAlignment.CENTER);

        // เงาตัวอักษร
        gc.setFill(Color.rgb(40, 25, 10, alpha));
        gc.fillText(text, x + 2, y + 2);

        gc.setFill(Color.color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        gc.fillText(text, x, y);

        gc.setTextAlign(TextAlignment.LEFT);
    }
}
