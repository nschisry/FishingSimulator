package screen;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.shape.Line;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

/**
 * แถบปุ่มวาร์ปด้านซ้ายของฉากเกม กดแล้วตัวละครไปยืนหน้าสิ่งก่อสร้างนั้น (กด E เปิดเอง)
 * - แม่น้ำ: SHOP / QUESTS / AQUARIUM / CAMPFIRE / BOAT
 * - ทะเล: SHOP / CAMPFIRE / BOAT (ทะเลไม่มีบอร์ดเควสและตู้ปลา)
 */
public class QuickTravelBar extends VBox {

    public static final String SHOP = "SHOP";
    public static final String QUESTS = "QUESTS";
    public static final String AQUARIUM = "AQUARIUM";
    public static final String CAMPFIRE = "CAMPFIRE";
    public static final String BOAT = "BOAT";

    /**
     * @param sea      true = แถบของแผนที่ทะเล
     * @param onTravel เมื่อกดปุ่ม (ส่งชื่อที่หมาย เช่น SHOP)
     */
    public QuickTravelBar(boolean sea, Consumer<String> onTravel) {
        super(5);
        setPadding(new Insets(8, 10, 10, 10));
        setAlignment(Pos.TOP_CENTER);

        // กรอบไม้แบบเดียวกับป้ายบัฟ / หน้าต่างอื่น ๆ ไม่ยืดเต็มฉากเกม
        UIStyle.stylePanel(this);
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        Label title = UIStyle.createLabel("GO TO", 15);
        title.setTextFill(Color.web(UIStyle.GOLD));

        // เส้นคั่นใต้หัวข้อ
        Line divider = new Line(0, 0, 90, 0);
        divider.setStroke(Color.web(UIStyle.WOOD_MID));
        divider.setStrokeWidth(2);

        getChildren().addAll(title, divider);

        addButton(SHOP, onTravel);
        if (!sea) {
            addButton(QUESTS, onTravel);
            addButton(AQUARIUM, onTravel);
        }
        addButton(CAMPFIRE, onTravel);
        addButton(BOAT, onTravel);
    }

    private void addButton(String place, Consumer<String> onTravel) {
        Button button = UIStyle.createSmallButton(place);
        button.setFocusTraversable(false);   // ไม่แย่งปุ่ม WASD / SPACE จากฉากเกม
        button.setMaxWidth(Double.MAX_VALUE); // ทุกปุ่มกว้างเท่ากัน
        button.setOnAction(event -> onTravel.accept(place));
        getChildren().add(button);
    }
}
