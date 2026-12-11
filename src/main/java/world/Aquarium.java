package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.AquariumTank;
import model.FishCollection;
import screen.art.FishArt;
import screen.art.SparkleArt;

import java.util.ArrayList;

/**
 * ตู้ปลาโชว์ 3 ช่อง: ผู้เล่นเลือกปลาเองได้ ช่องที่ไม่ได้เลือกจะโชว์ปลาหายากสุดอัตโนมัติ
 * (กติกาการเลือกอยู่ใน model/AquariumTank คลาสนี้ทำแค่วาดและรับปุ่ม E)
 * ชนิดที่เคยได้ตัวเรืองแสง จะว่ายพร้อมประกายกะพริบ
 * กด E เพื่อเปิดหน้าเลือกปลา
 */
public class Aquarium extends WorldObject implements Interactable {

    private final FishCollection collection;
    private final AquariumTank tank;
    private final Runnable onOpen;

    // เวลาล่าสุดจาก draw() (ใช้ทำแสงกะพริบใน drawNightLight)
    private double lastTime = 0;

    /**
     * @param collection สมุดสะสมปลา (ดูว่าค้นพบชนิดไหนแล้ว และเคยได้ตัวเรืองแสงไหม)
     * @param tank       ปลาที่ผู้เล่นเลือกไว้ในแต่ละช่อง
     * @param onOpen     เมื่อกด E (เปิดหน้าเลือกปลา)
     */
    public Aquarium(FishCollection collection, AquariumTank tank, Runnable onOpen) {
        super(1040, 360, 76, 14);    // ตำแหน่งในโลก (x, y)
        this.collection = collection;
        this.tank = tank;
        this.onOpen = onOpen;
    }

    /** ปลาที่โชว์ในตู้ (ช่องที่เลือกเอง + ช่องอัตโนมัติ) */
    public ArrayList<String> getShownFish() {
        return tank.getShownFish(collection);
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    @Override
    public boolean isNear(double px, double py) {
        return Math.abs(px - x) < 50 && py >= y - 10 && py < y + 45;
    }

    @Override
    public String getPromptText() {
        return "[E] Choose tank fish";
    }

    @Override
    public void interact() {
        onOpen.run();
    }

    // ---------------------------------
    // วาดตู้ปลา
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        lastTime = time;
        double left = x - 38;
        double tankTop = y - 70;

        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(left - 4, y - 6, 84, 12);

        // ขาตั้งไม้
        gc.setFill(Color.web("#6B4423"));
        gc.fillRect(left, y - 22, 76, 22);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(left, y - 22, 76, 3);
        gc.fillRect(left + 36, y - 19, 3, 19);

        // ขอบตู้
        gc.setFill(Color.web("#3B2414"));
        gc.fillRect(left - 2, tankTop - 2, 80, 52);

        // น้ำในตู้
        gc.setFill(Color.web("#4FB3D9"));
        gc.fillRect(left, tankTop, 76, 48);
        gc.setFill(Color.web("#3A93BE"));
        gc.fillRect(left, tankTop + 32, 76, 16);

        // ทรายกับสาหร่ายด้านล่าง
        gc.setFill(Color.web("#E8CF8E"));
        gc.fillRect(left, tankTop + 44, 76, 4);

        double sway = Math.sin(time * 2) * 2;
        gc.setFill(Color.web("#3E8A3E"));
        gc.fillRect(left + 6 + sway, tankTop + 30, 3, 14);
        gc.fillRect(left + 66 - sway, tankTop + 26, 3, 18);

        // ปลาว่ายไปมา
        ArrayList<String> shown = getShownFish();
        for (int i = 0; i < shown.size(); i++) {
            double swim = Math.sin(time * 0.9 + i * 2.1) * 10;
            double fx = left + 14 + swim;   // ว่ายอยู่ในช่วงกว้างของตู้
            double fy = tankTop + 2 + i * 13 + Math.sin(time * 2 + i) * 1.5;
            FishArt.draw(gc, shown.get(i), fx, fy, 0.9);

            // เคยได้ตัวเรืองแสงของชนิดนี้ = โชว์ตัวเรืองแสง (กรอบรูป 44 x 20 × 0.9)
            if (collection.hasShiny(shown.get(i))) {
                SparkleArt.drawSparkles(gc, fx, fy, 40, 18,
                        3, time + i * 0.5, SparkleArt.SHINY_COLOR);
            }

            // ปลาไหลไฟฟ้า: สายฟ้ากะพริบในตู้
            if (SparkleArt.isElectric(shown.get(i))) {
                SparkleArt.drawLightning(gc, fx, fy, 40, 18, time + i * 0.5);
            }
        }

        // ฟองอากาศลอยขึ้น
        for (int i = 0; i < 3; i++) {
            double phase = (time * 0.5 + i * 0.33) % 1.0;
            gc.setFill(Color.rgb(255, 255, 255, 0.7 * (1 - phase)));
            gc.fillRect(left + 58 + i * 3, tankTop + 42 - phase * 38, 2, 2);
        }

        // แสงสะท้อนกระจก
        gc.setFill(Color.rgb(255, 255, 255, 0.25));
        gc.fillRect(left + 4, tankTop + 3, 3, 18);

        // ฝาตู้
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(left - 4, tankTop - 6, 84, 5);
    }

    /** กลางคืน: ไฟในตู้ปลาเรืองแสงสีฟ้า */
    @Override
    public void drawNightLight(GraphicsContext gc, double darkness) {
        if (darkness <= 0.05) {
            return;
        }

        double strength = darkness / 0.55;

        gc.setFill(Color.rgb(120, 200, 255, 0.12 * strength));
        gc.fillOval(x - 60, y - 95, 120, 100);
        gc.setFill(Color.rgb(140, 215, 255, 0.25 * strength));
        gc.fillRect(x - 38, y - 70, 76, 48);

        // มีปลาไหลไฟฟ้าในตู้: เรืองแสงสีเหลืองเพิ่ม (กะพริบตามเวลาจริงของระบบ)
        for (String fishName : getShownFish()) {
            if (SparkleArt.isElectric(fishName)) {
                double flicker = 0.6 + 0.4 * Math.sin(lastTime * 10);
                gc.setFill(Color.rgb(255, 232, 77, 0.18 * strength * flicker));
                gc.fillOval(x - 70, y - 105, 140, 120);
            }
        }
    }
}
