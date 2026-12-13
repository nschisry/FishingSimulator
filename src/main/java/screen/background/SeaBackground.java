package screen.background;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import model.map.GameMap;

import java.util.ArrayList;
import java.util.Random;

/**
 * ฉากหลังของแผนที่ทะเล
 * หญ้าริมหาดด้านบน หาดทรายกว้าง เปลือกหอย ปลาดาว ร่มชายหาด ต้นมะพร้าว
 * น้ำทะเลสีฟ้าอมเขียว คลื่นซัดหาด และทุ่นลอยในน้ำลึก
 *
 * override จากคลาสแม่: drawLand, drawWaterDecorations, drawShoreDecorations,
 * drawTree (ต้นมะพร้าว), getWaterColor (สีน้ำทะเล) และ drawObjects (เพิ่มร่มชายหาด)
 */
public class SeaBackground extends WorldBackground {

    // หญ้าอยู่เหนือเส้นนี้ ใต้เส้นนี้เป็นหาดทรายจนถึงผิวน้ำ
    private static final double GRASS_BOTTOM = 400;

    // พื้นที่ว่างไว้ให้สิ่งก่อสร้าง {ซ้าย, บน, ขวา, ล่าง} (ไม่วางหิน/ต้นไม้ทับ)
    private static final double[][] BUILDING_AREAS = {
            {760, 400, 1040, 600},     // ร้านค้าริมหาด
            {1400, 480, 1600, 640},    // กองไฟ
            {1080, 380, 1300, 800}     // ทางเดินไปสะพาน
    };

    // ร่มชายหาด วางเอง {x, y, ชนิดสี}
    private static final double[][] UMBRELLAS = {
            {520, 640, 0}, {1780, 650, 1}, {2140, 560, 0}
    };

    private final ArrayList<double[]> shells = new ArrayList<>();
    private final ArrayList<double[]> starfish = new ArrayList<>();
    private final ArrayList<double[]> grassTufts = new ArrayList<>();
    private final ArrayList<double[]> buoys = new ArrayList<>();

    private static final Color[] SHELL_COLORS = {
            Color.web("#FFF4E6"), Color.web("#FFB8C6"), Color.web("#F5D7A8")
    };

    public SeaBackground(GameMap map) {
        super(map);
        createDecorations();
    }

    // =================================
    // สร้างตำแหน่งของตกแต่ง (ครั้งเดียว)
    // =================================

    private void createDecorations() {
        Random random = new Random(7);
        double waterY = getWaterY();

        // แถวต้นมะพร้าวขอบบนของแผนที่
        for (double x = 20; x < width; x += 90 + random.nextInt(60)) {
            trees.add(new double[]{x, 60 + random.nextInt(30), 0.85 + random.nextDouble() * 0.3});
        }

        // ต้นมะพร้าวในพื้นหญ้า (ไม่ชิดกันเกินไป)
        int tries = 0;
        while (tries < 300) {
            tries++;
            double x = 40 + random.nextDouble() * (width - 80);
            double y = 150 + random.nextDouble() * (GRASS_BOTTOM - 150);

            if (isInBuildingArea(x, y) || isNearTree(x, y, 80)) {
                continue;
            }
            trees.add(new double[]{x, y, 0.85 + random.nextDouble() * 0.35});
        }

        // ต้นมะพร้าวบนหาด ด้านซ้ายและขวาสุด
        for (int i = 0; i < 10; i++) {
            double x = (i % 2 == 0) ? 40 + random.nextDouble() * 500 : 1900 + random.nextDouble() * 460;
            double y = GRASS_BOTTOM + 40 + random.nextDouble() * 220;
            if (!isNearTree(x, y, 90)) {
                trees.add(new double[]{x, y, 0.9 + random.nextDouble() * 0.3});
            }
        }

        // หินบนหาด
        for (int i = 0; i < 18; i++) {
            double x = 40 + random.nextDouble() * (width - 80);
            double y = GRASS_BOTTOM + 30 + random.nextDouble() * (waterY - GRASS_BOTTOM - 90);
            if (!isInBuildingArea(x, y)) {
                rocks.add(new double[]{x, y, 0.6 + random.nextDouble() * 0.7});
            }
        }

        // เปลือกหอยและปลาดาว
        for (int i = 0; i < 110; i++) {
            shells.add(new double[]{
                    random.nextDouble() * width,
                    GRASS_BOTTOM + 20 + random.nextDouble() * (waterY - GRASS_BOTTOM - 30),
                    random.nextInt(SHELL_COLORS.length)
            });
        }
        for (int i = 0; i < 16; i++) {
            starfish.add(new double[]{
                    random.nextDouble() * width,
                    waterY - 120 + random.nextDouble() * 100
            });
        }

        // กอหญ้าบนพื้นหญ้า
        int tuftCount = (int) (width * GRASS_BOTTOM / 2600);
        for (int i = 0; i < tuftCount; i++) {
            grassTufts.add(new double[]{random.nextDouble() * width, random.nextDouble() * (GRASS_BOTTOM - 10)});
        }

        // ทุ่นลอยในน้ำลึก (เว้นรอบสะพาน)
        double deepTop = waterY + map.getShoreWaterDepth();
        while (buoys.size() < 8) {
            double x = 100 + random.nextDouble() * (width - 200);
            if (Math.abs(x - map.getDockCenterX()) < 300) {
                continue;
            }
            buoys.add(new double[]{x, deepTop + 60 + random.nextDouble() * (height - deepTop - 120)});
        }
    }

