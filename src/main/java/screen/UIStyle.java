package screen;

import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

/**
 * รวมสี ฟอนต์ และสไตล์ของ UI ไว้ที่เดียว
 * ทุกหน้าจอเรียกใช้คลาสนี้ เพื่อให้หน้าตาเกมไปในทางเดียวกัน
 *
 * กันข้อความถูกตัดเป็น "..." บนจอเล็ก (เช่น โน้ตบุ๊ก/Mac):
 * - ปุ่มและ ComboBox: ห้ามถูกบีบให้แคบกว่าข้อความ (setMinWidth(USE_PREF_SIZE))
 * - ข้อความ (Label): ถ้าที่ไม่พอให้ขึ้นบรรทัดใหม่แทน (setWrapText) และห้ามถูกบีบความสูง
 */
public final class UIStyle {

    public static final String FONT_NAME = "Monospaced";

    public static final String WOOD_LIGHT = "#F4E3B5";
    public static final String WOOD_MID = "#A0703C";
    public static final String WOOD_DARK = "#4A2F17";
    public static final String GOLD = "#FFD966";

    private UIStyle() {
        // ไม่ต้องสร้าง object ของคลาสนี้
    }

    public static Font font(double size) {
        return Font.font(FONT_NAME, FontWeight.BOLD, size);
    }

    // ---------------------------------
    // ปุ่ม
    // ---------------------------------

    /** สไตล์ปุ่มขนาดปกติ */
    private static String buttonStyle(String background) {
        return buttonStyle(background, 15, "8 18 8 18", 3, 4);
    }

    /**
     * สไตล์ปุ่มไม้
     *
     * @param fontSize    ขนาดตัวอักษร
     * @param padding     ระยะขอบใน (บน ขวา ล่าง ซ้าย)
     * @param borderWidth ความหนาขอบ
     * @param shadow      ความสูงเงาใต้ปุ่ม
     */
    private static String buttonStyle(String background, int fontSize, String padding,
                                      int borderWidth, int shadow) {
        return "-fx-background-color: " + background + ";"
                + "-fx-text-fill: " + WOOD_DARK + ";"
                + "-fx-font-family: '" + FONT_NAME + "';"
                + "-fx-font-weight: bold;"
                + "-fx-font-size: " + fontSize + "px;"
                + "-fx-background-radius: 6;"
                + "-fx-border-color: " + WOOD_DARK + ";"
                + "-fx-border-width: " + borderWidth + ";"
                + "-fx-border-radius: 6;"
                + "-fx-padding: " + padding + ";"
                + "-fx-cursor: hand;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 0, 0, 0, " + shadow + ");";
    }

    /** ใส่สไตล์ไม้ให้ปุ่ม พร้อมเอฟเฟกต์ขยายเมื่อเอาเมาส์ไปชี้ */
    public static void styleButton(Button button) {
        styleButton(button, WOOD_LIGHT, GOLD);
    }

    /** ปุ่มสีแดง ใช้เตือนก่อนทำสิ่งที่ย้อนกลับไม่ได้ (เช่น ขายปลาเรืองแสง) */
    public static void styleWarningButton(Button button) {
        styleButton(button, "#E8745F", "#FF9B85");
    }

    /** ใส่สไตล์ปุ่มด้วยสีพื้นที่กำหนด (ปกติ / ตอนเอาเมาส์ชี้) */
    private static void styleButton(Button button, String normalColor, String hoverColor) {
        applyButtonStyle(button, buttonStyle(normalColor), buttonStyle(hoverColor));
    }

