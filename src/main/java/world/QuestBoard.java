package world;

import interfaces.Interactable;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.quest.Quest;
import system.QuestSystem;

/**
 * บอร์ดเควสกลางหมู่บ้าน (ป้ายไม้มีหลังคา ติดใบเควส 3 ใบ)
 * เดินไปใกล้ ๆ แล้วกด E เพื่อดูเควสและรับรางวัล
 * ถ้ามีเควสที่ทำเสร็จแล้ว จะมีเครื่องหมาย ! สีทองกะพริบอยู่บนป้าย
 */
public class QuestBoard extends WorldObject implements Interactable {

    private final QuestSystem quests;
    private final Runnable onOpen;

    /**
     * @param quests ระบบเควส (ใช้ดูว่ามีเควสที่ทำเสร็จไหม)
     * @param onOpen เมื่อกด E (GameScreen เปิดหน้าบอร์ดเควส)
     */
    public QuestBoard(QuestSystem quests, Runnable onOpen) {
        super(1580, 420, 76, 16);    // ตำแหน่งในโลก (x, y) ที่ว่างในหมู่บ้าน
        this.quests = quests;
        this.onOpen = onOpen;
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
        if (quests.hasCompletedQuest()) {
            return "[E] Quest Board (reward ready!)";
        }
        return "[E] Quest Board";
    }

    @Override
    public void interact() {
        onOpen.run();
    }

    // ---------------------------------
    // วาดบอร์ด
    // ---------------------------------

    @Override
    public void draw(GraphicsContext gc, double time) {
        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(x - 42, y - 6, 84, 12);

        // เสา 2 ต้น
        gc.setFill(Color.web("#5C3D1E"));
        gc.fillRect(x - 34, y - 78, 7, 78);
        gc.fillRect(x + 27, y - 78, 7, 78);

        // แผ่นบอร์ด
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 40, y - 76, 80, 50);
        gc.setFill(Color.web("#8B5A2B"));
        gc.fillRect(x - 37, y - 73, 74, 44);

        // หลังคาไม้ (สีแดงเข้ม ให้ต่างจากบอร์ดสมุดสะสมปลา)
        gc.setFill(Color.web("#7A2E22"));
        gc.fillRect(x - 48, y - 86, 96, 10);
        gc.setFill(Color.web("#A8432F"));
        gc.fillRect(x - 44, y - 92, 88, 7);
        gc.setFill(Color.web("#5A1F17"));
        gc.fillRect(x - 48, y - 78, 96, 2);

        // ใบเควส 3 ใบ (ทำเสร็จแล้ว = มีตราสีเขียว)
        for (int i = 0; i < QuestSystem.QUEST_COUNT; i++) {
            Quest quest = quests.getQuest(i);
            double paperX = x - 33 + i * 23;
            double paperY = y - 69 + ((i == 1) ? 3 : 0);
            drawQuestPaper(gc, paperX, paperY, quest.isComplete());
        }

        // มีเควสเสร็จ: เครื่องหมาย ! สีทองกะพริบเหนือหลังคา
        if (quests.hasCompletedQuest()) {
            drawReadyMark(gc, time);
        }
    }

    /** ใบเควส 1 ใบ: กระดาษ + เส้นตัวหนังสือ + หมุด (หรือตราสีเขียวถ้าทำเสร็จ) */
    private void drawQuestPaper(GraphicsContext gc, double px, double py, boolean complete) {
        gc.setFill(Color.web("#FFF4D6"));
        gc.fillRect(px, py, 20, 26);

        // เส้นตัวหนังสือ
        gc.setFill(Color.web("#B89B6A"));
        gc.fillRect(px + 3, py + 6, 14, 2);
        gc.fillRect(px + 3, py + 11, 11, 2);
        gc.fillRect(px + 3, py + 16, 13, 2);

        if (complete) {
            // ตราสีเขียวรูปเครื่องหมายถูก
            gc.setFill(Color.web("#3FA34D"));
            gc.fillRect(px + 9, py + 17, 9, 8);
            gc.setFill(Color.WHITE);
            gc.fillRect(px + 10, py + 21, 2, 2);
            gc.fillRect(px + 12, py + 22, 2, 2);
            gc.fillRect(px + 14, py + 19, 2, 3);
        }

        // หมุด
        gc.setFill(Color.web("#E53935"));
        gc.fillRect(px + 9, py - 1, 3, 3);
    }

    /** เครื่องหมาย ! สีทอง ลอยขึ้นลงและกะพริบ */
    private void drawReadyMark(GraphicsContext gc, double time) {
        double bob = Math.sin(time * 4) * 3;
        double alpha = 0.6 + 0.4 * Math.abs(Math.sin(time * 3));
        double markY = y - 122 + bob;

        // พื้นวงกลมเข้ม
        gc.setFill(Color.rgb(40, 25, 10, 0.7 * alpha));
        gc.fillOval(x - 11, markY - 3, 22, 30);

        // ตัว !
        gc.setFill(Color.web("#FFD966", alpha));
        gc.fillRect(x - 3, markY + 2, 6, 14);
        gc.fillRect(x - 3, markY + 19, 6, 5);
    }
}