    /** ตำแหน่งนี้อยู่ในพื้นที่ที่เว้นไว้ให้สิ่งก่อสร้างไหม */
    private boolean isInBuildingArea(double x, double y) {
        for (double[] area : BUILDING_AREAS) {
            if (x > area[0] && x < area[2] && y > area[1] && y < area[3]) {
                return true;
            }
        }
        return false;
    }

    // =================================
    // สีน้ำทะเล (ฟ้าอมเขียว เข้มกว่าแม่น้ำตอนลึก)
    // =================================

    @Override
    protected Color getWaterColor(int layer) {
        if (layer == 0) {
            return Color.web("#62D5D8");
        } else if (layer == 1) {
            return Color.web("#45C3D1");
        } else if (layer == 2) {
            return Color.web("#2FA9CA");
        } else if (layer == 3) {
            return Color.web("#1F8BBE");
        } else if (layer == 4) {
            return Color.web("#166FA4");
        }
        return Color.rgb(205, 248, 250, 0.8);
    }

    // =================================
    // พื้นดิน: หญ้าด้านบน + หาดทรายกว้าง
    // =================================

    @Override
    protected void drawLand(GraphicsContext gc, double time) {
        double waterY = getWaterY();

        // หญ้าริมหาด (สีอ่อนกว่าแม่น้ำ)
        gc.setFill(Color.web("#8CC063"));
        gc.fillRect(0, 0, width, GRASS_BOTTOM);

        gc.setFill(Color.web("#86BA5D"));
        drawTiles(gc, 0, GRASS_BOTTOM);

        gc.setFill(Color.web("#6FA34A"));
        for (double[] t : grassTufts) {
            if (isVisible(t[0], t[1], 10)) {
                gc.fillRect(t[0], t[1], 2, 5);
                gc.fillRect(t[0] + 3, t[1] - 3, 2, 8);
                gc.fillRect(t[0] + 6, t[1], 2, 5);
            }
        }

        // หาดทราย (ลายไทล์จาง ๆ)
        gc.setFill(Color.web("#EED9A2"));
        gc.fillRect(0, GRASS_BOTTOM, width, waterY - GRASS_BOTTOM);

        gc.setFill(Color.web("#E9D299"));
        drawTiles(gc, GRASS_BOTTOM, waterY);

        // ขอบหญ้าเป็นหยัก ๆ บนหาด
        gc.setFill(Color.web("#8CC063"));
        int startX = (int) Math.max(0, Math.floor(viewX / 8) * 8);
        for (int x = startX; x < Math.min(width, viewX + viewWidth + 8); x += 8) {
            double bump = ((x / 8) % 3 == 0) ? 8 : ((x / 8) % 3 == 1 ? 4 : 2);
            gc.fillRect(x, GRASS_BOTTOM, 8, bump);
        }

        // เปลือกหอย
        for (double[] shell : shells) {
            if (!isVisible(shell[0], shell[1], 6)) {
                continue;
            }
            gc.setFill(SHELL_COLORS[(int) shell[2]]);
            gc.fillRect(shell[0], shell[1], 4, 3);
            gc.fillRect(shell[0] + 1, shell[1] - 1, 2, 1);
            gc.setFill(Color.web("#C9A97A"));
            gc.fillRect(shell[0] + 1, shell[1] + 1, 1, 2);
        }

        // ปลาดาว (5 แฉกแบบพิกเซล)
        for (double[] star : starfish) {
            if (!isVisible(star[0], star[1], 8)) {
                continue;
            }
            double sx = star[0];
            double sy = star[1];
            gc.setFill(Color.web("#F08A4B"));
            gc.fillRect(sx - 1, sy - 5, 3, 4);     // แฉกบน
            gc.fillRect(sx - 5, sy - 2, 11, 3);    // แฉกซ้าย-ขวา
            gc.fillRect(sx - 4, sy + 1, 3, 4);     // แฉกล่างซ้าย
            gc.fillRect(sx + 2, sy + 1, 3, 4);     // แฉกล่างขวา
            gc.setFill(Color.web("#FFC08A"));
            gc.fillRect(sx, sy - 1, 1, 1);
        }

        // ทรายเปียกริมน้ำ
        gc.setFill(Color.web("#DCC287"));
        gc.fillRect(0, waterY - 30, width, 30);
        gc.setFill(Color.web("#CFB377"));
        gc.fillRect(0, waterY - 10, width, 10);
    }

