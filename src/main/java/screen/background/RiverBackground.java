package screen.background;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import model.map.GameMap;

import java.util.ArrayList;
import java.util.Random;

/**
 * ฉากหลังของแผนที่แม่น้ำ (ฉากเดิมของเกม)
 * พื้นหญ้า หาดแคบ ใบบัว ต้นกก และต้นไม้ใบกลม
 *
 * ตำแหน่งของตกแต่งสร้างครั้งเดียวตอนเริ่ม (สุ่มด้วย seed คงที่ เปิดเกมกี่ครั้งก็ได้ฉากเหมือนเดิม)
 * - ป่าด้านซ้ายและขวา: สุ่ม
 * - หมู่บ้านกลางแผนที่ (x 620 - 1980): จัดวางเองทีละจุด ไม่ให้บังสิ่งก่อสร้าง
 */
public class RiverBackground extends WorldBackground {

    // หมู่บ้านกลางแผนที่ (ป่าจะไม่ขึ้นในช่วงนี้)
    private static final double VILLAGE_LEFT = 620;
    private static final double VILLAGE_RIGHT = 1980;

    // ของตกแต่งเฉพาะแม่น้ำ เก็บเป็น {x, y, ขนาดหรือชนิด}
    private final ArrayList<double[]> grassTufts = new ArrayList<>();
    private final ArrayList<double[]> flowers = new ArrayList<>();
    private final ArrayList<double[]> pebbles = new ArrayList<>();
    private final ArrayList<double[]> lilyPads = new ArrayList<>();
    private final ArrayList<double[]> reeds = new ArrayList<>();

    private static final Color[] FLOWER_COLORS = {
            Color.web("#FF6B6B"), Color.web("#FFE066"),
            Color.web("#FFFFFF"), Color.web("#C77DFF")
    };

    // ต้นไม้และหินในหมู่บ้าน วางเองทีละจุด {x, y, ขนาด}
    private static final double[][] VILLAGE_TREES = {
            {660, 230, 1.0}, {700, 640, 0.9}, {930, 170, 1.1}, {1180, 200, 0.9},
            {1420, 260, 1.0}, {1560, 160, 1.1}, {1640, 520, 0.9}, {1950, 330, 1.0},
            {1500, 700, 0.85}
    };

    private static final double[][] VILLAGE_ROCKS = {
            {960, 620, 0.9}, {1150, 470, 0.7}, {1380, 430, 1.0}, {1470, 620, 0.8},
            {1780, 420, 1.1}, {1990, 770, 0.8}, {690, 790, 0.7}, {1300, 760, 0.9}
    };

    public RiverBackground(GameMap map) {
        super(map);
        createDecorations();
    }

    // =================================
    // สร้างตำแหน่งของตกแต่ง (ครั้งเดียว)
    // =================================

