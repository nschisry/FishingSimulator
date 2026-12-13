package screen.art;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.HashMap;

/**
 * วาดรูปปลาแต่ละชนิดแบบ Pixel Art ด้วยโค้ด (ไม่ใช้ไฟล์รูป)
 * <p>
 * หลักการ
 * 1. กำหนด "ลักษณะ" ของปลาแต่ละชนิด (FishLook) เช่น ความยาว ความอ้วน สี ลาย ทรงหาง
 * 2. สร้างตาราง pixel ขนาด 44 x 20 ช่อง แล้วระบายสีทีละช่องตามลักษณะนั้น
 * 3. ใส่เส้นขอบรอบตัวปลา แล้ววาดออกมาด้วย fillRect ทีละช่อง
 * <p>
 * ตารางของปลาแต่ละชนิดถูกสร้างครั้งเดียว แล้วเก็บไว้ใน cache
 */
public final class FishArt {

    public static final int GRID_W = 44;
    public static final int GRID_H = 20;

    private static final int CENTER_Y = GRID_H / 2;
    private static final int TAIL_LENGTH = 5;
    private static final int BODY_START = 4 + TAIL_LENGTH;

    private static final HashMap<String, Color[][]> cache = new HashMap<>();

    private FishArt() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    // =================================
    // เมธอดที่หน้าจออื่นเรียกใช้
    // =================================

    /**
     * สร้าง Canvas ที่มีรูปปลา ใช้ใส่ใน Label หรือ Layout ได้เลย
     */
    public static Canvas createCanvas(String fishName, double pixelSize) {
        Canvas canvas = new Canvas(GRID_W * pixelSize, GRID_H * pixelSize);
        draw(canvas.getGraphicsContext2D(), fishName, 0, 0, pixelSize);

        // ปลาไหลไฟฟ้า: สายฟ้ารอบตัว (ภาพนิ่ง ใช้เวลาคงที่)
        if (SparkleArt.isElectric(fishName)) {
            SparkleArt.drawLightning(canvas.getGraphicsContext2D(),
                    0, 0, canvas.getWidth(), canvas.getHeight(), 0.1);
        }
        return canvas;
    }

    /**
     * สร้าง Canvas รูปปลา ถ้าเป็นตัวเรืองแสงจะวาดประกายทับ (ภาพนิ่ง)
     *
     * @param shiny true = วาดประกายรอบตัวปลา
     */
    public static Canvas createCanvas(String fishName, double pixelSize, boolean shiny) {
        Canvas canvas = createCanvas(fishName, pixelSize);

        if (shiny) {
            SparkleArt.drawSparkles(
                    canvas.getGraphicsContext2D(),
                    0, 0, canvas.getWidth(), canvas.getHeight(),
                    pixelSize * 1.5,
                    0.35,                       // เวลาคงที่ = ภาพนิ่ง
                    SparkleArt.SHINY_COLOR
            );
        }
        return canvas;
    }

    /**
     * สร้าง Canvas รูปเงาดำของปลา (ใช้กับปลาที่ยังไม่ค้นพบ)
     */
    public static Canvas createSilhouette(String fishName, double pixelSize) {
        Canvas canvas = new Canvas(GRID_W * pixelSize, GRID_H * pixelSize);
        draw(canvas.getGraphicsContext2D(), fishName, 0, 0, pixelSize, Color.web("#3B2414"));
        return canvas;
    }

    /**
     * วาดปลาลงบน GraphicsContext ที่ตำแหน่ง (x, y) โดยจัดให้อยู่กึ่งกลางกรอบ 44 x 20 ช่อง
     */
    public static void draw(GraphicsContext gc, String fishName,
                            double x, double y, double pixelSize) {
        draw(gc, fishName, x, y, pixelSize, null);
    }