    /** ลายตารางหมากรุกจาง ๆ ระหว่าง top ถึง bottom (วาดเฉพาะไทล์ในจอ) */
    private void drawTiles(GraphicsContext gc, double top, double bottom) {
        int firstX = (int) Math.max(0, Math.floor(viewX / TILE));
        int lastX = (int) Math.min(width / TILE, Math.ceil((viewX + viewWidth) / TILE));
        int firstY = (int) Math.max(Math.floor(top / TILE), Math.floor(viewY / TILE));
        int lastY = (int) Math.ceil(Math.min(bottom, viewY + viewHeight) / TILE);

        for (int tx = firstX; tx <= lastX; tx++) {
            for (int ty = firstY; ty < lastY; ty++) {
                if ((tx + ty) % 2 == 0) {
                    double tileTop = Math.max(top, ty * TILE);
                    double tileBottom = Math.min(bottom, ty * TILE + TILE);
                    if (tileBottom > tileTop) {
                        gc.fillRect(tx * TILE, tileTop, TILE, tileBottom - tileTop);
                    }
                }
            }
        }
    }

    // =================================
    // ของบนน้ำ: ทุ่นลอยสีแดงขาว
    // =================================

    @Override
    protected void drawWaterDecorations(GraphicsContext gc, double time) {
        for (int i = 0; i < buoys.size(); i++) {
            double[] buoy = buoys.get(i);
            if (!isVisible(buoy[0], buoy[1], 30)) {
                continue;
            }

            double bob = Math.sin(time * 1.6 + i * 1.3) * 2;
            double bx = buoy[0];
            double by = buoy[1] + bob;

            // วงน้ำรอบทุ่น
            gc.setFill(Color.rgb(255, 255, 255, 0.25));
            gc.fillOval(bx - 14, by + 2, 28, 8);

            // ตัวทุ่น
            gc.setFill(Color.web("#E04848"));
            gc.fillRect(bx - 7, by - 10, 14, 12);
            gc.setFill(Color.WHITE);
            gc.fillRect(bx - 7, by - 6, 14, 4);
            gc.setFill(Color.web("#A83030"));
            gc.fillRect(bx + 3, by - 10, 4, 12);

            // เสาและไฟเล็ก ๆ ด้านบน (กะพริบ)
            gc.setFill(Color.web("#5A5A5A"));
            gc.fillRect(bx - 1, by - 18, 2, 8);
            if (Math.sin(time * 3 + i) > 0) {
                gc.setFill(Color.web("#FFE066"));
            } else {
                gc.setFill(Color.web("#B89A3A"));
            }
            gc.fillRect(bx - 2, by - 21, 4, 3);
        }
    }

    // =================================
    // ของริมน้ำ: คลื่นซัดขึ้นหาดแล้วถอยกลับ
    // =================================

    @Override
    protected void drawShoreDecorations(GraphicsContext gc, double time) {
        double waterY = getWaterY();
        if (waterY < viewY - 30 || waterY > viewY + viewHeight + 30) {
            return;
        }

        // คลื่นซัดขึ้นมาสูงสุด 12 พิกเซล แล้วถอยกลับ (ใช้ sin)
        double reach = (Math.sin(time * 0.9) + 1) * 6;

        int startX = (int) Math.max(0, Math.floor(viewX / 6) * 6);
        for (int x = startX; x < Math.min(width, viewX + viewWidth + 6); x += 6) {
            if (x > getDockLeft() - 6 && x < getDockRight() + 6) {
                continue;
            }

            double wave = Math.sin(x * 0.03 + time * 1.2) * 3;
            double top = waterY - 4 - reach + wave;

            // น้ำบาง ๆ บนทราย
            gc.setFill(Color.rgb(120, 220, 230, 0.35));
            gc.fillRect(x, top, 6, waterY - top);

            // ฟองขาวที่ขอบคลื่น
            gc.setFill(Color.rgb(255, 255, 255, 0.8));
            gc.fillRect(x, top, 6, 2);
        }
    }

    // =================================
    // ต้นไม้ = ต้นมะพร้าว + ร่มชายหาด
    // =================================

    /** วาดต้นมะพร้าวและหินแบบคลาสแม่ แล้วเพิ่มร่มชายหาด (เรียงความลึกแบบเดียวกัน) */
    @Override
    public void drawObjects(GraphicsContext gc, double time, double playerFootY, boolean behindPlayer) {
        super.drawObjects(gc, time, playerFootY, behindPlayer);

        for (double[] umbrella : UMBRELLAS) {
            if ((umbrella[1] <= playerFootY) == behindPlayer && isVisible(umbrella[0], umbrella[1], 80)) {
                drawUmbrella(gc, umbrella[0], umbrella[1], (int) umbrella[2]);
            }
        }
    }