    private void createDecorations() {
        Random random = new Random(42);

        double waterY = getWaterY();
        double sandY = waterY - 40;
        double dockLeft = getDockLeft();
        double dockRight = getDockRight();

        // แถวต้นไม้ขอบบนของแผนที่
        for (double x = 10; x < width; x += 70 + random.nextInt(50)) {
            trees.add(new double[]{x, 45 + random.nextInt(30), 0.8 + random.nextDouble() * 0.4});
        }

        // ป่าซ้ายและขวา (นอกหมู่บ้าน) ไม่ให้ต้นไม้ขึ้นชิดกันเกินไป
        int tries = 0;
        while (tries < 400) {
            tries++;

            double x = 30 + random.nextDouble() * (width - 60);
            double y = 140 + random.nextDouble() * (sandY - 80 - 140);

            boolean inVillage = x > VILLAGE_LEFT - 30 && x < VILLAGE_RIGHT + 30;
            if (inVillage || isNearTree(x, y, 60)) {
                continue;
            }

            trees.add(new double[]{x, y, 0.85 + random.nextDouble() * 0.4});
        }

        // ต้นไม้ในหมู่บ้าน (วางเอง)
        for (double[] tree : VILLAGE_TREES) {
            trees.add(tree);
        }

        // หินในป่า (สุ่ม) และในหมู่บ้าน (วางเอง)
        for (int i = 0; i < 24; i++) {
            double x = 30 + random.nextDouble() * (width - 60);
            double y = 120 + random.nextDouble() * (sandY - 140);

            if (x > VILLAGE_LEFT && x < VILLAGE_RIGHT) {
                continue;
            }
            rocks.add(new double[]{x, y, 0.7 + random.nextDouble() * 0.6});
        }

        for (double[] rock : VILLAGE_ROCKS) {
            rocks.add(rock);
        }

        // กอหญ้าและดอกไม้ (จำนวนตามพื้นที่หญ้า)
        int tuftCount = (int) (width * sandY / 2200);
        for (int i = 0; i < tuftCount; i++) {
            grassTufts.add(new double[]{random.nextDouble() * width, random.nextDouble() * (sandY - 8)});
        }

        for (int i = 0; i < tuftCount / 3; i++) {
            flowers.add(new double[]{
                    random.nextDouble() * width,
                    random.nextDouble() * (sandY - 8),
                    random.nextInt(FLOWER_COLORS.length)
            });
        }

        // ก้อนกรวดบนหาด
        for (int i = 0; i < 120; i++) {
            pebbles.add(new double[]{random.nextDouble() * width, sandY + 6 + random.nextDouble() * 26});
        }

        // ใบบัว (เว้นรอบท่าเรือ)
        for (int i = 0; i < 26; i++) {
            double x = random.nextDouble() * width;
            if (x > dockLeft - 50 && x < dockRight + 50) {
                continue;
            }
            lilyPads.add(new double[]{x, waterY + 40 + random.nextDouble() * (height - waterY - 70)});
        }

        // ต้นกกริมน้ำ (เว้นรอบท่าเรือ)
        for (int i = 0; i < 24; i++) {
            double x = random.nextDouble() * width;
            if (x > dockLeft - 30 && x < dockRight + 30) {
                continue;
            }
            reeds.add(new double[]{x, waterY + 6});
        }
    }

    // =================================
    // พื้นดิน: หญ้า + หาดแคบ
    // =================================

    @Override
    protected void drawLand(GraphicsContext gc, double time) {
        double waterY = getWaterY();
        drawGrass(gc, waterY - 40);
        drawSand(gc, waterY);
    }

    private void drawGrass(GraphicsContext gc, double sandY) {
        gc.setFill(Color.web("#79B95A"));
        gc.fillRect(0, 0, width, sandY);

        // ลายตารางหมากรุกจาง ๆ ให้ดูเป็นไทล์ (วาดเฉพาะไทล์ที่อยู่ในจอ)
        int firstX = (int) Math.max(0, Math.floor(viewX / TILE));
        int lastX = (int) Math.min(width / TILE, Math.ceil((viewX + viewWidth) / TILE));
        int firstY = (int) Math.max(0, Math.floor(viewY / TILE));
        int lastY = (int) Math.ceil(Math.min(sandY, viewY + viewHeight) / TILE);

        gc.setFill(Color.web("#74B356"));
        for (int tx = firstX; tx <= lastX; tx++) {
            for (int ty = firstY; ty < lastY; ty++) {
                if ((tx + ty) % 2 == 0) {
                    gc.fillRect(tx * TILE, ty * TILE, TILE, Math.min(TILE, sandY - ty * TILE));
                }
            }
        }

        // กอหญ้า
        gc.setFill(Color.web("#5E9E45"));
        for (double[] t : grassTufts) {
            if (isVisible(t[0], t[1], 10)) {
                gc.fillRect(t[0], t[1], 2, 4);
                gc.fillRect(t[0] + 3, t[1] - 2, 2, 6);
                gc.fillRect(t[0] + 6, t[1], 2, 4);
            }
        }

        // ดอกไม้
        for (double[] f : flowers) {
            if (!isVisible(f[0], f[1], 10)) {
                continue;
            }
            gc.setFill(FLOWER_COLORS[(int) f[2]]);
            gc.fillRect(f[0] - 2, f[1], 2, 2);
            gc.fillRect(f[0] + 2, f[1], 2, 2);
            gc.fillRect(f[0], f[1] - 2, 2, 2);
            gc.fillRect(f[0], f[1] + 2, 2, 2);
            gc.setFill(Color.web("#FFB347"));
            gc.fillRect(f[0], f[1], 2, 2);
        }
    }

