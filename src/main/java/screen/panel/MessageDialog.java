package screen.panel;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import screen.UIStyle;

/**
 * กล่องข้อความแบบเดียวกับธีมเกม (ใช้แทน Alert สีขาวของ JavaFX)
 *
 * วางทับหน้าจอเดิม พื้นหลังมืดลง และมีกรอบไม้อยู่ตรงกลาง
 * ใช้ได้ 3 แบบ
 * - ถามยืนยัน: มีปุ่มตกลงและยกเลิก
 * - แจ้งเตือน: มีปุ่มตกลงอย่างเดียว (ส่ง cancelText เป็น null)
 * - เลือก 2 ทาง: มี 2 ปุ่มตัวเลือก + ปุ่มยกเลิก (เช่น กองไฟ REST / COOK / CANCEL)
 */
public class MessageDialog extends StackPane {

    // สิ่งที่ทำทุกครั้งที่กล่องปิด ไม่ว่าจะกดปุ่มไหนหรือ ESC (null = ไม่มี)
    private Runnable onClosed;

    /**
     * @param title       หัวข้อ
     * @param message     ข้อความ
     * @param confirmText ข้อความบนปุ่มตกลง
     * @param cancelText  ข้อความบนปุ่มยกเลิก (null = ไม่มีปุ่มยกเลิก)
     * @param onConfirm   สิ่งที่ทำเมื่อกดตกลง (null ได้)
     */
    public MessageDialog(String title, String message,
                         String confirmText, String cancelText,
                         Runnable onConfirm) {

        HBox buttons = new HBox(14, createActionButton(confirmText, onConfirm));
        buttons.setAlignment(Pos.CENTER);

        if (cancelText != null) {
            buttons.getChildren().add(createActionButton(cancelText, null));
        }

        build(title, message, buttons);
    }

    /**
     * กล่องเลือก 2 ทาง + ปุ่มยกเลิก
     *
     * @param title      หัวข้อ
     * @param message    ข้อความ
     * @param firstText  ข้อความบนปุ่มตัวเลือกที่ 1
     * @param onFirst    สิ่งที่ทำเมื่อกดปุ่มที่ 1
     * @param secondText ข้อความบนปุ่มตัวเลือกที่ 2
     * @param onSecond   สิ่งที่ทำเมื่อกดปุ่มที่ 2
     * @param cancelText ข้อความบนปุ่มยกเลิก
     */
    public MessageDialog(String title, String message,
                         String firstText, Runnable onFirst,
                         String secondText, Runnable onSecond,
                         String cancelText) {
        HBox buttons = new HBox(14,
                createActionButton(firstText, onFirst),
                createActionButton(secondText, onSecond),
                createActionButton(cancelText, null));
        buttons.setAlignment(Pos.CENTER);

        build(title, message, buttons);
    }

    /** ปุ่ม 1 ปุ่ม: กดแล้วปิดกล่อง แล้วทำสิ่งที่กำหนด (null = แค่ปิด) */
    private Button createActionButton(String text, Runnable action) {
        Button button = UIStyle.createButton(text);
        button.setFocusTraversable(false);
        button.setOnAction(event -> {
            close();
            if (action != null) {
                action.run();
            }
        });
        return button;
    }

    /** สร้างหน้าตากล่อง: หัวข้อ ข้อความ และแถวปุ่ม */
    private void build(String title, String message, HBox buttons) {
        // พื้นหลังมืดลง และกันไม่ให้คลิกโดนของข้างหลัง
        setStyle("-fx-background-color: rgba(0, 0, 0, 0.55);");
        setFocusTraversable(true);

        Label titleLabel = UIStyle.createLabel(title, 24);
        titleLabel.setTextFill(Color.web(UIStyle.GOLD));

        Label messageLabel = UIStyle.createLabel(message, 15);
        messageLabel.setWrapText(true);
        messageLabel.setTextAlignment(TextAlignment.CENTER);
        messageLabel.setAlignment(Pos.CENTER);

        VBox box = new VBox(16, titleLabel, messageLabel, buttons);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(24, 32, 24, 32));
        box.setMaxSize(440, VBox.USE_PREF_SIZE);
        UIStyle.stylePanel(box);

        getChildren().add(box);

        // ESC = ปิด
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                close();
                event.consume();
            }
        });
    }

    /** แสดงกล่องข้อความทับหน้าจอ */
    public void show(StackPane parent) {
        parent.getChildren().add(this);
        requestFocus();
    }

    /** กำหนดสิ่งที่ทำทุกครั้งที่กล่องปิด (เช่น คืนการควบคุมให้ฉากเกม) */
    public void setOnClosed(Runnable onClosed) {
        this.onClosed = onClosed;
    }

    private void close() {
        if (getParent() instanceof StackPane) {
            ((StackPane) getParent()).getChildren().remove(this);
        }
        if (onClosed != null) {
            onClosed.run();
        }
    }
}
