package screen.background;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import model.map.GameMap;

import java.util.ArrayList;

/**
 * คลาสแม่ของฉากหลังทุกแผนที่ วาดแบบ Pixel Art ด้วยโค้ด (ไม่ใช้ไฟล์รูป)
 *
 * แบ่งเป็น 3 ชั้น
 * 1. drawGround()  พื้นดิน น้ำ ท่าเรือ (อยู่ใต้ทุกอย่าง)
 * 2. drawObjects() ต้นไม้และก้อนหิน (เรียงตามความลึกกับตัวละคร)
 * 3. drawSky()     เงาเมฆที่ลอยผ่าน (อยู่บนสุด)
 *
 * ส่วนที่ทุกแผนที่เหมือนกันอยู่ในคลาสนี้: น้ำ เงาปลา ท่าเรือ ฟองคลื่น หิน เมฆ
 * ส่วนที่ต่างกันเป็นเมธอด abstract ให้คลาสลูก override (polymorphism)
 * - drawLand()              พื้นดิน (แม่น้ำ = หญ้า + หาดแคบ, ทะเล = หาดทรายกว้าง)
 * - drawWaterDecorations()  ของบนน้ำ (แม่น้ำ = ใบบัว, ทะเล = ทุ่นลอย)
 * - drawShoreDecorations()  ของริมน้ำ (แม่น้ำ = ต้นกก, ทะเล = คลื่นซัดหาด)
 * - drawTree()              ต้นไม้ (แม่น้ำ = ต้นไม้ใบกลม, ทะเล = ต้นมะพร้าว)
 * และ getWaterColor() ที่ทะเล override ให้น้ำเป็นสีฟ้าอมเขียว
 *
 * ตำแหน่งผิวน้ำ / ท่าเรือ อ่านจาก GameMap ทุกอย่างวาดในพิกัดโลก
 * แล้ว FishingWorld เลื่อนภาพด้วยกล้อง (gc.translate)
 */
public abstract class WorldBackground {

    protected static final int TILE = 32;

    protected final GameMap map;

    // ขนาดโลก (ย่อชื่อให้อ่านง่าย)
    protected final double width;
    protected final double height;

    // ข้อมูลตกแต่งที่ทุกแผนที่มี เก็บเป็น {x, y, ขนาด}
    protected final ArrayList<double[]> trees = new ArrayList<>();
    protected final ArrayList<double[]> rocks = new ArrayList<>();

    // ส่วนของโลกที่จออยู่ตอนนี้ (วาดเฉพาะของที่อยู่ในจอ เพื่อไม่ให้ช้า)
    protected double viewX = 0;
    protected double viewY = 0;
    protected double viewWidth;
    protected double viewHeight;

    /**
     * @param map แผนที่ที่จะวาด (ใช้ตำแหน่งผิวน้ำและท่าเรือ)
     */
    public WorldBackground(GameMap map) {
        this.map = map;
        this.width = map.getWorldWidth();
        this.height = map.getWorldHeight();
        this.viewWidth = width;
        this.viewHeight = height;
    }

    // =================================
    // ส่วนที่แต่ละแผนที่วาดเอง (คลาสลูก override)
    // =================================

    /** พื้นดินทั้งหมดเหนือผิวน้ำ */
    protected abstract void drawLand(GraphicsContext gc, double time);

    /** ของที่ลอยอยู่บนน้ำ */
    protected abstract void drawWaterDecorations(GraphicsContext gc, double time);

    /** ของริมน้ำ (วาดทับฟองคลื่น) */
    protected abstract void drawShoreDecorations(GraphicsContext gc, double time);

    /** ต้นไม้ 1 ต้น (โคนต้นอยู่ที่ x, baseY ขนาด s เท่า) */
    protected abstract void drawTree(GraphicsContext gc, double x, double baseY, double s, double time);

