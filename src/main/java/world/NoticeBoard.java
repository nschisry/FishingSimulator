package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * บอร์ดสมุดสะสมปลา ริมแม่น้ำ
 * เดินไปใกล้ ๆ แล้วกด E เพื่อดูปลาที่ค้นพบแล้ว
 */
public class NoticeBoard extends WorldObject implements Interactable {

    private final Runnable onRead;

    public NoticeBoard(Runnable onRead) {
        super(1880, 700, 64, 16);    // ตำแหน่งในโลก (x, y) ข้างท่าเรือ
        this.onRead = onRead;
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    /** ยืนอยู่รอบ ๆ บอร์ดในระยะ 60 พิกเซล */
    @Override
    public boolean isNear(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return Math.sqrt(dx * dx + dy * dy) < 60;
    }

    @Override
    public String getPromptText() {
        return "[E] Fish Collection";
    }

    @Override
    public void interact() {
        onRead.run();
    }

    // ---------------------------------
    // วาดบอร์ด
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(x - 36, y - 6, 72, 12);

        // เสา
        gc.setFill(Color.web("#5C3D1E"));
        gc.fillRect(x - 28, y - 60, 6, 60);
        gc.fillRect(x + 22, y - 60, 6, 60);

        // แผ่นบอร์ด
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 34, y - 70, 68, 44);
        gc.setFill(Color.web("#A0703C"));
        gc.fillRect(x - 31, y - 67, 62, 38);

        // กระดาษรูปปลาที่ติดไว้ (ปลิวเล็กน้อย)
        double flutter = Math.sin(time * 2) * 1;

        gc.setFill(Color.web("#FFF4D6"));
        gc.fillRect(x - 26, y - 62 + flutter, 22, 16);
        gc.fillRect(x + 2, y - 60 - flutter, 22, 16);
        gc.fillRect(x - 12, y - 44, 22, 12);

        // รูปปลาเล็ก ๆ บนกระดาษ
        gc.setFill(Color.web("#3393C2"));
        gc.fillOval(x - 22, y - 57 + flutter, 12, 6);
        gc.fillRect(x - 10, y - 57 + flutter, 3, 6);

        gc.setFill(Color.web("#E08E1B"));
        gc.fillOval(x + 6, y - 55 - flutter, 12, 6);
        gc.fillRect(x + 18, y - 55 - flutter, 3, 6);

        // หมุด
        gc.setFill(Color.web("#E53935"));
        gc.fillRect(x - 16, y - 63 + flutter, 3, 3);
        gc.fillRect(x + 12, y - 61 - flutter, 3, 3);
        gc.fillRect(x - 2, y - 45, 3, 3);
    }
}
