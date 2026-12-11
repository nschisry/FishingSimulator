package screen;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import model.Recipe;
import system.CookingSystem;
import system.GrillingSystem;

import java.util.Random;
import java.util.function.Consumer;
import screen.art.FishArt;

/**
 * มินิเกมย่างปลา "พลิกปลา" (เปิดทับฉากเกมหลังกด COOK)
 *
 * ปลาบนไม้เปลี่ยนสี ดิบ → สุกเหลืองทอง → ไหม้ ตามเวลา
 * กด SPACE (หรือคลิก) ตอนเหลืองทองเพื่อพลิก แล้วทำอีกด้าน (รวม 2 ครั้ง)
 * แถบความร้อนด้านล่างบอกช่วงเวลา: เทา = ดิบ, เหลือง = สุกทอง, เหลืองสว่าง = พอดีเป๊ะ, แดง = ไหม้
 * อาหารหรูเข็มวิ่งเร็วกว่า, ด้านที่ 2 เร็วขึ้นอีก และช่วงสุกเลื่อนแบบสุ่มทุกด้าน
 * ย่างเสร็จเลือกได้: EAT NOW (SPACE) กินเลย หรือ KEEP (K) เก็บเข้ากระเป๋าไว้กินทีหลัง
 *
 * กติกา (ตัดสินผล/นับเวลา) อยู่ใน GrillingSystem คลาสนี้ทำแค่การวาดและรับปุ่ม
 */
public class GrillingMinigame extends VBox {

    private static final double CANVAS_W = 560;
    private static final double CANVAS_H = 300;

    // แถบความร้อน
    private static final double BAR_X = 100;
    private static final double BAR_Y = 262;
    private static final double BAR_W = 360;
    private static final double BAR_H = 16;

    // สีปลาตอนสุก
    private static final Color GOLDEN = Color.web("#E0A23A");
    private static final Color BURNT = Color.web("#2A1A10");

    private final Recipe recipe;
    private final String fishName;          // ปลาที่ย่าง (null = Seaweed Snack ย่างสาหร่าย)
    private final boolean canKeep;           // ถุงอาหารยังไม่เต็ม = เก็บได้
    private final Consumer<String> onEat;
    private final Consumer<String> onKeep;

    private final GrillingSystem grill;
    private final Canvas canvas;
    private final Label infoLabel;
    private final Button eatButton;
    private final Button keepButton;
    private final Button cancelButton;
    private AnimationTimer timer;

    private double time = 0;                // เวลารวม ใช้ทำไฟกะพริบ
    private double flipTimer = 0;           // > 0 = ปลากำลังลอยขึ้นตอนพลิก
    private String popupText = "";          // ข้อความผลของด้านล่าสุด เช่น "PERFECT!"
    private double popupTimer = 0;

    /**
     * @param recipe   อาหารที่กำลังทำ
     * @param fishName ชื่อปลาที่ใช้ (ใช้วาดรูป) หรือ null ถ้าไม่ใช้ปลา
     * @param canKeep  ถุงอาหารยังไม่เต็ม (false = ปุ่ม KEEP กดไม่ได้)
     * @param onEat    ย่างเสร็จแล้วกด EAT NOW (ส่งผล PERFECT / GOOD / BURNT)
     * @param onKeep   ย่างเสร็จแล้วกด KEEP (ส่งผลการย่าง)
     * @param onCancel เมื่อกดยกเลิกก่อนย่างเสร็จ (ไม่เสียวัตถุดิบ)
     */
    public GrillingMinigame(Recipe recipe, String fishName, boolean canKeep,
                            Consumer<String> onEat, Consumer<String> onKeep, Runnable onCancel) {
        super(10);
        this.recipe = recipe;
        this.fishName = fishName;
        this.canKeep = canKeep;
        this.onEat = onEat;
        this.onKeep = onKeep;

        // ความเร็วตามสูตร + สุ่มเลื่อนช่วงสุกทุกด้าน
        grill = new GrillingSystem(recipe.getGrillSpeed(), new Random());

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(16));
        setMaxSize(620, 480);
        setPrefSize(620, 480);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        Label title = UIStyle.createLabel(
                "GRILLING: " + recipe.getName().toUpperCase() + "  (heat x" + recipe.getGrillSpeed() + ")", 24);
        title.setTextFill(Color.web(UIStyle.GOLD));

        canvas = new Canvas(CANVAS_W, CANVAS_H);
        canvas.setOnMouseClicked(event -> flip());

