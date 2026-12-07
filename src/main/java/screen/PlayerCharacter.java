package screen;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * ตัวละครผู้เล่นบนแผนที่
 *
 * ดูแล 3 เรื่อง
 * 1. ตำแหน่งและทิศที่หัน
 * 2. คำนวณว่า "อยากเดินไปตรงไหน" จากปุ่มที่กด (ส่วน FishingWorld เป็นคนตัดสินว่าเดินได้ไหม)
 * 3. วาดตัวละครแบบ Pixel Art พร้อมท่าเดิน 4 เฟรม และท่าชูปลาโชว์
 */
public class PlayerCharacter {

    private static final double SPEED = 160;

    // ตำแหน่งในโลก: เริ่มเกมยืนหน้ากองไฟกลางหมู่บ้าน (กองไฟอยู่ที่ 1260, 530)
    private double x = 1260;
    private double y = 610;
    private String direction = "DOWN";

    private boolean moving = false;
    private double walkTime = 0;

    // ท่าชูปลาโชว์ (null = ไม่ได้ชูอยู่)
    private String shownFish = null;
    private double showTimeLeft = 0;
    private boolean shownShiny = false;   // ปลาที่ชูเป็นตัวเรืองแสงไหม

    // =================================
    // ตำแหน่งและทิศ
    // =================================

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** ตำแหน่งเท้า (ใช้ตรวจการชนและเรียงลำดับการวาด) */
    public double getFeetY() {
        return y + 12;
    }

    public String getDirection() {
        return direction;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** หันหน้าขึ้น (เช่น วาร์ปมายืนหน้าร้าน) */
    public void faceUp() {
        direction = "UP";
    }

    /** หยุดเดิน (เช่น ตอนกำลังตกปลา) */
    public void stand() {
        moving = false;
        walkTime = 0;
    }

    // =================================
    // ท่าชูปลาโชว์
    // =================================

    /** ชูปลาขึ้นเหนือหัว หันหน้าเข้าจอ ค้างไว้ตามเวลาที่กำหนด */
    public void showFish(String fishName, double seconds) {
        showFish(fishName, seconds, false);
    }

    /**
     * ชูปลา โดยระบุว่าเป็นตัวเรืองแสงไหม (ตัวเรืองแสงมีประกายกะพริบรอบปลา)
     */
    public void showFish(String fishName, double seconds, boolean shiny) {
        shownFish = fishName;
        shownShiny = shiny;
        showTimeLeft = seconds;
        direction = "DOWN";
        stand();
    }

    public boolean isShowingFish() {
        return shownFish != null;
    }

    public void stopShowingFish() {
        shownFish = null;
        showTimeLeft = 0;
        shownShiny = false;
    }

    /** นับเวลาท่าชูปลา หมดเวลาแล้วกลับท่าปกติ */
    public void updateShow(double deltaTime) {
        if (shownFish == null) {
            return;
        }

        showTimeLeft -= deltaTime;
        if (showTimeLeft <= 0) {
            stopShowingFish();
        }
    }

    /**
     * คำนวณตำแหน่งที่อยากเดินไป จากปุ่มที่กดอยู่
     * และเปลี่ยนทิศที่หันตามปุ่มล่าสุด
     *
     * @return ตำแหน่งใหม่ {x, y} ที่ยังไม่ได้ตรวจการชน
     */
    public double[] getNextPosition(double deltaTime,
                                    boolean up, boolean down,
                                    boolean left, boolean right) {
        double moveX = 0;
        double moveY = 0;

        if (up) {
            moveY--;
            direction = "UP";
        }
        if (down) {
            moveY++;
            direction = "DOWN";
        }
        if (left) {
            moveX--;
            direction = "LEFT";
        }
        if (right) {
            moveX++;
            direction = "RIGHT";
        }

        double length = Math.sqrt(moveX * moveX + moveY * moveY);
        moving = length > 0;

        if (moving) {
            // เริ่มเดิน = เลิกชูปลา
            stopShowingFish();

            // เดินแนวทแยงไม่ให้เร็วกว่าเดินตรง
            moveX /= length;
            moveY /= length;
            walkTime += deltaTime;
        } else {
            walkTime = 0;
        }

        return new double[]{
                x + moveX * SPEED * deltaTime,
                y + moveY * SPEED * deltaTime
        };
    }

    /** มือที่ถือเบ็ด ขึ้นกับทิศที่หัน */
    public double[] getHandPosition() {
        if (direction.equals("UP")) {
            return new double[]{x - 10, y - 2};
        } else if (direction.equals("LEFT")) {
            return new double[]{x - 6, y + 1};
        } else if (direction.equals("RIGHT")) {
            return new double[]{x + 6, y + 1};
        } else {
            return new double[]{x + 10, y + 2};
        }
    }

    // =================================
    // วาดตัวละคร
    // =================================

    /** ตัวละครแบบ Pixel Art มีแอนิเมชันเดิน 4 เฟรม */
    public void draw(GraphicsContext gc, double time) {
        int frame = moving ? (int) (walkTime * 8) % 4 : 0;
        double step = (frame == 1) ? 2 : (frame == 3) ? -2 : 0;

        // เดินแล้วตัวเด้งขึ้นลง / ยืนนิ่งแล้วหายใจเบา ๆ
        double bob = moving
                ? (frame % 2 == 1 ? -1 : 0)
                : (Math.sin(time * 2.5) > 0.6 ? -1 : 0);

        double px = Math.round(x);
        double py = Math.round(y + bob);

        boolean facingSide = direction.equals("LEFT") || direction.equals("RIGHT");

        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.22));
        gc.fillOval(x - 13, y + 10, 26, 8);