    /**
     * สีน้ำแต่ละชั้น จากตื้นไปลึก (ค่าเริ่มต้นเป็นสีแม่น้ำ แผนที่อื่น override ได้)
     *
     * @param layer 0 = ตื้นสุด ... 4 = ลึกสุด, 5 = สีลายคลื่น
     */
    protected Color getWaterColor(int layer) {
        if (layer == 0) {
            return Color.web("#4FB3D9");
        } else if (layer == 1) {
            return Color.web("#3FA4CF");
        } else if (layer == 2) {
            return Color.web("#3393C2");
        } else if (layer == 3) {
            return Color.web("#2A82B3");
        } else if (layer == 4) {
            return Color.web("#2373A3");
        }
        return Color.rgb(140, 215, 240, 0.8);
    }

    // ---------------------------------
    // ตำแหน่งสำคัญที่ FishingWorld ใช้ (อ่านจากแผนที่)
    // ---------------------------------

    public double getWaterY() {
        return map.getWaterY();
    }

    public double getDockLeft() {
        return map.getDockLeft();
    }

    public double getDockRight() {
        return map.getDockRight();
    }

    public double getDockEnd() {
        return map.getDockEnd();
    }

    /**
     * บอกว่าตอนนี้จอเห็นส่วนไหนของโลก (เรียกทุกเฟรมก่อนวาด)
     *
     * @param x      มุมซ้ายบนของจอในโลก แกน x (ค่าจากกล้อง)
     * @param y      มุมซ้ายบนของจอในโลก แกน y
     * @param width  ความกว้างจอ
     * @param height ความสูงจอ
     */
    public void setView(double x, double y, double width, double height) {
        viewX = x;
        viewY = y;
        viewWidth = width;
        viewHeight = height;
    }

    /** จุดนี้อยู่ในจอไหม (เผื่อขอบไว้ margin พิกเซล สำหรับของที่ใหญ่กว่าจุด) */
    protected boolean isVisible(double x, double y, double margin) {
        return x > viewX - margin && x < viewX + viewWidth + margin
                && y > viewY - margin && y < viewY + viewHeight + margin;
    }

    /** มีต้นไม้อยู่ใกล้ตำแหน่งนี้ในระยะ distance แล้วหรือยัง */
    protected boolean isNearTree(double x, double y, double distance) {
        for (double[] tree : trees) {
            double dx = tree[0] - x;
            double dy = tree[1] - y;
            if (Math.sqrt(dx * dx + dy * dy) < distance) {
                return true;
            }
        }
        return false;
    }

    // =================================
    // ชั้นที่ 1: พื้น (ลำดับการวาดเหมือนกันทุกแผนที่)
    // =================================

    public void drawGround(GraphicsContext gc, double time) {
        double waterY = getWaterY();

        drawLand(gc, time);
        drawWater(gc, waterY, time);
        drawFishShadows(gc, waterY, time);
        drawWaterDecorations(gc, time);
        drawDock(gc, waterY);
        drawShoreFoam(gc, waterY, time);
        drawShoreDecorations(gc, time);
    }

    private void drawWater(GraphicsContext gc, double waterY, double time) {
        double waterHeight = height - waterY;
        double deepY = waterY + map.getShoreWaterDepth();

        // น้ำตื้น -> น้ำริมฝั่ง -> น้ำลึก (สีเข้มขึ้นตามความลึก)
        gc.setFill(getWaterColor(0));
        gc.fillRect(0, waterY, width, waterHeight);

        gc.setFill(getWaterColor(1));
        gc.fillRect(0, waterY + 30, width, waterHeight - 30);

        gc.setFill(getWaterColor(2));
        gc.fillRect(0, deepY - 60, width, height - deepY + 60);

        // น้ำลึก (เหวี่ยงถึงได้จากท่าเรือเท่านั้น)
        gc.setFill(getWaterColor(3));
        gc.fillRect(0, deepY, width, height - deepY);

        gc.setFill(getWaterColor(4));
        gc.fillRect(0, deepY + 180, width, height - deepY - 180);

        // ลายคลื่นที่เลื่อนไปมา แถวคู่ไปขวา แถวคี่ไปซ้าย (วาดเฉพาะส่วนที่อยู่ในจอ)
        gc.setFill(getWaterColor(5));
        int row = 0;
        for (double y = waterY + 18; y < height; y += 26) {
            if (y > viewY - 10 && y < viewY + viewHeight + 10) {
                double direction = (row % 2 == 0) ? 1 : -1;
                double offset = ((time * 18 * direction) % 90 + 90) % 90;
                double shift = (row * 37) % 90;

                // ลายซ้ำทุก 90 พิกเซล จึงเริ่มวาดจากช่องแรกที่อยู่ซ้ายของจอได้เลย
                double startX = Math.floor(viewX / 90) * 90 - 180;
                for (double x = startX; x < viewX + viewWidth + 90; x += 90) {
                    gc.fillRect(x + offset + shift, y, 20, 3);
                    gc.fillRect(x + offset + shift + 4, y - 3, 12, 3);
                }
            }
            row++;
        }

        // ประกายแสงบนน้ำ กระพริบสลับกัน
        gc.setFill(Color.WHITE);
        for (int i = 0; i < 180; i++) {
            double sx = (i * 137.5) % width;
            double sy = waterY + 15 + (i * 71.3) % (waterHeight - 25);
            if (isVisible(sx, sy, 5) && Math.sin(time * 2.5 + i * 1.7) > 0.75) {
                gc.fillRect(sx, sy, 3, 3);
            }
        }
    }