        infoLabel = UIStyle.createLabel("Press SPACE (or click) when the fish turns golden!", 14);

        eatButton = UIStyle.createButton("EAT NOW");
        eatButton.setFocusTraversable(false);
        eatButton.setDisable(true);
        eatButton.setOnAction(event -> eat());

        keepButton = UIStyle.createButton(canKeep ? "KEEP (K)" : "BAG FULL");
        keepButton.setFocusTraversable(false);
        keepButton.setDisable(true);
        keepButton.setOnAction(event -> keep());

        cancelButton = UIStyle.createButton("CANCEL (ESC)");
        cancelButton.setFocusTraversable(false);
        cancelButton.setOnAction(event -> {
            timer.stop();
            onCancel.run();
        });

        HBox buttons = new HBox(14, eatButton, keepButton, cancelButton);
        buttons.setAlignment(Pos.CENTER);

        // SPACE = พลิก / กินเมื่อเสร็จแล้ว, K = เก็บ, ESC = ยกเลิก (ยกเลิกได้เฉพาะก่อนย่างเสร็จ)
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.SPACE) {
                if (grill.isFinished()) {
                    eat();
                } else {
                    flip();
                }
                event.consume();
            } else if (event.getCode() == KeyCode.K) {
                keep();
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE && !grill.isFinished()) {
                timer.stop();
                onCancel.run();
                event.consume();
            }
        });

        getChildren().addAll(title, canvas, infoLabel, buttons);

        // วนอัปเดตและวาดทุกเฟรม (แบบเดียวกับ FishingMinigame)
        timer = new AnimationTimer() {

            private long lastTime = 0;

            @Override
            public void handle(long now) {
                if (lastTime == 0) {
                    lastTime = now;
                    return;
                }
                double deltaTime = (now - lastTime) / 1_000_000_000.0;
                lastTime = now;

                update(deltaTime);
                draw();
            }
        };
        timer.start();
        draw();
    }

    // =================================
    // อัปเดต
    // =================================

    /** อัปเดตเวลาย่าง (เรียกทุกเฟรม) */
    private void update(double deltaTime) {
        time += deltaTime;
        flipTimer = Math.max(0, flipTimer - deltaTime);
        popupTimer = Math.max(0, popupTimer - deltaTime);

        // ปล่อยไว้นานเกินไป = ไหม้แล้วพลิกเอง
        if (grill.update(deltaTime)) {
            showSideResult(GrillingSystem.BURNT);
        }
    }

    /** ผู้เล่นกดพลิกปลา */
    private void flip() {
        String grade = grill.flip();
        if (grade != null) {
            showSideResult(grade);
        }
    }

    /** แสดงผลของด้านที่เพิ่งย่างเสร็จ แล้วเช็คว่าย่างครบ 2 ด้านหรือยัง */
    private void showSideResult(String grade) {
        flipTimer = 0.3;
        popupTimer = 1.2;

        if (grade.equals(GrillingSystem.PERFECT)) {
            popupText = "PERFECT!";
            SoundManager.play("coin");
        } else if (grade.equals(GrillingSystem.GOOD)) {
            popupText = "GOOD!";
            SoundManager.play("click");
        } else if (grade.equals(GrillingSystem.RAW)) {
            popupText = "TOO EARLY - RAW!";
            SoundManager.play("fail");
        } else {
            popupText = "BURNT!";
            SoundManager.play("fail");
        }

        if (grill.isFinished()) {
            finishGrilling();
        } else {
            infoLabel.setText("Side 1: " + grade + ". Now the other side!");
        }
    }

    /** ย่างครบ 2 ด้าน: บอกผลรวมและเวลาบัฟ แล้วรอกด EAT */
    private void finishGrilling() {
        String result = grill.getResult();
        int seconds = (int) CookingSystem.getBuffSeconds(recipe, result);

        String text = result.toUpperCase() + "!  Buff " + (seconds / 60) + ":"
                + String.format("%02d", seconds % 60) + "  -  EAT NOW (SPACE) or KEEP for later (K)";
        if (!canKeep) {
            text = result.toUpperCase() + "!  Buff " + (seconds / 60) + ":"
                    + String.format("%02d", seconds % 60) + "  -  Food bag is full, EAT NOW (SPACE)";
        }
        infoLabel.setText(text);

        if (result.equals(GrillingSystem.PERFECT)) {
            infoLabel.setTextFill(Color.web("#7BE07B"));
            SoundManager.play("catch");
        } else if (result.equals(GrillingSystem.BURNT)) {
            infoLabel.setTextFill(Color.web("#FF6B6B"));
        } else {
            infoLabel.setTextFill(Color.web(UIStyle.GOLD));
        }

        eatButton.setDisable(false);
        keepButton.setDisable(!canKeep);
        cancelButton.setDisable(true);
    }

    /** กินเลย */
    private void eat() {
        if (!grill.isFinished()) {
            return;
        }
        timer.stop();
        onEat.accept(grill.getResult());
    }

    /** เก็บเข้ากระเป๋าไว้กินทีหลัง (ถุงเต็ม = กดไม่ได้) */
    private void keep() {
        if (!grill.isFinished() || !canKeep) {
            return;
        }
        timer.stop();
        onKeep.accept(grill.getResult());
    }

    // =================================
    // วาด
    // =================================

    /** วาดทั้งฉาก (เรียกทุกเฟรม) */
    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // ฉากหลังกลางคืน + พื้นดิน
        gc.setFill(Color.web("#1B2235"));
        gc.fillRect(0, 0, CANVAS_W, CANVAS_H);
        gc.setFill(Color.web("#2F4A2A"));
        gc.fillRect(0, 200, CANVAS_W, CANVAS_H - 200);

        double centerX = CANVAS_W / 2;
        drawFire(gc, centerX, 205);
        drawStick(gc, centerX);
        drawFood(gc, centerX);
        drawSmoke(gc, centerX);
        drawSideDots(gc);
        drawHeatBar(gc);
        drawPopup(gc, centerX);
    }

    /** กองไฟใหญ่ (แบบเดียวกับ Campfire แต่ขยาย 3 เท่า) */
    private void drawFire(GraphicsContext gc, double x, double y) {
        // แสงไฟ
        gc.setFill(Color.rgb(255, 170, 80, 0.12));
        gc.fillOval(x - 170, y - 150, 340, 220);

        // หินและฟืน
        gc.setFill(Color.web("#8A8F96"));
        gc.fillRect(x - 60, y - 6, 24, 16);
        gc.fillRect(x - 20, y - 2, 24, 14);
        gc.fillRect(x + 22, y - 6, 24, 16);
        gc.setFill(Color.web("#6B4423"));
        gc.fillRect(x - 48, y - 18, 96, 12);
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(x - 34, y - 28, 68, 10);

        // เปลวไฟกะพริบ (sin)
        double flicker1 = Math.sin(time * 9) * 8;
        double flicker2 = Math.sin(time * 7 + 1) * 8;
        gc.setFill(Color.web("#E8562A"));
        gc.fillRect(x - 30, y - 72 + flicker1, 26, 46 - flicker1);
        gc.fillRect(x + 4, y - 78 + flicker2, 26, 52 - flicker2);
        gc.setFill(Color.web("#FFB238"));
        gc.fillRect(x - 20, y - 58 + flicker2, 16, 32 - flicker2);
        gc.fillRect(x + 6, y - 62 + flicker1, 16, 36 - flicker1);
        gc.setFill(Color.web("#FFF1A8"));
        gc.fillRect(x - 6, y - 46, 12, 14);
    }

    /** ไม้ค้ำ 2 ข้าง + ไม้เสียบ */
    private void drawStick(GraphicsContext gc, double x) {
        gc.setFill(Color.web("#5A3A1C"));
        gc.fillRect(x - 150, 110, 8, 100);
        gc.fillRect(x + 142, 110, 8, 100);
        gc.setFill(Color.web("#8E6234"));
        gc.fillRect(x - 160, 112, 320, 6);
    }

    /** ปลาบนไม้: รูปปลาจริง แล้วทับด้วยสีสุก/ไหม้ตามเวลา */
    private void drawFood(GraphicsContext gc, double x) {
        double pixel = 5;
        double width = FishArt.GRID_W * pixel;
        double height = FishArt.GRID_H * pixel;

        // ตอนพลิก ปลาลอยขึ้นนิดหนึ่ง
        double jump = Math.sin(flipTimer / 0.3 * Math.PI) * 18;
        double left = x - width / 2;
        double top = 115 - height / 2 - jump;

        // ย่างเสร็จแล้ว: ใช้สีตามผลรวม (ทอง / ไหม้) ไม่งั้นใช้สีตามเวลาที่ย่างด้านนี้
        Color cookColor;
        if (grill.isFinished()) {
            cookColor = getFinishedColor(grill.getResult());
        } else {
            // หักส่วนที่ช่วงเลื่อนออก สีจะตรงกับแถบความร้อน
            cookColor = getCookColor(grill.getSideTime() - grill.getZoneOffset());
        }

        if (fishName == null) {
            drawSeaweed(gc, x, 115 - jump, cookColor);
            return;
        }

        FishArt.draw(gc, fishName, left, top, pixel);
        FishArt.draw(gc, fishName, left, top, pixel, cookColor);

        // รอยย่าง: เริ่มเห็นเมื่อสุกทอง
        if (grill.getSideTime() - grill.getZoneOffset() >= GrillingSystem.GOLDEN_START || grill.getSide() > 0) {
            gc.setFill(Color.rgb(60, 30, 10, 0.55));
            for (int i = -1; i <= 1; i++) {
                gc.fillRect(x + i * 22 - 3, top + height * 0.35, 6, height * 0.3);
            }
        }
    }

    /** Seaweed Snack: สาหร่ายเป็นแผ่นม้วนบนไม้ */
    private void drawSeaweed(GraphicsContext gc, double x, double y, Color cookColor) {
        for (int i = 0; i < 5; i++) {
            double sx = x - 70 + i * 30;
            double wave = Math.sin(i * 1.7) * 6;
            gc.setFill(Color.web("#2E7D3A"));
            gc.fillRect(sx, y - 30 + wave, 22, 60);
            gc.setFill(Color.web("#5BBF5F"));
            gc.fillRect(sx + 4, y - 26 + wave, 6, 52);
            gc.setFill(cookColor);
            gc.fillRect(sx, y - 30 + wave, 22, 60);
        }
    }

    /**
     * สีที่ทับรูปปลาตามเวลาที่ย่างด้านนี้
     * ดิบ: ใสเกือบหมด → เหลืองทองชัดขึ้นเรื่อย ๆ → เลยช่วงทอง ค่อย ๆ ดำไหม้
     */
    private Color getCookColor(double sideTime) {
        if (sideTime < GrillingSystem.GOLDEN_START) {
            double ratio = sideTime / GrillingSystem.GOLDEN_START;
            return Color.color(GOLDEN.getRed(), GOLDEN.getGreen(), GOLDEN.getBlue(), 0.55 * ratio);
        } else if (sideTime <= GrillingSystem.GOLDEN_END) {
            return Color.color(GOLDEN.getRed(), GOLDEN.getGreen(), GOLDEN.getBlue(), 0.6);
        }

        double ratio = (sideTime - GrillingSystem.GOLDEN_END)
                / (GrillingSystem.BURN_LIMIT - GrillingSystem.GOLDEN_END);
        ratio = Math.min(1.0, ratio);
        Color mixed = GOLDEN.interpolate(BURNT, ratio);
        return Color.color(mixed.getRed(), mixed.getGreen(), mixed.getBlue(), 0.6 + 0.3 * ratio);
    }

    /** สีปลาหลังย่างเสร็จ: ไหม้ = น้ำตาลดำ, นอกนั้น = เหลืองทอง */
    private Color getFinishedColor(String result) {
        if (result.equals(GrillingSystem.BURNT)) {
            Color mixed = GOLDEN.interpolate(BURNT, 0.7);
            return Color.color(mixed.getRed(), mixed.getGreen(), mixed.getBlue(), 0.8);
        }
        return Color.color(GOLDEN.getRed(), GOLDEN.getGreen(), GOLDEN.getBlue(), 0.6);
    }

    /** ควันลอยขึ้นตอนเริ่มไหม้ */
    private void drawSmoke(GraphicsContext gc, double x) {
        if (grill.isFinished() || grill.getSideTime() - grill.getZoneOffset() <= GrillingSystem.GOLDEN_END) {
            return;
        }

        for (int i = 0; i < 6; i++) {
            double phase = (time * 0.6 + i / 6.0) % 1.0;
            double sx = x - 60 + i * 24 + Math.sin(time * 2 + i) * 8;
            double sy = 90 - phase * 80;
            double size = 10 + phase * 16;
            gc.setFill(Color.rgb(90, 90, 90, 0.5 * (1 - phase)));
            gc.fillOval(sx - size / 2, sy - size / 2, size, size);
        }
    }

    /** จุด 2 จุดมุมซ้ายบน บอกผลของแต่ละด้าน */
    private void drawSideDots(GraphicsContext gc) {
        gc.setFont(Font.font(UIStyle.FONT_NAME, FontWeight.BOLD, 14));
        gc.setTextAlign(TextAlignment.LEFT);

        for (int i = 0; i < GrillingSystem.SIDE_COUNT; i++) {
            String result = grill.getSideResult(i);
            double y = 28 + i * 24;

            boolean current = !grill.isFinished() && grill.getSide() == i;
            gc.setFill(current ? Color.web(UIStyle.GOLD) : Color.web("#D8C9A3"));

            String text = "Side " + (i + 1) + ": ";
            if (result != null) {
                text += result;
            } else if (current) {
                text += "grilling...";
            } else {
                text += "-";
            }
            gc.fillText(text, 16, y);
        }
    }

    /**
     * แถบความร้อน: ช่วงดิบ / ทอง / พอดี / ไหม้ + เข็มบอกเวลาตอนนี้
     * ช่วงต่าง ๆ เลื่อนไปตาม zoneOffset ของด้านนี้ (สุ่มใหม่ทุกด้าน)
     */
    private void drawHeatBar(GraphicsContext gc) {
        // ความยาวแถบเผื่อช่วงที่เลื่อนไปมากที่สุด
        double maxTime = GrillingSystem.BURN_LIMIT + GrillingSystem.MAX_ZONE_SHIFT;
        double scale = BAR_W / maxTime;
        double offset = grill.getZoneOffset();

        double goldenStart = BAR_X + (GrillingSystem.GOLDEN_START + offset) * scale;
        double perfectStart = BAR_X + (GrillingSystem.PERFECT_START + offset) * scale;
        double perfectEnd = BAR_X + (GrillingSystem.PERFECT_END + offset) * scale;
        double goldenEnd = BAR_X + (GrillingSystem.GOLDEN_END + offset) * scale;
        double burnEnd = BAR_X + grill.getBurnLimit() * scale;

        gc.setFill(Color.web("#3A2614"));
        gc.fillRect(BAR_X - 3, BAR_Y - 3, BAR_W + 6, BAR_H + 6);

        // ดิบ
        gc.setFill(Color.web("#8A8F96"));
        gc.fillRect(BAR_X, BAR_Y, goldenStart - BAR_X, BAR_H);
        // สุกทอง
        gc.setFill(Color.web("#C9962B"));
        gc.fillRect(goldenStart, BAR_Y, goldenEnd - goldenStart, BAR_H);
        // พอดีเป๊ะ
        gc.setFill(Color.web("#FFE680"));
        gc.fillRect(perfectStart, BAR_Y, perfectEnd - perfectStart, BAR_H);
        // ไหม้
        gc.setFill(Color.web("#B83A2A"));
        gc.fillRect(goldenEnd, BAR_Y, burnEnd - goldenEnd, BAR_H);

        // เข็มเวลา (ย่างเสร็จแล้วไม่แสดง)
        if (!grill.isFinished()) {
            double markerX = BAR_X + grill.getSideTime() * scale;
            gc.setFill(Color.WHITE);
            gc.fillRect(markerX - 2, BAR_Y - 8, 4, BAR_H + 16);
        }

        gc.setFont(Font.font(UIStyle.FONT_NAME, FontWeight.BOLD, 11));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.web("#D8C9A3"));
        gc.fillText("RAW", (BAR_X + goldenStart) / 2, BAR_Y - 6);
        gc.fillText("GOLDEN", (perfectStart + perfectEnd) / 2, BAR_Y - 6);
        gc.fillText("BURNT", (goldenEnd + burnEnd) / 2, BAR_Y - 6);
    }

    /** ข้อความผลลอยขึ้นเหนือปลา เช่น "PERFECT!" */
    private void drawPopup(GraphicsContext gc, double x) {
        if (popupTimer <= 0) {
            return;
        }

        double alpha = Math.min(1.0, popupTimer / 0.4);
        double y = 50 - (1.2 - popupTimer) * 20;

        Color color = Color.web("#FF6B6B");
        if (popupText.startsWith("PERFECT")) {
            color = Color.web("#FFE680");
        } else if (popupText.startsWith("GOOD")) {
            color = Color.web("#7BE07B");
        }

        gc.setFont(Font.font(UIStyle.FONT_NAME, FontWeight.BOLD, 26));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.rgb(0, 0, 0, 0.6 * alpha));
        gc.fillText(popupText, x + 2, y + 2);
        gc.setFill(Color.color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        gc.fillText(popupText, x, y);
    }
}
