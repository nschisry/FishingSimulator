package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * ร้านขายอุปกรณ์ตกปลา
 * เดินไปหน้าประตูแล้วกด E เพื่อเข้าร้าน
 */
public class ShopBuilding extends WorldObject implements Interactable {

    private final Runnable onEnter;

    /**
     * @param onEnter สิ่งที่ทำเมื่อผู้เล่นกด E (GameScreen จะเปิดหน้าร้านค้า)
     */
    public ShopBuilding(Runnable onEnter) {
        this(800, 470, onEnter);    // ตำแหน่งในโลก (x, y) ฝั่งซ้ายของหมู่บ้าน
    }

    /**
     * ร้านค้าที่ตำแหน่งอื่น (ใช้กับร้านริมหาดในแผนที่ทะเล)
     *
     * @param x       ตำแหน่งในโลก แกน x (กึ่งกลางฐาน)
     * @param y       ตำแหน่งในโลก แกน y (ขอบล่างของฐาน)
     * @param onEnter เมื่อกด E เข้าร้าน
     */
    public ShopBuilding(double x, double y, Runnable onEnter) {
        super(x, y, 140, 45);
        this.onEnter = onEnter;
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    /** ต้องยืนอยู่หน้าประตู */
    @Override
    public boolean isNear(double px, double py) {
        return Math.abs(px - x) < 45 && py >= y && py < y + 55;
    }

    @Override
    public String getPromptText() {
        return "[E] Enter Shop";
    }

    @Override
    public void interact() {
        onEnter.run();
    }

    // ---------------------------------
    // วาดร้านค้า
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        double left = x - 70;
        double wallTop = y - 80;

        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(left - 10, y - 12, 160, 24);

        // ผนังไม้
        gc.setFill(Color.web("#C8955A"));
        gc.fillRect(left, wallTop, 140, 80);

        gc.setFill(Color.web("#B07E47"));
        for (double py = wallTop + 10; py < y; py += 10) {
            gc.fillRect(left, py, 140, 2);
        }

        // หลังคา (เป็นขั้นบันได แบบ Pixel Art)
        gc.setFill(Color.web("#B5403A"));
        for (int i = 0; i < 6; i++) {
            double inset = i * 12;
            gc.fillRect(left - 12 + inset, wallTop - 8 - i * 8, 164 - inset * 2, 10);
        }

        gc.setFill(Color.web("#8E2F2A"));
        gc.fillRect(left - 12, wallTop, 164, 4);

        // ป้ายร้าน
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 38, wallTop - 24, 76, 22);
        gc.setFill(Color.web("#F4E3B5"));
        gc.fillRect(x - 35, wallTop - 21, 70, 16);

        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillText("SHOP", x, wallTop - 8);
        gc.setTextAlign(TextAlignment.LEFT);

        // หน้าต่าง
        drawWindow(gc, left + 14, wallTop + 22);
        drawWindow(gc, left + 102, wallTop + 22);

        // กันสาดลายทาง
        for (int i = 0; i < 7; i++) {
            gc.setFill(i % 2 == 0 ? Color.web("#FFFFFF") : Color.web("#3E8A3E"));
            gc.fillRect(x - 35 + i * 10, wallTop + 10, 10, 10);
        }

        // ประตู
        gc.setFill(Color.web("#6B4423"));
        gc.fillRect(x - 15, y - 44, 30, 44);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 15, y - 44, 30, 3);
        gc.setFill(Color.web("#FFD966"));
        gc.fillRect(x + 8, y - 24, 3, 3);

        // ตะเกียงกระพริบเบา ๆ
        double glow = 0.5 + 0.5 * Math.sin(time * 3);
        gc.setFill(Color.rgb(255, 220, 120, 0.25 + 0.2 * glow));
        gc.fillOval(x + 18, y - 58, 20, 20);
        gc.setFill(Color.web("#FFD966"));
        gc.fillRect(x + 24, y - 52, 8, 8);

        // ถังปลาหน้าร้าน
        gc.setFill(Color.web("#7A5230"));
        gc.fillRect(left + 8, y - 18, 22, 18);
        gc.setFill(Color.web("#4FB3D9"));
        gc.fillRect(left + 10, y - 18, 18, 4);
    }

    /** กลางคืน: หน้าต่างและตะเกียงของร้านเปิดไฟสว่าง */
    @Override
    public void drawNightLight(GraphicsContext gc, double darkness) {
        if (darkness <= 0.05) {
            return;
        }

        double strength = darkness / 0.55;
        double left = x - 70;
        double wallTop = y - 80;

        // แสงรอบ ๆ ร้าน
        gc.setFill(Color.rgb(255, 210, 120, 0.12 * strength));
        gc.fillOval(x - 110, y - 120, 220, 160);

        // หน้าต่างเปิดไฟ
        gc.setFill(Color.rgb(255, 220, 130, 0.85 * strength));
        gc.fillRect(left + 14, wallTop + 22, 24, 20);
        gc.fillRect(left + 102, wallTop + 22, 24, 20);

        // ตะเกียงหน้าร้าน
        gc.setFill(Color.rgb(255, 230, 140, 0.35 * strength));
        gc.fillOval(x + 6, y - 70, 44, 44);
        gc.setFill(Color.web("#FFE9A6"));
        gc.fillRect(x + 24, y - 52, 8, 8);
    }

    private void drawWindow(GraphicsContext gc, double wx, double wy) {
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(wx - 2, wy - 2, 28, 24);
        gc.setFill(Color.web("#9FD8F0"));
        gc.fillRect(wx, wy, 24, 20);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(wx + 11, wy, 2, 20);
        gc.fillRect(wx, wy + 9, 24, 2);
    }
}