    private void drawSand(GraphicsContext gc, double waterY) {
        double sandY = waterY - 40;

        gc.setFill(Color.web("#DCC58A"));
        gc.fillRect(0, sandY, width, 40);

        // ขอบหญ้าที่ยื่นลงมาบนหาด (วาดเฉพาะช่วงที่อยู่ในจอ)
        gc.setFill(Color.web("#5E9E45"));
        int startX = (int) Math.max(0, Math.floor(viewX / 8) * 8);
        for (int x = startX; x < Math.min(width, viewX + viewWidth + 8); x += 8) {
            gc.fillRect(x, sandY, 8, (x / 8) % 2 == 0 ? 4 : 2);
        }

        gc.setFill(Color.web("#C2A86E"));
        for (double[] p : pebbles) {
            if (isVisible(p[0], p[1], 5)) {
                gc.fillRect(p[0], p[1], 3, 2);
            }
        }

        // ทรายเปียกริมน้ำ
        gc.setFill(Color.web("#C9AF73"));
        gc.fillRect(0, waterY - 6, width, 6);
    }

    // =================================
    // ของบนน้ำ: ใบบัว
    // =================================

    @Override
    protected void drawWaterDecorations(GraphicsContext gc, double time) {
        for (int i = 0; i < lilyPads.size(); i++) {
            double[] pad = lilyPads.get(i);
            if (!isVisible(pad[0], pad[1], 20)) {
                continue;
            }

            double bob = Math.sin(time * 1.2 + i) * 1.5;

            gc.setFill(Color.web("#2E7D4F"));
            gc.fillOval(pad[0] - 13, pad[1] - 7 + bob, 26, 14);

            gc.setFill(Color.web("#4CAF6A"));
            gc.fillOval(pad[0] - 11, pad[1] - 6 + bob, 22, 11);

            // รอยแหว่งของใบบัว (สีเดียวกับน้ำตรงนั้น)
            gc.setFill(getWaterColorAt(pad[1]));
            gc.fillPolygon(
                    new double[]{pad[0], pad[0] + 12, pad[0] + 12},
                    new double[]{pad[1] + bob, pad[1] - 4 + bob, pad[1] + 2 + bob},
                    3
            );

            if (i % 2 == 0) {
                gc.setFill(Color.web("#FF9EC4"));
                gc.fillRect(pad[0] - 5, pad[1] - 5 + bob, 5, 4);
                gc.setFill(Color.web("#FFE066"));
                gc.fillRect(pad[0] - 4, pad[1] - 4 + bob, 2, 2);
            }
        }
    }

    // =================================
    // ของริมน้ำ: ต้นกก
    // =================================

    @Override
    protected void drawShoreDecorations(GraphicsContext gc, double time) {
        for (double[] reed : reeds) {
            if (!isVisible(reed[0], reed[1], 40)) {
                continue;
            }

            for (int i = 0; i < 4; i++) {
                double baseX = reed[0] + i * 5;
                double topY = reed[1] - 18 - (i % 2) * 7;
                double sway = Math.sin(time * 1.5 + reed[0] * 0.1 + i) * 2;

                gc.setStroke(Color.web("#4E8A3A"));
                gc.setLineWidth(2);
                gc.strokeLine(baseX, reed[1], baseX + sway, topY);

                if (i % 2 == 0) {
                    gc.setFill(Color.web("#7A4E2A"));
                    gc.fillRect(baseX + sway - 2, topY - 2, 4, 8);
                }
            }
        }
    }

    // =================================
    // ต้นไม้ใบกลม
    // =================================

    @Override
    protected void drawTree(GraphicsContext gc, double x, double baseY, double s, double time) {
        double sway = Math.sin(time * 0.8 + x * 0.05) * 1.5;

        gc.setFill(Color.rgb(0, 0, 0, 0.18));
        gc.fillOval(x - 24 * s, baseY - 6 * s, 48 * s, 14 * s);

        gc.setFill(Color.web("#6B4423"));
        gc.fillRect(x - 5 * s, baseY - 24 * s, 10 * s, 24 * s);
        gc.setFill(Color.web("#563519"));
        gc.fillRect(x + 1 * s, baseY - 24 * s, 4 * s, 24 * s);

        gc.setFill(Color.web("#2F6B33"));
        gc.fillOval(x - 27 * s + sway, baseY - 66 * s, 54 * s, 46 * s);

        gc.setFill(Color.web("#3E8A3E"));
        gc.fillOval(x - 23 * s + sway, baseY - 74 * s, 46 * s, 40 * s);

        gc.setFill(Color.web("#5BAA4B"));
        gc.fillOval(x - 15 * s + sway, baseY - 71 * s, 22 * s, 15 * s);
    }
}