    /** ใส่สไตล์ปกติ / ตอนเอาเมาส์ชี้ + เอฟเฟกต์ขยายและยุบตอนกด */
    private static void applyButtonStyle(Button button, String normal, String hover) {
        button.setStyle(normal);

        // ปุ่มห้ามถูกบีบจนข้อความเหลือ "..." (ถ้าแถวแคบ ของอื่นในแถวจะหดแทน)
        button.setMinWidth(Region.USE_PREF_SIZE);

        ScaleTransition grow = new ScaleTransition(Duration.millis(120), button);
        grow.setToX(1.06);
        grow.setToY(1.06);

        ScaleTransition shrink = new ScaleTransition(Duration.millis(120), button);
        shrink.setToX(1.0);
        shrink.setToY(1.0);

        button.setOnMouseEntered(event -> {
            button.setStyle(hover);
            shrink.stop();
            grow.playFromStart();
        });

        button.setOnMouseExited(event -> {
            button.setStyle(normal);
            grow.stop();
            shrink.playFromStart();
        });

        // กดแล้วปุ่มยุบลงเล็กน้อย
        button.setOnMousePressed(event -> {
            button.setTranslateY(3);
            SoundManager.play("click");
        });
        button.setOnMouseReleased(event -> button.setTranslateY(0));
    }

    public static Button createButton(String text) {
        Button button = new Button(text);
        styleButton(button);
        return button;
    }

    /** ปุ่ม CLOSE (ESC) ของหน้าต่างที่เปิดทับ กดแล้วเรียก onClose */
    public static Button createCloseButton(Runnable onClose) {
        Button button = createButton("CLOSE (ESC)");
        button.setFocusTraversable(false);   // ไม่แย่งโฟกัส ปุ่ม ESC จะได้ทำงาน
        button.setOnAction(event -> onClose.run());
        return button;
    }