        drawLegs(gc, px, py, step, facingSide);

        if (shownFish != null) {
            drawShowingFish(gc, px, py);
            return;
        }

        drawBody(gc, px, py, moving ? step : 0, facingSide);
        drawHead(gc, px, py);
    }

    /** ท่าชูปลา: แขนสองข้างยกขึ้น ถือปลาไว้เหนือหัว */
    private void drawShowingFish(GraphicsContext gc, double px, double py) {
        // เสื้อ
        gc.setFill(Color.web("#3978C6"));
        gc.fillRect(px - 11, py - 7, 22, 15);
        gc.setFill(Color.web("#2D5E9E"));
        gc.fillRect(px - 11, py + 5, 22, 3);

        drawHead(gc, px, py);

        // แขนยกขึ้นข้างหัว
        gc.setFill(Color.web("#3978C6"));
        gc.fillRect(px - 15, py - 30, 4, 24);
        gc.fillRect(px + 11, py - 30, 4, 24);

        // มือ
        gc.setFill(Color.web("#F0BD91"));
        gc.fillRect(px - 15, py - 34, 4, 4);
        gc.fillRect(px + 11, py - 34, 4, 4);

        // ปลาเหนือหัว (ขยับขึ้นลงเล็กน้อยเหมือนกำลังอวด)
        double lift = (showTimeLeft * 4) % 2 < 1 ? 0 : -2;
        if (ItemArt.hasIcon(shownFish)) {
            // ของแปลก (ขยะ/หีบสมบัติ): วาดไอคอน 16 ช่อง × 2 = 32 px ไว้กลางระหว่างมือสองข้าง
            ItemArt.draw(gc, shownFish, px - 16, py - 64 + lift, 2);
        } else {
            FishArt.draw(gc, shownFish, px - 33, py - 54 + lift, 1.5);
        }

        // ปลาเรืองแสง: ประกายกะพริบรอบตัวปลา (กรอบรูปปลา 44 x 20 ช่อง × 1.5)
        if (shownShiny) {
            SparkleArt.drawSparkles(gc, px - 33, py - 54 + lift, 66, 30,
                    4, showTimeLeft, SparkleArt.SHINY_COLOR);
        }

        // ปลาไหลไฟฟ้า: สายฟ้ากะพริบรอบตัวปลาที่ชู
        if (SparkleArt.isElectric(shownFish)) {
            SparkleArt.drawLightning(gc, px - 33, py - 54 + lift, 66, 30, showTimeLeft);
        }
    }

    private void drawLegs(GraphicsContext gc, double px, double py,
                          double step, boolean facingSide) {
        Color pants = Color.web("#49352D");
        Color shoes = Color.web("#2B1D17");

        if (!facingSide) {
            gc.setFill(pants);
            gc.fillRect(px - 8, py + 4, 6, 9 + step);
            gc.fillRect(px + 2, py + 4, 6, 9 - step);

            gc.setFill(shoes);
            gc.fillRect(px - 8, py + 12 + step, 6, 3);
            gc.fillRect(px + 2, py + 12 - step, 6, 3);
        } else {
            double toe = direction.equals("LEFT") ? -2 : 2;

            gc.setFill(pants);
            gc.fillRect(px - 5 + step, py + 4, 6, 9);
            gc.fillRect(px - 1 - step, py + 4, 6, 9);

            gc.setFill(shoes);
            gc.fillRect(px - 5 + step + toe, py + 12, 6, 3);
            gc.fillRect(px - 1 - step + toe, py + 12, 6, 3);
        }
    }

    private void drawBody(GraphicsContext gc, double px, double py,
                          double arm, boolean facingSide) {
        // เสื้อ
        gc.setFill(Color.web("#3978C6"));
        gc.fillRect(px - 11, py - 7, 22, 15);

        gc.setFill(Color.web("#2D5E9E"));
        gc.fillRect(px - 11, py + 5, 22, 3);

        // แขนแกว่งตอนเดิน
        Color skin = Color.web("#F0BD91");

        if (!facingSide) {
            gc.setFill(Color.web("#3978C6"));
            gc.fillRect(px - 15, py - 6 + arm, 4, 9);
            gc.fillRect(px + 11, py - 6 - arm, 4, 9);

            gc.setFill(skin);
            gc.fillRect(px - 15, py + 3 + arm, 4, 3);
            gc.fillRect(px + 11, py + 3 - arm, 4, 3);
        } else {
            gc.setFill(Color.web("#2D5E9E"));
            gc.fillRect(px - 2 + arm, py - 5, 5, 9);
            gc.setFill(skin);
            gc.fillRect(px - 2 + arm, py + 4, 5, 3);
        }
    }

    private void drawHead(GraphicsContext gc, double px, double py) {
        // หัว
        gc.setFill(Color.web("#F0BD91"));
        gc.fillRect(px - 8, py - 21, 16, 15);

        // ผม
        gc.setFill(Color.web("#50372A"));
        gc.fillRect(px - 9, py - 22, 18, 4);

        // หมวกฟาง
        gc.setFill(Color.web("#E2C275"));
        gc.fillRect(px - 13, py - 24, 26, 4);
        gc.fillRect(px - 8, py - 31, 16, 8);

        gc.setFill(Color.web("#C9A85A"));
        gc.fillRect(px - 13, py - 21, 26, 1);

        gc.setFill(Color.web("#C0392B"));
        gc.fillRect(px - 8, py - 26, 16, 2);

        // หน้า (ตามทิศที่หัน)
        gc.setFill(Color.BLACK);

        switch (direction) {
            case "DOWN" -> {
                gc.fillRect(px - 5, py - 15, 3, 3);
                gc.fillRect(px + 2, py - 15, 3, 3);

                gc.setFill(Color.web("#F28B82"));
                gc.fillRect(px - 7, py - 11, 2, 2);
                gc.fillRect(px + 5, py - 11, 2, 2);
            }
            case "UP" -> {
                gc.setFill(Color.web("#50372A"));
                gc.fillRect(px - 8, py - 20, 16, 11);
            }
            case "LEFT" -> {
                gc.fillRect(px - 7, py - 15, 3, 3);

                gc.setFill(Color.web("#50372A"));
                gc.fillRect(px + 3, py - 20, 5, 9);
            }
            case "RIGHT" -> {
                gc.fillRect(px + 4, py - 15, 3, 3);

                gc.setFill(Color.web("#50372A"));
                gc.fillRect(px - 8, py - 20, 5, 9);
            }
        }
    }
}
