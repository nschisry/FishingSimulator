package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import model.Player;
import model.map.GameMap;
import model.map.SeaMap;

/**
 * เรือที่จอดข้างปลายท่าเรือ ใช้เดินทางระหว่างแผนที่แม่น้ำกับทะเล
 *
 * - ที่แม่น้ำ: ครั้งแรกต้องซื้อตั๋ว (SeaMap.TICKET_PRICE) ซื้อแล้วไปทะเลได้ฟรีตลอด
 * - ที่ทะเล: กด E เพื่อกลับแม่น้ำ
 * การซื้อตั๋วและการเปลี่ยนแผนที่อยู่ใน GameScreen คลาสนี้แค่บอกว่ากด E แล้ว
 */
public class Boat extends WorldObject implements Interactable {

    private final GameMap map;
    private final Player player;
    private final Runnable onUse;

    /**
     * @param map    แผนที่ที่เรือจอดอยู่ (ใช้หาตำแหน่งปลายท่าเรือ)
     * @param player ผู้เล่น (ดูว่ามีตั๋วแล้วหรือยัง เพื่อเปลี่ยนข้อความ)
     * @param onUse  เมื่อกด E (GameScreen ถามซื้อตั๋ว / ล่องเรือ)
     */
    public Boat(GameMap map, Player player, Runnable onUse) {
        // เรือลอยอยู่ในน้ำ ผู้เล่นเดินไปชนไม่ได้อยู่แล้ว จึงให้ฐานลึก 0
        super(map.getBoatX(), map.getBoatY(), 70, 0);
        this.map = map;
        this.player = player;
        this.onUse = onUse;
    }

    /** เรือลำนี้อยู่ที่ทะเลไหม (ใช้เลือกข้อความและทิศทาง) */
    private boolean isAtSea() {
        return map instanceof SeaMap;
    }

    // ---------------------------------
    // Interactable
    // ---------------------------------

    /** ต้องยืนอยู่ปลายท่าเรือ (ข้าง ๆ เรือ) */
    @Override
    public boolean isNear(double px, double py) {
        double dx = px - map.getDockCenterX();
        double dy = py - (map.getDockEnd() - 25);
        return Math.sqrt(dx * dx + dy * dy) < 45;
    }

    @Override
    public String getPromptText() {
        if (isAtSea()) {
            return "[E] Sail back to the River";
        }
        if (player.isSeaUnlocked()) {
            return "[E] Sail to the Sea";
        }
        // ยังไม่มีตั๋ว: บอกทั้งราคาและจำนวนชนิดปลาที่ต้องค้นพบ
        return "[E] Boat to the Sea (" + SeaMap.TICKET_PRICE + " coins, "
                + SeaMap.REQUIRED_SPECIES + " species)";
    }

    @Override
    public void interact() {
        onUse.run();
    }

    // ---------------------------------
    // วาดเรือ (ลอยขึ้นลงเบา ๆ)
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        double bob = Math.sin(time * 1.8) * 1.5;
        double left = x - 34;
        double top = y - 22 + bob;

        // วงน้ำรอบเรือ
        gc.setFill(Color.rgb(255, 255, 255, 0.3));
        gc.fillOval(left - 6, y - 4 + bob, 80, 10);

        // เงาเรือในน้ำ
        gc.setFill(Color.rgb(0, 30, 60, 0.25));
        gc.fillRect(left + 4, y - 2 + bob, 64, 6);

        // ท้องเรือ (กว้างด้านบน แคบด้านล่าง)
        gc.setFill(Color.web("#7A4A26"));
        gc.fillPolygon(
                new double[]{left, left + 68, left + 60, left + 8},
                new double[]{top + 8, top + 8, top + 22, top + 22},
                4
        );

        // แถบสีข้างเรือ (แม่น้ำ = แดง, ทะเล = น้ำเงิน)
        gc.setFill(isAtSea() ? Color.web("#3D7BD9") : Color.web("#D94A3D"));
        gc.fillRect(left + 3, top + 11, 62, 4);

        // ขอบเรือ
        gc.setFill(Color.web("#A86E3C"));
        gc.fillRect(left - 2, top + 5, 72, 4);
        gc.setFill(Color.web("#5A3418"));
        gc.fillRect(left + 22, top + 2, 4, 6);
        gc.fillRect(left + 44, top + 2, 4, 6);

        // เสากระโดงและใบเรือ (สะบัดตามลม)
        double flap = Math.sin(time * 3) * 2;
        gc.setFill(Color.web("#5A3418"));
        gc.fillRect(x - 2, top - 44, 4, 50);

        gc.setFill(Color.web("#F4EEDC"));
        gc.fillPolygon(
                new double[]{x + 3, x + 30 + flap, x + 3},
                new double[]{top - 42, top - 4, top - 4},
                3
        );
        gc.setFill(Color.web("#DCD3B8"));
        gc.fillRect(x + 3, top - 10, 22 + flap, 3);

        // ธงบนยอดเสา
        gc.setFill(isAtSea() ? Color.web("#3D7BD9") : Color.web("#FFD34D"));
        gc.fillPolygon(
                new double[]{x - 2, x - 16, x - 2},
                new double[]{top - 46, top - 42 + flap, top - 38},
                3
        );

        // ป้ายตั๋ว (ยังไม่มีตั๋ว = ป้ายทอง "$")
        if (!isAtSea() && !player.isSeaUnlocked()) {
            gc.setFill(Color.web("#4A2F17"));
            gc.fillRect(x - 30, top - 24, 20, 14);
            gc.setFill(Color.web("#FFD34D"));
            gc.fillRect(x - 28, top - 22, 16, 10);
            gc.setFill(Color.web("#7A5A10"));
            gc.fillRect(x - 21, top - 21, 2, 8);
            gc.fillRect(x - 24, top - 19, 8, 2);
            gc.fillRect(x - 24, top - 15, 8, 2);
        }
    }

    /** ตะเกียงบนเรือส่องสว่างตอนกลางคืน */
    @Override
    public void drawNightLight(GraphicsContext gc, double darkness) {
        double lampX = x - 22;
        double lampY = y - 26;

        gc.setFill(Color.rgb(255, 210, 120, darkness * 0.35));
        gc.fillOval(lampX - 40, lampY - 30, 80, 60);
        gc.setFill(Color.rgb(255, 230, 160, darkness * 0.6));
        gc.fillOval(lampX - 14, lampY - 10, 28, 20);

        gc.setFill(Color.web("#FFE7A0"));
        gc.fillRect(lampX - 3, lampY - 4, 6, 8);
    }
}