    /** กด ESC ตอนหน้าต่างนี้เปิดอยู่ = ปิดหน้าต่าง (ใช้คู่กับ createCloseButton) */
    public static void closeOnEscape(Node panel, Runnable onClose) {
        panel.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                onClose.run();
                event.consume();
            }
        });
    }

    /** ปุ่มไม้ขนาดเล็ก (ตัวอักษรเล็ก ขอบบาง) ใช้ในแถบปุ่มวาร์ปที่ไม่อยากให้บังฉากเกม */
    public static Button createSmallButton(String text) {
        Button button = new Button(text);
        applyButtonStyle(button,
                buttonStyle(WOOD_LIGHT, 12, "4 10 4 10", 2, 2),
                buttonStyle(GOLD, 12, "4 10 4 10", 2, 2));
        return button;
    }

    /**
     * โหลดธีมสีจากไฟล์ game.css ให้ทั้งหน้าจอ
     * (สีของแถบเลื่อน หัวแท็บ และรายการ ComboBox ซึ่ง setStyle() เปลี่ยนไม่ได้)
     * เรียกครั้งเดียวตอนสร้าง Scene
     */
    public static void applyTheme(Scene scene) {
        String css = UIStyle.class.getResource("/game.css").toExternalForm();
        if (!scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(css);
        }
    }

    public static void styleComboBox(ComboBox<?> comboBox) {
        comboBox.setStyle(
                "-fx-background-color: " + WOOD_LIGHT + ";"
                        + "-fx-font-family: '" + FONT_NAME + "';"
                        + "-fx-font-weight: bold;"
                        + "-fx-border-color: " + WOOD_DARK + ";"
                        + "-fx-border-width: 2;"
                        + "-fx-border-radius: 4;"
                        + "-fx-background-radius: 4;"
        );

        // ชื่อเหยื่อในกล่องเลือกห้ามถูกตัด
        comboBox.setMinWidth(Region.USE_PREF_SIZE);
    }

    // ---------------------------------
    // ข้อความและกรอบ
    // ---------------------------------

    /**
     * ข้อความสีอ่อนบนพื้นเข้ม
     * ถ้ากว้างเกินที่ที่มี จะขึ้นบรรทัดใหม่ (ไม่ถูกตัดเป็น ...)
     */
    public static Label createLabel(String text, double size) {
        Label label = new Label(text);
        label.setFont(font(size));
        label.setTextFill(Color.web("#FFF4D6"));
        allowWrap(label);
        return label;
    }

    /**
     * ให้ข้อความขึ้นบรรทัดใหม่เมื่อที่ไม่พอ และห้าม layout บีบความสูงจนบรรทัดที่ 2 หาย
     * (ใช้กับ Label ที่สร้างเองด้วย new Label ได้ด้วย)
     */
    public static void allowWrap(Label label) {
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
    }

    /**
     * ข้อความชื่อบนการ์ด ถ้ายาวเกินความกว้างการ์ดจะขึ้นบรรทัดใหม่ (ไม่ถูกตัดเป็น ...)
     * เช่น "Giant Freshwater Stingray" บนการ์ดกว้าง 160
     *
     * @param maxWidth ความกว้างสูงสุดของข้อความ
     */
    public static Label createNameLabel(String text, double size, double maxWidth) {
        Label label = createLabel(text, size);
        label.setWrapText(true);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setAlignment(Pos.CENTER);
        label.setMaxWidth(maxWidth);

        // ไม่ให้ VBox บีบความสูงจนข้อความบรรทัดที่ 2 หาย (บทเรียนจาก QuestPanel)
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    /**
     * จัดข้อความทุกบรรทัดในการ์ดให้อยู่กลาง และขึ้นบรรทัดใหม่ภายในความกว้างการ์ด
     * (วนดูลูกทุกตัวของการ์ด ตัวไหนเป็น Label ก็ตั้งค่าให้)
     *
     * @param maxTextWidth ความกว้างข้อความสูงสุด = ความกว้างการ์ด - ขอบซ้ายขวา
     */
    public static void centerCardText(Pane card, double maxTextWidth) {
        for (Node child : card.getChildren()) {
            if (child instanceof Label) {
                Label label = (Label) child;
                label.setMaxWidth(maxTextWidth);
                label.setAlignment(Pos.CENTER);
                label.setTextAlignment(TextAlignment.CENTER);
            }
        }
    }

    /** กรอบไม้แบบป้ายในเกม ใช้กับหน้าต่างมินิเกมและผลการจับปลา */
    public static void stylePanel(Region region) {
        region.setStyle(
                "-fx-background-color: rgba(58, 38, 20, 0.92);"
                        + "-fx-background-radius: 10;"
                        + "-fx-border-color: " + WOOD_LIGHT + ";"
                        + "-fx-border-width: 3;"
                        + "-fx-border-radius: 10;"
                        + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 0, 0, 0, 6);"
        );
    }

    /** สไตล์แถบความคืบหน้าตามสีที่กำหนด */
    public static String progressBarStyle(String colorHex) {
        return "-fx-accent: " + colorHex + ";"
                + "-fx-control-inner-background: #2B1B0E;"
                + "-fx-background-color: " + WOOD_DARK + ";"
                + "-fx-background-radius: 4;"
                + "-fx-pref-height: 20px;";
    }

    // ---------------------------------
    // สีตามระดับความหายาก
    // ---------------------------------

    public static Color rarityColor(String rarity) {
        if (rarity.equals("Uncommon")) {
            return Color.web("#7BE07B");
        } else if (rarity.equals("Rare")) {
            return Color.web("#5EB8FF");
        } else if (rarity.equals("Epic")) {
            return Color.web("#C77DFF");
        } else if (rarity.equals("Legendary")) {
            return Color.web("#FFC93C");
        } else if (rarity.equals("Mythic")) {
            return Color.web("#FF5E7E");   // ปลาบอส: แดงชมพู
        } else if (rarity.equals("Junk")) {
            return Color.web("#A8B0A0");   // ขยะ: เทาอมเขียว
        } else if (rarity.equals("Treasure")) {
            return Color.web("#FFD34D");   // หีบสมบัติ: ทอง
        } else {
            return Color.web("#FFF4D6");   // Common
        }
    }
}