    /**
     * @param silhouetteColor ถ้าไม่เป็น null จะวาดทั้งตัวเป็นสีเดียว (เงา)
     */
    public static void draw(GraphicsContext gc, String fishName,
                            double x, double y, double pixelSize, Color silhouetteColor) {

        Color[][] grid = cache.get(fishName);

        if (grid == null) {
            grid = buildFish(getLook(fishName));
            cache.put(fishName, grid);
        }

        // หาขอบเขตของรูป เพื่อจัดให้อยู่ตรงกลาง
        int minX = GRID_W, maxX = 0, minY = GRID_H, maxY = 0;

        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                if (grid[gy][gx] != null) {
                    minX = Math.min(minX, gx);
                    maxX = Math.max(maxX, gx);
                    minY = Math.min(minY, gy);
                    maxY = Math.max(maxY, gy);
                }
            }
        }

        int offsetX = (GRID_W - (maxX - minX + 1)) / 2 - minX;
        int offsetY = (GRID_H - (maxY - minY + 1)) / 2 - minY;

        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                if (grid[gy][gx] != null) {
                    gc.setFill(silhouetteColor != null ? silhouetteColor : grid[gy][gx]);
                    gc.fillRect(
                            x + (gx + offsetX) * pixelSize,
                            y + (gy + offsetY) * pixelSize,
                            pixelSize,
                            pixelSize
                    );
                }
            }
        }
    }

    // =================================
    // ลักษณะของปลาแต่ละชนิด
    // =================================

    private static FishLook getLook(String name) {
        FishLook look;

        switch (name) {

            // ---------- Common ----------
            case "Bluegill" -> {
                look = new FishLook(14, 4.5, 0.3, "#3E7C8C", "#F2A541", "#2E5E6B", "#2F6170");
                look.tail = "ROUND";
                look.pattern = "STRIPES";
                look.extra = "EAR_SPOT";
            }
            case "Bass" -> {
                look = new FishLook(20, 4, 0.4, "#5E8C3A", "#E6E3B3", "#4A6E2D", "#2F4A1E");
                look.pattern = "LATERAL";
            }
            case "Carp" -> {
                look = new FishLook(20, 4.5, 0.4, "#A8742E", "#F0D28A", "#8A5A22", "#C78E3C");
                look.pattern = "SCALES";
                look.extra = "WHISKERS";
            }
            case "Catfish" -> {
                look = new FishLook(22, 3.5, 0.5, "#6B6F73", "#D9D6CC", "#555A5E", "#4D5155");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
                look.extra = "WHISKERS";
            }

            // ---------- Uncommon ----------
            case "Salmon" -> {
                look = new FishLook(22, 4, 0.45, "#6C8DA6", "#F4A9A0", "#557089", "#3E5468");
                look.pattern = "SPOTS";
            }
            case "Trout" -> {
                look = new FishLook(20, 3.5, 0.45, "#7A9A5C", "#F2EEDD", "#62804A", "#E8899A");
                look.pattern = "LATERAL";
            }
            case "Pike" -> {
                look = new FishLook(26, 3, 0.3, "#4F7A3A", "#E8E4B8", "#3D5F2C", "#C8D88A");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
            }
            case "Tilapia" -> {
                look = new FishLook(16, 4.5, 0.3, "#7C8C9E", "#DDE3EA", "#C0504D", "#5E6C7C");
                look.tail = "ROUND";
                look.pattern = "STRIPES";
            }

            // ---------- Rare ----------
            case "Tuna" -> {
                look = new FishLook(24, 5, 0.55, "#23395B", "#D8E1E8", "#F2C14E", "#23395B");
                look.tail = "CRESCENT";
                look.bigEye = true;
            }
            case "Swordfish" -> {
                look = new FishLook(24, 4, 0.5, "#4B3F72", "#C9C3D8", "#3A3060", "#4B3F72");
                look.tail = "CRESCENT";
                look.extra = "BILL";
            }
            case "Mahi-Mahi" -> {
                look = new FishLook(22, 5, 0.55, "#2FA36B", "#F2D541", "#2A7FBF", "#2A7FBF");
                look.pattern = "SPOTS";
                look.dorsal = "LONG";
            }
            case "Arapaima" -> {
                look = new FishLook(26, 3.5, 0.3, "#5B5A3C", "#CFC8A0", "#B5352F", "#6E6C48");
                look.tail = "ROUND";
                look.pattern = "SCALES";
                look.extra = "RED_TAIL";
            }

            // ---------- Epic ----------
            case "Sturgeon" -> {
                look = new FishLook(26, 3, 0.5, "#6E6253", "#DCD3C0", "#5A4F42", "#EDE6D6");
                look.tail = "LONG";
                look.pattern = "SCUTES";
                look.extra = "WHISKERS";
            }
            case "Giant Grouper" -> {
                look = new FishLook(24, 6, 0.35, "#6B5A3A", "#B8A57A", "#4F4129", "#3E3322");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
                look.bigEye = true;
            }
            case "Blue Marlin" -> {
                look = new FishLook(26, 4, 0.55, "#1F4E8C", "#DCE6F0", "#163A6A", "#6FB3E6");
                look.tail = "CRESCENT";
                look.pattern = "STRIPES";
                look.dorsal = "SAIL";
                look.extra = "BILL";
            }
            case "Alligator Gar" -> {
                look = new FishLook(26, 3, 0.2, "#5E6B3E", "#D8D2A8", "#4A552F", "#3B4425");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
                look.extra = "SNOUT";
            }

            // ---------- Legendary ----------
            case "Golden Mahseer" -> {
                // ปลามาห์เซียร์ทอง "เสือแห่งแม่น้ำ": ตัวยาวเพรียว เกล็ดใหญ่สีทองแดงอมทอง ครีบส้ม
                look = new FishLook(24, 4.5, 0.45, "#9C5A24", "#F2D49A", "#E0552A", "#D9A14A");
                look.pattern = "SCALES";
                look.sparkle = true;
            }
            case "Golden Koi" -> {
                look = new FishLook(20, 4, 0.4, "#FFF4E6", "#FFFFFF", "#F2A33A", "#F28C28");
                look.tail = "ROUND";
                look.pattern = "PATCHES";
                look.extra = "WHISKERS";
                look.sparkle = true;
            }
            case "Sea Dragon" -> {
                look = new FishLook(26, 3.5, 0.4, "#1F8A7A", "#A8E6CF", "#F2C14E", "#27A894");
                look.pattern = "SCALES";
                look.dorsal = "SPIKES";
                look.extra = "HORN";
                look.glowEye = true;
                look.sparkle = true;
            }
            case "Ancient Leviathan" -> {
                look = new FishLook(26, 5.5, 0.5, "#3B2E5A", "#8C7BB0", "#5B4A8A", "#7FE0FF");
                look.tail = "CRESCENT";
                look.pattern = "SCUTES";
                look.dorsal = "SPIKES";
                look.extra = "JAWS";
                look.glowEye = true;
                look.sparkle = true;
            }

            // ---------- Boss ----------
            case "Old Whiskers" -> {
                // ราชาปลาดุกยักษ์: ตัวยาวใหญ่ สีโคลนเข้ม แผลเป็นเต็มตัว หนวดยาวมาก
                look = new FishLook(28, 5.5, 0.45, "#4A4636", "#9C9478", "#36332A", "#C9BFA0");
                look.tail = "ROUND";
                look.pattern = "SCARS";
                look.extra = "LONG_WHISKERS";
                look.glowEye = true;
            }

            // ========== ปลาแม่น้ำชนิดใหม่ ==========

            case "Peacock Bass" -> {
                // ปลากะพงนกยูง: เหลืองเขียว แถบดำ 3 แถบ จุดตาที่โคนหาง ครีบแดง
                look = new FishLook(20, 4.5, 0.35, "#C8B43A", "#F28C38", "#D9482B", "#2E3A1E");
                look.pattern = "BARS";
                look.extra = "TAIL_SPOT";
            }
            case "Giant Snakehead" -> {
                // ปลาช่อนยักษ์: ตัวยาวหัวแบน ลายปื้นเข้ม ครีบยาวทั้งบนและล่าง
                look = new FishLook(26, 3.5, 0.15, "#3F4A2E", "#BFBFA0", "#2F3A22", "#1E2416");
                look.tail = "ROUND";
                look.pattern = "PATCHES";
                look.dorsal = "FRINGE";
            }
            case "Muskellunge" -> {
                // ปลามัสกี้: คล้ายไพค์ ตัวยาว มีแถบเข้มแนวตั้ง
                look = new FishLook(28, 3, 0.3, "#8A9A5B", "#EDEBD0", "#6E7D42", "#4E5A2E");
                look.pattern = "STRIPES";
            }
            case "Giant Freshwater Stingray" -> {
                // กระเบนน้ำจืดยักษ์: วาดแบบมองจากด้านบน ตัวแบนกลม หางยาวเรียว
                look = new FishLook(24, 7, 0, "#7A6650", "#E8DCC8", "#5E4E3C", "#5A4A38");
                look.body = "RAY";
                look.pattern = "SPOTS";
            }
            case "Mekong Giant Catfish" -> {
                // ปลาบึก: ตัวใหญ่สีเทา หนวดสั้น
                look = new FishLook(28, 5, 0.45, "#7E848A", "#E2E2DA", "#62686E", "#5A6066");
                look.extra = "WHISKERS";
            }
            case "Golden Arowana" -> {
                // ปลาอะโรวาน่าทอง: เกล็ดใหญ่สีทอง หนวดคู่ใต้คาง
                look = new FishLook(24, 3.5, 0.15, "#E6B23A", "#FFE9A8", "#D18A1E", "#FFD45C");
                look.tail = "ROUND";
                look.pattern = "SCALES";
                look.extra = "CHIN_BARBELS";
                look.sparkle = true;
            }
            case "Electric Eel" -> {
                // ปลาไหลไฟฟ้า: ตัวยาวสีน้ำเงินเทาเข้ม ลายสายฟ้าสีเหลือง ครีบยาวใต้ท้อง
                // (ประกายไฟฟ้ากะพริบวาดแยกด้วย SparkleArt.drawLightning)
                look = new FishLook(32, 2.5, 0.85, "#3A4A5C", "#E0A050", "#2C3A4A", "#FFE84D");
                look.tail = "POINT";
                look.dorsal = "BELLY";
                look.pattern = "ZIGZAG";
                look.glowEye = true;
            }

            // ========== ปลาทะเลชนิดใหม่ ==========

            case "Sardine" -> {
                look = new FishLook(12, 2.5, 0.4, "#4F7FA8", "#E6EEF4", "#3E6A8E", "#2C4A66");
                look.pattern = "SPOTS";
            }
            case "Mackerel" -> {
                // ปลาทู/แมกเคอเรล: ลายคลื่นบนหลัง
                look = new FishLook(18, 3, 0.5, "#2E7A6E", "#EEF2EE", "#25645A", "#1A3A36");
                look.pattern = "WAVES";
            }
            case "Flounder" -> {
                // ปลาลิ้นหมา: ตัวแบนกว้าง ครีบรอบตัว ตา 2 ข้างอยู่ด้านบน
                look = new FishLook(18, 5.5, 0.15, "#8A7354", "#D8C8A8", "#6E5A40", "#5A4630");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
                look.dorsal = "FRINGE";
                look.extra = "TWO_EYES";
            }
            case "Pufferfish" -> {
                // ปลาปักเป้า: ตัวกลม มีหนามรอบตัว ตาโต
                look = new FishLook(13, 5.5, 0.0, "#C8B070", "#F4EED8", "#A89050", "#5A4A20");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
                look.extra = "SPINES";
                look.bigEye = true;
            }
            case "Sea Bass" -> {
                look = new FishLook(20, 4.5, 0.4, "#6E7E8C", "#E4E8EC", "#56636E", "#45505A");
                look.pattern = "LATERAL";
                look.dorsal = "SPIKES";
            }
            case "Red Snapper" -> {
                look = new FishLook(18, 5, 0.4, "#D9534F", "#F8C8C0", "#C0403C", "#E87A70");
                look.dorsal = "SPIKES";
                look.bigEye = true;
            }
            case "Barracuda" -> {
                // ปลาสาก: ตัวยาวเพรียว ฟันแหลม
                look = new FishLook(28, 2.8, 0.3, "#6A7E8A", "#E4ECEF", "#50626C", "#3E4E58");
                look.pattern = "BARS";
                look.extra = "JAWS";
            }
            case "Moray Eel" -> {
                // ปลาไหลมอเรย์: ตัวยาวสีเขียว จุดเหลือง ครีบยาวตลอดหลัง
                look = new FishLook(30, 3, 0.75, "#4E6B2E", "#B8C878", "#3E5624", "#E8D850");
                look.tail = "POINT";
                look.pattern = "SPOTS";
                look.dorsal = "RIBBON";
            }
            case "Giant Trevally" -> {
                // ปลาตะคองยักษ์ (GT): ตัวหนา หน้าชัน หางพระจันทร์เสี้ยว
                look = new FishLook(22, 5.5, 0.5, "#4A5560", "#C8D0D6", "#3A434C", "#2A3138");
                look.tail = "CRESCENT";
                look.bigEye = true;
            }
            case "Hammerhead Shark" -> {
                // ฉลามหัวค้อน: หัวเป็นแท่งแนวตั้ง ตาอยู่ปลายค้อน
                look = new FishLook(26, 4, 0.55, "#6E7F8E", "#E8ECEF", "#56656F", "#56656F");
                look.tail = "SHARK";
                look.dorsal = "SHARK";
                look.extra = "HAMMER";
            }
            case "Oarfish" -> {
                // ปลาออร์: ตัวยาวแบบริบบิ้นสีเงิน ครีบหลังสีแดงยาวตลอดตัว มีหงอนที่หัว
                look = new FishLook(33, 2.5, 0.5, "#C8D2DC", "#EEF2F6", "#E0402F", "#8FA0B0");
                look.tail = "POINT";
                look.pattern = "WAVES";
                look.dorsal = "RIBBON";
                look.extra = "CREST";
            }
            case "Coelacanth" -> {
                // ปลาซีลาแคนท์: ฟอสซิลมีชีวิต สีน้ำเงินเข้ม จุดขาว ตาเรืองแสง
                look = new FishLook(24, 5, 0.4, "#2E4A6E", "#5A7898", "#24405E", "#E8F0F8");
                look.tail = "ROUND";
                look.pattern = "SPOTS";
                look.bigEye = true;
                look.glowEye = true;
                look.sparkle = true;
            }
            case "Great White Shark" -> {
                // ฉลามขาว: หลังเทา ท้องขาว ครีบหลังสูง เหงือก 3 เส้น ฟันแหลม
                look = new FishLook(28, 5, 0.55, "#6C7884", "#F4F6F8", "#58636E", "#58636E");
                look.tail = "SHARK";
                look.dorsal = "SHARK";
                look.extra = "SHARK_MOUTH";
                look.sparkle = true;
            }

            case "Kraken" -> {
                // ปลาหมึกยักษ์ (บอสทะเล): ลำตัวแดงเข้มมีจุด ตาเหลืองโต หนวด 8 เส้น
                look = new FishLook(18, 5, 0, "#8E2F3E", "#E8A0A0", "#5E1A2A", "#F2C14E");
                look.body = "SQUID";
                look.pattern = "SPOTS";
            }

            // ปลาที่ยังไม่ได้กำหนดรูป
            default -> look = new FishLook(18, 4, 0.4, "#8A97A6", "#DDE3EA", "#6B7785", "#6B7785");
        }

        return look;
    }

    // =================================
    // สร้างตาราง pixel
    // =================================

    private static Color[][] buildFish(FishLook look) {
        // กระเบนรูปร่างต่างจากปลาทั่วไปมาก จึงวาดแยกอีกเมธอด
        if (look.body.equals("RAY")) {
            return buildRay(look);
        }
        // ปลาหมึก (Kraken) ไม่ใช่ปลา ก็วาดแยกอีกเมธอดเหมือนกัน
        if (look.body.equals("SQUID")) {
            return buildSquid(look);
        }

        Color[][] grid = new Color[GRID_H][GRID_W];

        int bodyEnd = BODY_START + look.length;
        double centerX = (BODY_START + bodyEnd) / 2.0;
        double half = look.length / 2.0;

        // ---------- 1. ลำตัว (วงรีที่เรียวไปทางหาง) ----------
        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = BODY_START; gx < bodyEnd; gx++) {
                double nx = (gx + 0.5 - centerX) / half;
                double h = look.height;

                if (nx < 0) {
                    h *= 1 - look.taper * (-nx);
                }

                double dy = gy + 0.5 - CENTER_Y;
                double ny = dy / h;

                if (nx * nx + ny * ny <= 1) {
                    grid[gy][gx] = (dy > h * 0.3) ? look.belly : look.back;
                }
            }
        }

        // โคนหาง เชื่อมลำตัวกับหาง
        for (int gx = BODY_START - 1; gx <= BODY_START + 2; gx++) {
            grid[CENTER_Y - 1][gx] = look.back;
            grid[CENTER_Y][gx] = look.back;
        }

        // แถวบนสุดของลำตัวในแต่ละคอลัมน์ (ใช้วางครีบหลัง)
        int[] topRow = new int[GRID_W];
        int[] bottomRow = new int[GRID_W];

        for (int gx = 0; gx < GRID_W; gx++) {
            topRow[gx] = -1;
            bottomRow[gx] = -1;

            for (int gy = 0; gy < GRID_H; gy++) {
                if (grid[gy][gx] != null) {
                    if (topRow[gx] == -1) {
                        topRow[gx] = gy;
                    }
                    bottomRow[gx] = gy;
                }
            }
        }

        // ---------- 2. ลาย ----------
        applyPattern(grid, look, bodyEnd, centerX, half);

        // ---------- 3. หาง ----------
        drawTail(grid, look);

        // ---------- 4. ครีบ ----------
        drawFins(grid, look, topRow, bottomRow, centerX, half);

        // ---------- 5. หัว ตา ปาก และส่วนพิเศษ ----------
        drawHead(grid, look, bodyEnd, topRow);

        // ---------- 6. เส้นขอบ ----------
        addOutline(grid, shade(look.back, 0.45));

        // ---------- 7. ประกาย (Legendary) ----------
        if (look.sparkle) {
            addSparkles(grid);
        }

        return grid;
    }

    private static void applyPattern(Color[][] grid, FishLook look,
                                     int bodyEnd, double centerX, double half) {

        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = BODY_START; gx < bodyEnd; gx++) {

                if (grid[gy][gx] == null) {
                    continue;
                }

                boolean isBack = grid[gy][gx] == look.back;
                boolean nearHead = gx >= bodyEnd - 5;

                switch (look.pattern) {
                    case "STRIPES" -> {
                        // แถบแนวตั้ง
                        if ((gx - BODY_START) % 4 == 1 && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "SPOTS" -> {
                        // จุดกระจายบนหลัง (สุ่มแบบคงที่จากตำแหน่ง)
                        if (isBack && isSpot(gx, gy) && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "SCALES" -> {
                        // เกล็ดลายตารางหมากรุก
                        if (isBack && (gx + gy) % 2 == 0 && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "PATCHES" -> {
                        // ลายปื้นแบบปลาคาร์ป
                        if (Math.sin(gx * 0.9) + Math.cos(gy * 1.3) > 0.6) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "LATERAL" -> {
                        // เส้นข้างลำตัวแนวนอน
                        if ((gy == CENTER_Y - 1 || gy == CENTER_Y) && gx > BODY_START + 1 && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "SCARS" -> {
                        // แผลเป็นเส้นเฉียงสั้น ๆ สีซีด (ปลาบอสที่ผ่านการต่อสู้มามาก)
                        if (!nearHead && (gx + gy) % 7 == 0 && gx % 5 < 3 && gy < CENTER_Y + 2) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "SCUTES" -> {
                        // แผ่นเกราะเป็นแถวตามลำตัว
                        if (gy == CENTER_Y - 2 && gx % 3 == 0 && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "BARS" -> {
                        // แถบหนาแนวตั้ง กว้าง 2 ช่อง ห่างกัน 6 ช่อง
                        int column = (gx - BODY_START) % 6;
                        if ((column == 2 || column == 3) && !nearHead && gx > BODY_START + 1) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "WAVES" -> {
                        // ลายคลื่นบนหลัง (เลื่อนแถวละนิดด้วย sin)
                        int shift = (int) Math.round(Math.sin(gy * 1.5) * 1.5);
                        if (isBack && (gx + shift) % 3 == 0 && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                    case "ZIGZAG" -> {
                        // เส้นสายฟ้าซิกแซกตามลำตัว (ขึ้นลงทุก 4 ช่อง: 0, 1, 2, 1)
                        int[] zig = {0, 1, 2, 1};
                        int row = CENTER_Y - 2 + zig[gx % 4];
                        if (gy == row && !nearHead) {
                            grid[gy][gx] = look.accent;
                        }
                    }
                }

                // ครึ่งหลังของลำตัวเป็นสีแดง (Arapaima)
                if (look.extra.equals("RED_TAIL") && gx < centerX - half * 0.2) {
                    grid[gy][gx] = ((gx + gy) % 2 == 0) ? look.fin : shade(look.fin, 0.8);
                }
            }
        }

        // เส้นเหงือก
        int gillX = bodyEnd - 6;
        for (int gy = CENTER_Y - 2; gy <= CENTER_Y + 1; gy++) {
            if (grid[gy][gillX] != null) {
                grid[gy][gillX] = shade(grid[gy][gillX], 0.75);
            }
        }
    }

    private static void drawTail(Color[][] grid, FishLook look) {
        for (int d = 1; d <= TAIL_LENGTH; d++) {
            int gx = BODY_START - 1 - d;

            double outer;
            double inner;
            double upperBonus = 0;

            switch (look.tail) {
                case "ROUND" -> {
                    outer = Math.min(3.5, 1 + d * 0.7);
                    inner = -1;
                }
                case "CRESCENT" -> {
                    outer = 1 + d * 1.2;
                    inner = d * 0.8 - 1;
                }
                case "LONG" -> {
                    // หางบนยาวกว่าหางล่าง (ปลาสเตอร์เจียน)
                    outer = 1 + d * 0.6;
                    inner = d * 0.4 - 0.5;
                    upperBonus = d * 0.5;
                }
                case "POINT" -> {
                    // ปลาไหล: ไม่มีแฉก ปลายหางเรียวแหลม
                    outer = Math.max(0.5, 1.4 - d * 0.25);
                    inner = -1;
                }
                case "SHARK" -> {
                    // ฉลาม: คิดแยกบน/ล่างด้านล่าง (ค่านี้ไม่ได้ใช้)
                    outer = 0;
                    inner = 0;
                }
                default -> {
                    // FORK: หางแฉก
                    outer = 1 + d * 0.9;
                    inner = d * 0.5 - 0.5;
                }
            }

            for (int gy = 0; gy < GRID_H; gy++) {
                double dy = gy + 0.5 - CENTER_Y;
                double limit = dy < 0 ? outer + upperBonus : outer;
                boolean inside = Math.abs(dy) <= limit && Math.abs(dy) >= inner;

                if (look.tail.equals("SHARK")) {
                    // หางฉลาม: แฉกบนใหญ่ชี้ขึ้น แฉกล่างเล็ก
                    if (dy < 0) {
                        inside = Math.abs(dy) <= 1 + d * 1.1 && Math.abs(dy) >= d * 0.7 - 1;
                    } else {
                        inside = Math.abs(dy) <= 0.5 + d * 0.45 && Math.abs(dy) >= d * 0.3 - 0.5;
                    }
                }

                if (inside) {
                    grid[gy][gx] = (d == TAIL_LENGTH) ? shade(look.fin, 0.85) : look.fin;
                }
            }
        }
    }

    private static void drawFins(Color[][] grid, FishLook look,
                                 int[] topRow, int[] bottomRow,
                                 double centerX, double half) {

        // ---------- ครีบหลัง ----------
        int start;
        int end;
        int maxHeight;

        switch (look.dorsal) {
            case "LONG" -> {
                start = (int) (centerX - half * 0.6);
                end = (int) (centerX + half * 0.6);
                maxHeight = 2;
            }
            case "SAIL" -> {
                start = (int) (centerX - half * 0.3);
                end = (int) (centerX + half * 0.5);
                maxHeight = 5;
            }
            case "SPIKES" -> {
                start = (int) (centerX - half * 0.8);
                end = (int) (centerX + half * 0.6);
                maxHeight = 3;
            }
            case "RIBBON", "FRINGE" -> {
                // ครีบเตี้ยยาวตลอดหลัง
                start = BODY_START + 2;
                end = (int) (centerX + half) - 5;
                maxHeight = 1;
            }
            case "BELLY" -> {
                // ไม่มีครีบหลัง (มีแต่ครีบยาวใต้ท้อง วาดด้านล่าง)
                start = 0;
                end = -1;
                maxHeight = 0;
            }
            case "SHARK" -> {
                // ครีบหลังฉลาม: สามเหลี่ยมสูง
                start = (int) (centerX - half * 0.1);
                end = (int) (centerX + half * 0.3);
                maxHeight = 4;
            }
            default -> {
                start = (int) (centerX - half * 0.25);
                end = (int) (centerX + half * 0.25);
                maxHeight = 2;
            }
        }

        for (int gx = start; gx <= end; gx++) {
            if (topRow[gx] < 0) {
                continue;
            }

            int finHeight;

            if (look.dorsal.equals("SPIKES")) {
                // หนามสลับสูงต่ำ
                finHeight = (gx % 2 == 0) ? maxHeight : 1;
            } else if (look.dorsal.equals("RIBBON") || look.dorsal.equals("FRINGE")) {
                finHeight = 1;
            } else if (look.dorsal.equals("SHARK")) {
                // ขอบหน้า (ทางหัว) ชัน ค่อย ๆ สูงขึ้นแล้วตกลงเร็ว
                double p = (gx - start) / (double) Math.max(1, end - start);
                finHeight = (int) Math.round(p < 0.75 ? maxHeight * p / 0.75 : maxHeight * (1 - p) / 0.25);
            } else if (look.dorsal.equals("SAIL")) {
                // ครีบใบเรือ สูงด้านหน้า แล้วลาดลง
                double p = (gx - start) / (double) Math.max(1, end - start);
                finHeight = (int) Math.round(maxHeight * (1 - Math.abs(p - 0.7) * 1.2));
            } else {
                double p = (gx - start) / (double) Math.max(1, end - start);
                finHeight = (int) Math.round(maxHeight * (1 - Math.abs(p - 0.5) * 2) + 0.5);
            }

            for (int i = 1; i <= finHeight; i++) {
                set(grid, gx, topRow[gx] - i, look.fin);
            }
        }

        // ---------- ครีบยาวใต้ท้อง (ปลาไหลไฟฟ้า / ปลาลิ้นหมา / ปลาช่อน) ----------
        if (look.dorsal.equals("BELLY") || look.dorsal.equals("FRINGE")) {
            int ribbonEnd = (int) (centerX + half * 0.5);
            for (int gx = BODY_START + 2; gx <= ribbonEnd; gx++) {
                if (bottomRow[gx] >= 0) {
                    set(grid, gx, bottomRow[gx] + 1, look.fin);
                }
            }
        }

        // ---------- หนามรอบตัว (ปลาปักเป้า) ----------
        if (look.extra.equals("SPINES")) {
            int bodyEnd = (int) (centerX + half);
            for (int gx = BODY_START + 1; gx < bodyEnd - 1; gx += 2) {
                if (topRow[gx] >= 0) {
                    set(grid, gx, topRow[gx] - 1, look.accent);
                    set(grid, gx, bottomRow[gx] + 1, look.accent);
                }
            }
        }

        // ---------- ครีบท้อง ----------
        int bellyFinX = (int) (centerX - half * 0.35);
        if (bottomRow[bellyFinX] >= 0) {
            set(grid, bellyFinX, bottomRow[bellyFinX] + 1, look.fin);
            set(grid, bellyFinX + 1, bottomRow[bellyFinX + 1] + 1, look.fin);
            set(grid, bellyFinX - 1, bottomRow[bellyFinX - 1] + 2, look.fin);
        }

        // ---------- ครีบอก (อยู่บนลำตัว หลังเหงือก) ----------
        int pecX = (int) (centerX + half * 0.25);
        set(grid, pecX, CENTER_Y + 1, look.fin);
        set(grid, pecX - 1, CENTER_Y + 1, look.fin);
        set(grid, pecX - 2, CENTER_Y + 2, look.fin);
    }

    private static void drawHead(Color[][] grid, FishLook look, int bodyEnd, int[] topRow) {
        int eyeX = bodyEnd - 4;
        int eyeY = CENTER_Y - 2;

        Color eyeColor = look.glowEye ? Color.web("#FF4D4D") : Color.BLACK;

        // ตา (ฉลามหัวค้อน ตาอยู่ที่ปลายค้อน วาดใน extra "HAMMER" แทน)
        boolean normalEye = !look.extra.equals("HAMMER");

        if (normalEye && look.bigEye) {
            set(grid, eyeX, eyeY, Color.WHITE);
            set(grid, eyeX + 1, eyeY, eyeColor);
            set(grid, eyeX, eyeY + 1, eyeColor);
            set(grid, eyeX + 1, eyeY + 1, eyeColor);
        } else if (normalEye) {
            set(grid, eyeX, eyeY, eyeColor);
        }

        if (look.glowEye && normalEye) {
            set(grid, eyeX - 1, eyeY, Color.web("#FFD966"));
        }

        // ปาก
        set(grid, bodyEnd - 1, CENTER_Y, shade(look.back, 0.5));

        Color dark = shade(look.back, 0.5);

        switch (look.extra) {
            case "WHISKERS" -> {
                // หนวด
                set(grid, bodyEnd, CENTER_Y + 1, dark);
                set(grid, bodyEnd + 1, CENTER_Y + 2, dark);
                set(grid, bodyEnd + 2, CENTER_Y + 3, dark);
                set(grid, bodyEnd - 2, CENTER_Y + 3, dark);
                set(grid, bodyEnd - 2, CENTER_Y + 4, dark);
            }
            case "LONG_WHISKERS" -> {
                // หนวดยาว 3 เส้น (Old Whiskers)
                for (int i = 0; i < 7; i++) {
                    // เส้นกลาง: ยื่นไปข้างหน้า ค่อย ๆ ห้อยลง
                    set(grid, bodyEnd + i, CENTER_Y + 1 + i / 3, dark);
                    // เส้นล่าง: ห้อยลงเฉียง ๆ ใต้คาง
                    set(grid, bodyEnd - 1 + i / 2, CENTER_Y + 3 + i, dark);
                }
                for (int i = 0; i < 5; i++) {
                    // เส้นบน: สั้น ชี้ขึ้นไปข้างหน้า
                    set(grid, bodyEnd + i, CENTER_Y - 1 - i / 2, dark);
                }
            }
            case "BILL" -> {
                // จะงอยปากยาว (ปลากระโทงดาบ)
                for (int i = 0; i < 8; i++) {
                    set(grid, bodyEnd + i, CENTER_Y - 1, shade(look.back, 0.8));
                }
            }
            case "SNOUT" -> {
                // ปากยาวมีฟัน (ปลาการ์)
                for (int i = 0; i < 6; i++) {
                    set(grid, bodyEnd + i, CENTER_Y - 1, look.back);
                    set(grid, bodyEnd + i, CENTER_Y, (i % 2 == 0) ? Color.WHITE : look.belly);
                }
            }
            case "JAWS" -> {
                // ปากใหญ่อ้ากว้าง มีเขี้ยว
                for (int gx = bodyEnd - 5; gx < bodyEnd + 1; gx++) {
                    set(grid, gx, CENTER_Y, Color.web("#5A0F1E"));
                    set(grid, gx, CENTER_Y + 1, Color.web("#5A0F1E"));
                }
                for (int gx = bodyEnd - 5; gx < bodyEnd + 1; gx += 2) {
                    set(grid, gx, CENTER_Y, Color.WHITE);
                    set(grid, gx + 1, CENTER_Y + 1, Color.WHITE);
                }
            }
            case "EAR_SPOT" -> {
                // จุดดำข้างแก้ม (ปลาบลูกิลล์)
                set(grid, bodyEnd - 7, CENTER_Y - 1, Color.web("#1B2A3A"));
                set(grid, bodyEnd - 7, CENTER_Y, Color.web("#1B2A3A"));
            }
            case "HAMMER" -> {
                // หัวค้อน: แท่งแนวตั้ง 2 ช่อง ยื่นขึ้นลงจากหัว ตาอยู่ปลายทั้งสองข้าง
                for (int gy = CENTER_Y - 5; gy <= CENTER_Y + 4; gy++) {
                    set(grid, bodyEnd - 2, gy, look.back);
                    set(grid, bodyEnd - 1, gy, (gy > CENTER_Y) ? look.belly : look.back);
                }
                set(grid, bodyEnd - 1, CENTER_Y - 5, Color.BLACK);
                set(grid, bodyEnd - 1, CENTER_Y + 4, Color.BLACK);
                drawGills(grid, bodyEnd - 6, dark);
            }
            case "SHARK_MOUTH" -> {
                // ฉลามขาว: เหงือก 3 เส้น + ปากมีฟันขาว
                drawGills(grid, bodyEnd - 7, dark);
                for (int gx = bodyEnd - 5; gx < bodyEnd; gx++) {
                    set(grid, gx, CENTER_Y + 1, Color.web("#5A0F1E"));
                }
                for (int gx = bodyEnd - 5; gx < bodyEnd; gx += 2) {
                    set(grid, gx, CENTER_Y + 1, Color.WHITE);
                }
            }
            case "TWO_EYES" -> {
                // ปลาลิ้นหมา: ตาทั้งสองข้างอยู่ด้านบนของหัว
                set(grid, eyeX - 2, eyeY - 1, Color.BLACK);
                set(grid, eyeX - 2, eyeY - 2, Color.WHITE);
            }
            case "TAIL_SPOT" -> {
                // จุดตาที่โคนหาง (ปลากะพงนกยูง): วงทองล้อมจุดดำ
                for (int gx = BODY_START + 1; gx <= BODY_START + 3; gx++) {
                    for (int gy = CENTER_Y - 2; gy <= CENTER_Y; gy++) {
                        if (grid[gy][gx] != null) {
                            grid[gy][gx] = Color.web("#F2C14E");
                        }
                    }
                }
                set(grid, BODY_START + 2, CENTER_Y - 1, Color.BLACK);
            }
            case "CHIN_BARBELS" -> {
                // หนวดคู่ที่คาง ชี้ไปข้างหน้า (ปลาอะโรวาน่า)
                set(grid, bodyEnd, CENTER_Y + 1, look.fin);
                set(grid, bodyEnd + 1, CENTER_Y + 1, look.fin);
                set(grid, bodyEnd + 2, CENTER_Y, look.fin);
            }
            case "CREST" -> {
                // หงอนสีแดงบนหัว (ปลาออร์)
                int crestX = bodyEnd - 4;
                int top = topRow[crestX];
                for (int i = 1; i <= 4; i++) {
                    set(grid, crestX - i / 2, top - i, look.fin);
                    set(grid, crestX - 2 - i / 2, top - i + 1, look.fin);
                }
            }
            case "HORN" -> {
                // เขามังกร
                int hornX = bodyEnd - 5;
                int top = topRow[hornX];
                set(grid, hornX, top - 1, look.fin);
                set(grid, hornX - 1, top - 2, look.fin);
                set(grid, hornX - 2, top - 3, look.fin);
                set(grid, bodyEnd, CENTER_Y + 1, look.fin);
                set(grid, bodyEnd + 1, CENTER_Y + 2, look.fin);
            }
        }
    }

    /**
     * เหงือกฉลาม 3 เส้นแนวตั้ง เริ่มที่คอลัมน์ startX แล้วไล่ไปทางหาง
     */
    private static void drawGills(Color[][] grid, int startX, Color color) {
        for (int i = 0; i < 3; i++) {
            int gx = startX - i * 2;
            for (int gy = CENTER_Y - 2; gy <= CENTER_Y; gy++) {
                if (grid[gy][gx] != null) {
                    grid[gy][gx] = color;
                }
            }
        }
    }

    /**
     * กระเบน (มองจากด้านบน): ตัวแบนเกือบกลม ปีกกว้าง หางยาวเรียวไปทางซ้าย
     * ใช้สมการ |x|^1.5 + |y|^1.5 &lt;= 1 ได้รูปกลมที่มีมุมแหลมเล็กน้อยแบบกระเบน
     */
    private static Color[][] buildRay(FishLook look) {
        Color[][] grid = new Color[GRID_H][GRID_W];

        double rx = look.length / 2.0;    // ครึ่งความกว้างของตัว
        double ry = look.height;           // ครึ่งความสูงของตัว
        double cx = GRID_W - rx - 4;       // ตัวอยู่ด้านขวา เว้นที่ให้หางด้านซ้าย

        // ---------- ตัว ----------
        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                double nx = Math.abs(gx + 0.5 - cx) / rx;
                double ny = Math.abs(gy + 0.5 - CENTER_Y) / ry;
                double value = Math.pow(nx, 1.5) + Math.pow(ny, 1.5);

                if (value <= 1) {
                    if (value > 0.8) {
                        grid[gy][gx] = look.fin;           // ขอบปีกสีเข้ม
                    } else if (look.pattern.equals("SPOTS") && isSpot(gx, gy)) {
                        grid[gy][gx] = look.accent;        // จุดลายบนหลัง
                    } else {
                        grid[gy][gx] = look.back;
                    }
                }
            }
        }

        // ---------- หางยาวเรียว + เงี่ยง ----------
        int tailStart = (int) (cx - rx);
        for (int gx = 1; gx <= tailStart; gx++) {
            set(grid, gx, CENTER_Y, look.fin);
        }
        set(grid, tailStart - 3, CENTER_Y - 1, look.belly);
        set(grid, tailStart - 4, CENTER_Y - 1, look.belly);

        // ---------- ตา 2 ข้าง (ด้านหน้า) ----------
        int eyeX = (int) (cx + rx * 0.35);
        set(grid, eyeX, CENTER_Y - 2, Color.BLACK);
        set(grid, eyeX, CENTER_Y + 1, Color.BLACK);
        set(grid, eyeX + 1, CENTER_Y - 2, Color.WHITE);
        set(grid, eyeX + 1, CENTER_Y + 1, Color.WHITE);

        addOutline(grid, shade(look.back, 0.45));

        if (look.sparkle) {
            addSparkles(grid);
        }
        return grid;
    }

    /**
     * ปลาหมึกมองจากด้านข้าง: ลำตัว (mantle) อยู่ขวา ปลายแหลมมีครีบ
     * หัว + ตาโตอยู่กลาง และหนวด 8 เส้นลากไปทางซ้าย (2 เส้นยาวมีปลายใหญ่)
     */
    private static Color[][] buildSquid(FishLook look) {
        Color[][] grid = new Color[GRID_H][GRID_W];

        double rx = look.length / 2.0;    // ครึ่งความยาวลำตัว
        double ry = look.height;           // ครึ่งความสูงลำตัว
        double cx = GRID_W - rx - 3;       // ลำตัวอยู่ด้านขวา

        // ---------- ลำตัว: วงรีที่เรียวแหลมไปทางขวา ----------
        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                double nx = (gx + 0.5 - cx) / rx;
                double h = ry;
                if (nx > 0) {
                    h *= 1 - 0.55 * nx;    // ยิ่งไปทางขวายิ่งแคบ
                }
                double dy = gy + 0.5 - CENTER_Y;

                if (nx * nx + (dy / h) * (dy / h) <= 1) {
                    boolean spot = (gx * 5 + gy * 7) % 9 == 0 && dy < h * 0.35;
                    if (look.pattern.equals("SPOTS") && spot) {
                        grid[gy][gx] = look.belly;         // จุดสีอ่อนกระจายบนหลัง
                    } else {
                        grid[gy][gx] = (dy > h * 0.35) ? look.belly : look.back;
                    }
                }
            }
        }

        // ---------- ครีบสามเหลี่ยมที่ปลายลำตัว ----------
        int tipX = (int) (cx + rx);
        for (int i = 0; i < 4; i++) {
            set(grid, tipX - i, CENTER_Y - 2 - i, look.fin);
            set(grid, tipX - i, CENTER_Y + 1 + i, look.fin);
            set(grid, tipX - i - 1, CENTER_Y - 2 - i, look.fin);
            set(grid, tipX - i - 1, CENTER_Y + 1 + i, look.fin);
        }

        // ---------- หัว (ต่อจากลำตัวทางซ้าย) ----------
        int headX = (int) (cx - rx);
        for (int gx = headX - 3; gx <= headX + 1; gx++) {
            for (int gy = CENTER_Y - 3; gy <= CENTER_Y + 3; gy++) {
                set(grid, gx, gy, look.back);
            }
        }

        // ตาโตสีเหลือง + ตาดำ
        set(grid, headX - 1, CENTER_Y - 2, look.accent);
        set(grid, headX, CENTER_Y - 2, look.accent);
        set(grid, headX - 1, CENTER_Y - 1, look.accent);
        set(grid, headX, CENTER_Y - 1, Color.BLACK);

        // ---------- หนวด 8 เส้น โค้งเป็นคลื่น กางออกทางซ้าย ----------
        int tentacleStart = headX - 4;
        for (int i = 0; i < 8; i++) {
            boolean longArm = (i == 2 || i == 5);        // หนวดยาว 2 เส้น
            int tentacleEnd = longArm ? 1 : 5;
            double startY = CENTER_Y - 3 + i;

            for (int gx = tentacleStart; gx >= tentacleEnd; gx--) {
                double distance = tentacleStart - gx;
                double spread = (i - 3.5) * distance / 8.0;        // กางออกเมื่อยาวขึ้น
                double wave = Math.sin(distance * 0.6 + i) * 1.1;
                int gy = (int) Math.round(startY + spread + wave);

                Color color = (i % 2 == 0) ? look.back : look.fin;
                // ปุ่มดูดสีอ่อน ทุก 3 ช่อง
                if ((int) distance % 3 == 2) {
                    color = look.belly;
                }
                set(grid, gx, gy, color);
            }

            // หนวดยาวมีปลายใหญ่ (ไว้จับเหยื่อ)
            if (longArm) {
                int tipY = (int) Math.round(startY + (i - 3.5) * (tentacleStart - 1) / 8.0
                        + Math.sin((tentacleStart - 1) * 0.6 + i) * 1.1);
                set(grid, 1, tipY - 1, look.fin);
                set(grid, 2, tipY - 1, look.fin);
                set(grid, 1, tipY + 1, look.fin);
                set(grid, 2, tipY + 1, look.fin);
            }
        }

        addOutline(grid, shade(look.back, 0.45));

        if (look.sparkle) {
            addSparkles(grid);
        }
        return grid;
    }

    /**
     * ใส่เส้นขอบสีเข้มรอบช่องที่มีสี
     */
    private static void addOutline(Color[][] grid, Color outline) {
        boolean[][] filled = new boolean[GRID_H][GRID_W];

        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                filled[gy][gx] = grid[gy][gx] != null;
            }
        }

        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                if (filled[gy][gx]) {
                    continue;
                }

                boolean touching =
                        isFilled(filled, gx - 1, gy) || isFilled(filled, gx + 1, gy)
                                || isFilled(filled, gx, gy - 1) || isFilled(filled, gx, gy + 1);

                if (touching) {
                    grid[gy][gx] = outline;
                }
            }
        }
    }

    private static void addSparkles(Color[][] grid) {
        Color gold = Color.web("#FFE066");
        int[][] stars = {{3, 3}, {40, 4}, {38, 16}, {6, 16}};

        for (int[] star : stars) {
            int sx = star[0];
            int sy = star[1];

            if (grid[sy][sx] == null) {
                set(grid, sx, sy, Color.WHITE);
                setIfEmpty(grid, sx - 1, sy, gold);
                setIfEmpty(grid, sx + 1, sy, gold);
                setIfEmpty(grid, sx, sy - 1, gold);
                setIfEmpty(grid, sx, sy + 1, gold);
            }
        }
    }

    // =================================
    // ตัวช่วย
    // =================================

    /**
     * ตำแหน่งจุดลายแบบสุ่มที่คงที่ (ได้ผลเหมือนเดิมทุกครั้ง)
     */
    private static boolean isSpot(int gx, int gy) {
        int hash = (gx * 92821 + gy * 68917) % 97;
        return hash % 5 == 0;
    }

    private static void set(Color[][] grid, int gx, int gy, Color color) {
        if (gx >= 0 && gx < GRID_W && gy >= 0 && gy < GRID_H) {
            grid[gy][gx] = color;
        }
    }

    private static void setIfEmpty(Color[][] grid, int gx, int gy, Color color) {
        if (gx >= 0 && gx < GRID_W && gy >= 0 && gy < GRID_H && grid[gy][gx] == null) {
            grid[gy][gx] = color;
        }
    }

    private static boolean isFilled(boolean[][] filled, int gx, int gy) {
        return gx >= 0 && gx < GRID_W && gy >= 0 && gy < GRID_H && filled[gy][gx];
    }

    /**
     * ทำให้สีเข้มขึ้น (factor &lt; 1)
     */
    private static Color shade(Color color, double factor) {
        return Color.color(
                color.getRed() * factor,
                color.getGreen() * factor,
                color.getBlue() * factor,
                1.0
        );
    }
}