    /** เงาปลาที่ว่ายไปมาใต้น้ำ เพื่อให้ฉากดูมีชีวิต */
    private void drawFishShadows(GraphicsContext gc, double waterY, double time) {
        gc.setFill(Color.rgb(20, 60, 90, 0.22));
        for (int i = 0; i < 12; i++) {
            double phase = time * 0.35 + i * 2.1;
            double x = width * (0.04 + 0.08 * i) + Math.sin(phase) * 90;
            double y = waterY + 110 + (i % 3) * 150 + Math.cos(phase * 1.3) * 18;

            if (!isVisible(x, y, 40)) {
                continue;
            }

            // ทิศทางว่าย ดูจากอนุพันธ์ของ sin
            boolean goingRight = Math.cos(phase) > 0;
            double tailX = goingRight ? x - 14 : x + 14;
            double wiggle = Math.sin(time * 8 + i) * 2;

            gc.fillOval(x - 12, y - 5, 24, 10);
            gc.fillPolygon(
                    new double[]{tailX, tailX + (goingRight ? -8 : 8), tailX + (goingRight ? -8 : 8)},
                    new double[]{y, y - 5 + wiggle, y + 5 + wiggle},
                    3
            );
        }
    }

    /** สีน้ำที่ความลึกนี้ (ตรงกับแถบสีใน drawWater) */
    protected Color getWaterColorAt(double y) {
        double deepY = getWaterY() + map.getShoreWaterDepth();

        if (y >= deepY + 180) {
            return getWaterColor(4);
        } else if (y >= deepY) {
            return getWaterColor(3);
        } else if (y >= deepY - 60) {
            return getWaterColor(2);
        } else {
            return getWaterColor(1);
        }
    }

    private void drawDock(GraphicsContext gc, double waterY) {
        double sandY = waterY - 40;
        double dockLeft = getDockLeft();
        double dockRight = getDockRight();
        double dockEnd = getDockEnd();
        double dockWidth = dockRight - dockLeft;

        // เงาท่าเรือบนน้ำ
        gc.setFill(Color.rgb(0, 30, 60, 0.25));
        gc.fillRect(dockRight, waterY, 8, dockEnd - waterY + 6);

        // เสา
        gc.setFill(Color.web("#5C3D1E"));
        gc.fillRect(dockLeft - 4, waterY + 4, 8, dockEnd - waterY + 10);
        gc.fillRect(dockRight - 4, waterY + 4, 8, dockEnd - waterY + 10);

        // แผ่นไม้
        int plank = 0;
        for (double y = sandY + 10; y < dockEnd; y += 10) {
            gc.setFill(plank % 2 == 0 ? Color.web("#A0703C") : Color.web("#8E6234"));
            gc.fillRect(dockLeft, y, dockWidth, 10);

            gc.setFill(Color.web("#5C3D1E"));
            gc.fillRect(dockLeft, y + 9, dockWidth, 1);

            // ตะปู
            gc.setFill(Color.web("#3B2414"));
            gc.fillRect(dockLeft + 4, y + 4, 2, 2);
            gc.fillRect(dockRight - 6, y + 4, 2, 2);
            plank++;
        }

        // ขอบท่าเรือ
        gc.setStroke(Color.web("#4A2F17"));
        gc.setLineWidth(2);
        gc.strokeRect(dockLeft, sandY + 10, dockWidth, dockEnd - sandY - 10);

        // หลักผูกเรือที่ปลายท่า 2 ข้าง
        gc.setFill(Color.web("#4A2F17"));
        gc.fillRect(dockLeft + 2, dockEnd - 16, 8, 12);
        gc.fillRect(dockRight - 10, dockEnd - 16, 8, 12);
        gc.setFill(Color.web("#7A5230"));
        gc.fillRect(dockLeft + 3, dockEnd - 16, 6, 3);
        gc.fillRect(dockRight - 9, dockEnd - 16, 6, 3);
    }