    @Override
    protected void drawTree(GraphicsContext gc, double x, double baseY, double s, double time) {
        // เอนซ้ายหรือขวาตามตำแหน่ง (คงที่ทุกเฟรม)
        double lean = (((int) x / 7) % 2 == 0) ? 1 : -1;
        double sway = Math.sin(time * 0.8 + x * 0.05) * 2;

        // เงา
        gc.setFill(Color.rgb(0, 0, 0, 0.16));
        gc.fillOval(x - 22 * s + lean * 14 * s, baseY - 5 * s, 44 * s, 12 * s);

        // ลำต้นเป็นปล้อง ๆ โค้งไปด้านที่เอน
        double topX = x;
        double topY = baseY;
        for (int i = 0; i < 8; i++) {
            double segX = x + lean * i * i * 0.35 * s;
            double segY = baseY - (i + 1) * 8 * s;

            gc.setFill(i % 2 == 0 ? Color.web("#9A6B3E") : Color.web("#87592F"));
            gc.fillRect(segX - 4 * s, segY, 8 * s, 8 * s + 1);
            gc.setFill(Color.web("#6E4626"));
            gc.fillRect(segX - 4 * s, segY, 8 * s, 1.5 * s);

            topX = segX;
            topY = segY;
        }

        // ใบมะพร้าว 6 ทาง (สามเหลี่ยมยาวห้อยลง)
        double cx = topX + sway;
        double cy = topY;
        double[][] fronds = {
                {-34, 6}, {-24, -12}, {-6, -18}, {14, -16}, {30, -6}, {36, 10}
        };

        for (int i = 0; i < fronds.length; i++) {
            double tipX = cx + fronds[i][0] * s;
            double tipY = cy + fronds[i][1] * s + 10 * s;
            double midX = cx + fronds[i][0] * 0.55 * s;
            double midY = cy + fronds[i][1] * s - 2 * s;

            gc.setFill(i % 2 == 0 ? Color.web("#2F8A3E") : Color.web("#3FA34C"));
            gc.fillPolygon(
                    new double[]{cx, midX, tipX, midX + 2 * s},
                    new double[]{cy - 3 * s, midY - 4 * s, tipY, midY + 3 * s},
                    4
            );
        }

        // ลูกมะพร้าว
        gc.setFill(Color.web("#5C3A1E"));
        gc.fillOval(cx - 7 * s, cy, 6 * s, 6 * s);
        gc.fillOval(cx + 1 * s, cy + 1 * s, 6 * s, 6 * s);
        gc.fillOval(cx - 3 * s, cy + 4 * s, 6 * s, 6 * s);
    }

    /** ร่มชายหาดลายทาง + ผ้าเช็ดตัว */
    private void drawUmbrella(GraphicsContext gc, double x, double y, int colorType) {
        Color stripeA = (colorType == 0) ? Color.web("#E85A5A") : Color.web("#3D8BE0");
        Color stripeB = Color.web("#FFF4E0");

        // ผ้าเช็ดตัว
        gc.setFill(Color.rgb(0, 0, 0, 0.12));
        gc.fillRect(x + 6, y - 14, 30, 18);
        gc.setFill((colorType == 0) ? Color.web("#FFD34D") : Color.web("#7BD389"));
        gc.fillRect(x + 4, y - 16, 30, 18);
        gc.setFill(Color.WHITE);
        gc.fillRect(x + 4, y - 10, 30, 2);
        gc.fillRect(x + 4, y - 4, 30, 2);

        // เงาร่ม
        gc.setFill(Color.rgb(0, 0, 0, 0.15));
        gc.fillOval(x - 30, y - 6, 60, 14);

        // เสา
        gc.setFill(Color.web("#D9D2C0"));
        gc.fillRect(x - 1.5, y - 52, 3, 52);

        // หลังคาร่ม 6 ส่วน สลับสี (ทำเป็นสามเหลี่ยมจากยอดร่ม)
        double topY = y - 64;
        double edgeY = y - 46;
        for (int i = 0; i < 6; i++) {
            double left = x - 36 + i * 12;
            gc.setFill(i % 2 == 0 ? stripeA : stripeB);
            gc.fillPolygon(
                    new double[]{x, left, left + 12},
                    new double[]{topY, edgeY + Math.abs(i - 2.5) * -1.5, edgeY + Math.abs(i - 2.5) * -1.5},
                    3
            );
        }
        gc.setFill(stripeA);
        gc.fillRect(x - 2, topY - 3, 4, 4);
    }
}