    /** ฟองคลื่นสีขาวตรงรอยต่อหาดกับน้ำ */
    private void drawShoreFoam(GraphicsContext gc, double waterY, double time) {
        if (waterY < viewY - 10 || waterY > viewY + viewHeight + 10) {
            return;
        }

        gc.setFill(Color.rgb(255, 255, 255, 0.7));
        int startX = (int) Math.max(0, Math.floor(viewX / 4) * 4);
        for (int x = startX; x < Math.min(width, viewX + viewWidth + 4); x += 4) {
            if (x > getDockLeft() - 4 && x < getDockRight() + 4) {
                continue;
            }
            double y = waterY + 1 + Math.sin(x * 0.05 + time * 2) * 2;
            gc.fillRect(x, y, 4, 3);
        }
    }

    // =================================
    // ชั้นที่ 2: ต้นไม้และหิน
    // =================================

    /**
     * วาดต้นไม้และหินที่อยู่ "หลัง" หรือ "หน้า" ตัวละคร
     * ถ้าโคนต้นไม้อยู่สูงกว่าเท้าตัวละคร ให้วาดก่อน (ตัวละครบังต้นไม้)
     */
    public void drawObjects(GraphicsContext gc, double time, double playerFootY, boolean behindPlayer) {
        for (double[] rock : rocks) {
            if ((rock[1] <= playerFootY) == behindPlayer && isVisible(rock[0], rock[1], 30)) {
                drawRock(gc, rock[0], rock[1], rock[2]);
            }
        }

        for (double[] tree : trees) {
            // ต้นไม้สูงประมาณ 90 พิกเซล จึงเผื่อขอบไว้ 100
            if ((tree[1] <= playerFootY) == behindPlayer && isVisible(tree[0], tree[1], 100)) {
                drawTree(gc, tree[0], tree[1], tree[2], time);
            }
        }
    }

    protected void drawRock(GraphicsContext gc, double x, double y, double s) {
        gc.setFill(Color.rgb(0, 0, 0, 0.15));
        gc.fillOval(x - 12 * s, y - 2 * s, 24 * s, 7 * s);

        gc.setFill(Color.web("#8A8F98"));
        gc.fillOval(x - 11 * s, y - 12 * s, 22 * s, 14 * s);

        gc.setFill(Color.web("#B5BAC2"));
        gc.fillOval(x - 7 * s, y - 11 * s, 9 * s, 5 * s);
    }

    // =================================
    // ชั้นที่ 3: เงาเมฆ
    // =================================

    public void drawSky(GraphicsContext gc, double time) {
        gc.setFill(Color.rgb(0, 0, 0, 0.07));
        double span = width + 400;

        for (int i = 0; i < 8; i++) {
            double x = (time * 12 + i * span / 8) % span - 200;
            double y = 60 + (i * 190) % (height - 150);

            if (isVisible(x + 115, y + 20, 200)) {
                gc.fillOval(x, y, 220, 80);
                gc.fillOval(x + 70, y - 25, 160, 70);
            }
        }
    }
}
