package screen.art;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * รูปไอคอนเหยื่อ อุปกรณ์ ของแปลกที่ตกได้ (ขยะ หีบสมบัติ) อาหาร และเครื่องปรุง แบบ Pixel Art ขนาด 16 x 16 ช่อง
 *
 * รูปแต่ละรูปเขียนเป็นข้อความ 16 บรรทัด บรรทัดละ 16 ตัวอักษร
 * - ตัวอักษร 1 ตัว = pixel 1 ช่อง
 * - '.' = ช่องว่าง (โปร่งใส)
 * - ตัวอักษรอื่น = สีตามตาราง palette ในบรรทัดแรก เช่น "K#2B2B33" แปลว่า K คือสี #2B2B33
 */
public final class ItemArt {

    public static final int SIZE = 16;

    // สีกรอบตามเลเวลอุปกรณ์: ไม้ ทองแดง เงิน ทอง เพชร
    private static final String[] LEVEL_COLORS = {
            "#8E6234", "#C47A3A", "#B8C2CC", "#FFD966", "#7FE0FF"
    };

    private ItemArt() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    /** สร้าง Canvas ไอคอนเหยื่อหรืออุปกรณ์ */
    public static Canvas createCanvas(String itemName, double pixelSize) {
        Canvas canvas = new Canvas(SIZE * pixelSize, SIZE * pixelSize);
        draw(canvas.getGraphicsContext2D(), itemName, 0, 0, pixelSize);
        return canvas;
    }

    /** ไอคอนอุปกรณ์พร้อมกรอบสีตามเลเวล (Lv.1 ไม้ ... Lv.5 เพชร) */
    public static Canvas createEquipmentCanvas(String itemName, int level, double pixelSize) {
        double frame = 2 * pixelSize;
        double size = SIZE * pixelSize + frame * 2;

        Canvas canvas = new Canvas(size, size);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        int index = Math.max(0, Math.min(LEVEL_COLORS.length - 1, level - 1));

        gc.setFill(Color.web(LEVEL_COLORS[index]));
        gc.fillRoundRect(0, 0, size, size, 10, 10);

        gc.setFill(Color.web("#3A2614"));
        gc.fillRoundRect(pixelSize, pixelSize, size - pixelSize * 2, size - pixelSize * 2, 8, 8);

        draw(gc, itemName, frame, frame, pixelSize);
        return canvas;
    }

    /** มีรูปไอคอนของชื่อนี้ไหม (ใช้แยกว่าของที่ชูเป็นของแปลก ไม่ใช่ปลา) */
    public static boolean hasIcon(String itemName) {
        return getIcon(itemName) != null;
    }

    /** วาดไอคอนที่ตำแหน่ง (x, y) */
    public static void draw(GraphicsContext gc, String itemName,
                            double x, double y, double pixelSize) {

        String[] icon = getIcon(itemName);
        if (icon == null) {
            return;
        }

        String palette = icon[0];

        // บรรทัดที่ 1 คือ palette, บรรทัดที่ 2-17 คือรูป
        for (int row = 0; row < SIZE; row++) {
            String line = icon[row + 1];

            for (int col = 0; col < SIZE; col++) {
                char key = line.charAt(col);

                if (key == '.') {
                    continue;
                }

                Color color = findColor(palette, key);
                if (color != null) {
                    gc.setFill(color);
                    gc.fillRect(x + col * pixelSize, y + row * pixelSize, pixelSize, pixelSize);
                }
            }
        }
    }

    /** หาสีของตัวอักษรจาก palette เช่น palette "K#2B2B33 S#B8C2CC" และ key 'S' ได้สี #B8C2CC */
    private static Color findColor(String palette, char key) {
        for (String entry : palette.split(" ")) {
            if (entry.charAt(0) == key) {
                return Color.web(entry.substring(1));
            }
        }
        return null;
    }

    private static String[] getIcon(String itemName) {
        if (itemName.equals("Bare Hook")) {
            return new String[]{
                    "K#2B2B33 S#B8C2CC W#FFFFFF",
                    "................",
                    ".......KKK......",
                    "......KWSK......",
                    "......KSKK......",
                    "......KSK.......",
                    "......KSK.......",
                    "......KSK.......",
                    "......KSK.......",
                    "..KK..KSK.......",
                    ".KSK..KSK.......",
                    ".KSK..KSK.......",
                    ".KSSK.KSK.......",
                    "..KSSKSSK.......",
                    "...KSSSK........",
                    "....KKK.........",
                    "................"
            };
        } else if (itemName.equals("Basic Bait")) {
            return new String[]{
                    "K#5A1E2E P#E88AA0 D#C0607A",
                    "................",
                    "................",
                    "..........KKK...",
                    ".........KPPPK..",
                    "........KPDKPK..",
                    "...KKK..KPK.KK..",
                    "..KPPPK.KPK.....",
                    ".KPDKPPKKPK.....",
                    ".KPK.KPPPDK.....",
                    ".KPK..KPPPK.....",
                    ".KPPK..KKK......",
                    "..KPPK..........",
                    "...KPPKKK.......",
                    "....KPPPPK......",
                    ".....KKKK.......",
                    "................"
            };
        } else if (itemName.equals("Quality Bait")) {
            return new String[]{
                    "K#6B2E0E O#F2994A L#FFC48A E#000000 R#C0504D",
                    "................",
                    "..R.............",
                    "...R..KKKK......",
                    "....RKOOOOKK....",
                    "....KEOLLOOOK...",
                    "...KOOOLLLOOOK..",
                    "...KOOKOOOKOOK..",
                    "....KKOLLLOOOK..",
                    "......KOOKOOK...",
                    ".......KOOOK....",
                    "......KOLOK.....",
                    ".....KOOOK......",
                    "....KLOLK.......",
                    "...KLLLK........",
                    "....KKK.........",
                    "................"
            };
        } else if (itemName.equals("Premium Bait")) {
            return new String[]{
                    "K#1B2A3A B#3393C2 S#D7E2EA W#FFFFFF R#E53935",
                    "................",
                    "................",
                    "................",
                    "......KKKKKK....",
                    "....KKBBBBBBKK..",
                    "...KBBBBBBBWRBK.",
                    "..KSSSSSSSSSSSK.",
                    "KKSSSSSSSSSSSK..",
                    "K.KKSSSSSSKKK...",
                    "....KKKKKKK.....",
                    "......K...K.....",
                    ".....KSK.KSK....",
                    ".....KSK.KSK....",
                    "......KSSK......",
                    ".......KK.......",
                    "................"
            };
        } else if (itemName.equals("Legendary Bait")) {
            return new String[]{
                    "K#7A4A00 G#F2B630 Y#FFD966 W#FFFFFF R#E53935",
                    "..W.........Y...",
                    ".WYW.......YWY..",
                    "..W.....KK..Y...",
                    "......KKGGKK....",
                    "....KKGGYYGGK...",
                    "...KGGYYYYWRGK..",
                    "..KYYYYYYYYYYK..",
                    "KKYYYYYYYYYYK...",
                    "K.KKGGYYGGKK....",
                    "....KKKKKK......",
                    "......K..K....W.",
                    ".....KYK.KYK.WYW",
                    ".....KYK.KYK..W.",
                    "..Y...KYYK......",
                    ".YWY...KK.......",
                    "..Y............."
            };
        } else if (itemName.equals("Fishing Rod")) {
            return new String[]{
                    "K#3B2414 W#9C6B3C C#D9B07A M#7D8794 G#C9D1D9 L#FFFFFF R#E53935",
                    "...............K",
                    "..............KL",
                    ".............KWK",
                    "............KWK.",
                    "...........KWK.L",
                    "..........KWK..L",
                    ".........KWK...L",
                    "........KWK....L",
                    ".......KWK.....L",
                    "......KCCK.....L",
                    ".....KCCK.....RL",
                    "...MMKCK......WR",
                    "...MGMK.........",
                    "..KCMMK.........",
                    ".KCCK...........",
                    ".KK............."
            };
        } else if (itemName.equals("Reel")) {
            return new String[]{
                    "K#2B2B33 M#7D8794 G#B8C2CC B#4FB3D9 S#FFFFFF C#D9B07A",
                    "................",
                    "................",
                    ".....KKKKK......",
                    "....KMMMMMK.....",
                    "...KMGGGGGMK....",
                    "..KMGBBBBBGMK...",
                    "..KMGBKKKBGMK...",
                    "..KMGBKSKBGMKKK.",
                    "..KMGBKKKBGMKCK.",
                    "..KMGBBBBBGMKKK.",
                    "...KMGGGGGMK....",
                    "....KMMMMMK.....",
                    ".....KKMKK......",
                    "......KMK.......",
                    "....KKKMKKK.....",
                    "....KMMMMMK....."
            };
        } else if (itemName.equals("Fishing Line")) {
            return new String[]{
                    "K#3B2414 W#A0703C B#3393C2 L#BFE6F7",
                    "................",
                    "................",
                    "...KKKKKKKKKK...",
                    "...KWWWWWWWWK...",
                    "....KBBBBBBK....",
                    "....KBLBBLBK....",
                    "....KBBBBBBK....",
                    "....KBLBBLBK....",
                    "....KBBBBBBK....",
                    "....KBLBBLBK....",
                    "....KBBBBBBK.L..",
                    "...KWWWWWWWWKL..",
                    "...KKKKKKKKKK.L.",
                    "..............L.",
                    "...............L",
                    "................"
            };
        } else if (itemName.equals("Old Boot")) {
            // ขยะ: รองเท้าบู๊ตหนังเก่า มีตะไคร่น้ำเกาะ
            return new String[]{
                    "K#2B1D17 B#7A4A2A L#9C6B3C S#4A3020 G#5E8C4A",
                    "................",
                    "....KKKKK.......",
                    "....KLBBK.......",
                    "....KLBBK.......",
                    "....KLBBK.......",
                    "....KLBBK.......",
                    "....KLBBK.......",
                    "....KLBBKG......",
                    "....KLBBBKK.....",
                    "....KLBBBBBKK...",
                    "....KLBBBBBBBK..",
                    "....KLBBBBBBBBK.",
                    "....KSSSSSSSSSK.",
                    "....KKKKKKKKKKK.",
                    "......G.....G...",
                    "................"
            };
        } else if (itemName.equals("Tin Can")) {
            // ขยะ: กระป๋องบุบ ๆ ฉลากสีแดง
            return new String[]{
                    "K#2B2B33 M#8C96A0 G#C9D1D9 R#C0392B W#FFF4D6 D#5E6670",
                    "................",
                    "................",
                    "....KKKKKKK.....",
                    "...KGGGGGGGK....",
                    "...KMKKKKKMK....",
                    "...KMGGGGGMK....",
                    "...KRRRRRRRK....",
                    "...KRWWRRWRK....",
                    "...KRRWWRRRK....",
                    "...KRRRRRRRK....",
                    "...KMGGDGGMK....",
                    "...KMGDGGGMK....",
                    "...KMGGGGGMK....",
                    "....KKKKKKK.....",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Seaweed")) {
            // ขยะ (เก็บไว้ทำอาหาร): สาหร่ายเส้นยาวพลิ้ว ๆ
            return new String[]{
                    "K#1E4A2A G#3FA34D L#7BD67B",
                    "................",
                    "......K.........",
                    ".....KGK....K...",
                    ".....KLK...KGK..",
                    "....KGK....KLK..",
                    "....KLGK..KGK...",
                    ".....KLK..KLK...",
                    "..K..KGK.KGK....",
                    ".KGK.KLGKKLK....",
                    ".KLK..KGKGK.....",
                    "..KGK.KLKLK.....",
                    "..KLGKKGKGK.....",
                    "...KLGKLGK......",
                    "....KGLGK.......",
                    ".....KKK........",
                    "................"
            };
        } else if (itemName.equals("Treasure Chest")) {
            // หีบสมบัติ: ไม้ คาดแถบทอง มีแม่กุญแจตรงกลาง
            return new String[]{
                    "K#2B1D17 W#8E5A2B L#B07A3E Y#FFD34D O#C9962B",
                    "................",
                    "................",
                    "...KKKKKKKKKK...",
                    "..KLLLLLLLLLLK..",
                    "..KWYWWWWWWYWK..",
                    "..KWYWWWWWWYWK..",
                    "..KYYYYYYYYYYK..",
                    "..KKKKKYYKKKKK..",
                    "..KWYWWYOYWYWK..",
                    "..KLYLLKYKLYLK..",
                    "..KWYWWWWWWYWK..",
                    "..KLYLLLLLLYLK..",
                    "..KWYWWWWWWYWK..",
                    "..KKKKKKKKKKKK..",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Grilled Fish")) {
            // อาหาร: ปลาย่างเสียบไม้ สีเหลืองทอง มีรอยย่าง
            return new String[]{
                    "K#2B1D17 G#E0A23A D#A8641E L#F2C66B S#8E6234 E#FFFFFF",
                    "................",
                    "................",
                    "................",
                    "................",
                    "....KKKKKKK..K..",
                    "...KGGDGGDGK.KK.",
                    "..KGLGDGLDGGKGK.",
                    "SSKEKGDGGDGGGGKS",
                    "SSKGGGDGGDGGGGKS",
                    "..KGGGDGGDGGKGK.",
                    "...KGGDGGDGK.KK.",
                    "....KKKKKKK..K..",
                    "................",
                    "................",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Fish Soup")) {
            // อาหาร: ชามซุปปลา มีไอร้อนลอยขึ้น
            return new String[]{
                    "K#2B1D17 B#C47A3A b#8E5A2B W#F4E3B5 O#E0A23A G#3FA34D S#D8E0E8",
                    "................",
                    ".....S....S.....",
                    "......S....S....",
                    ".....S....S.....",
                    "................",
                    "..KKKKKKKKKKKK..",
                    ".KWWOWWGWWOWWWK.",
                    ".KBWWWWOWWGWWBK.",
                    ".KBBBBBBBBBBBBK.",
                    "..KBBBBBBBBBBK..",
                    "..KbBBBBBBBBbK..",
                    "...KbBBBBBBbK...",
                    "....KKbbbbKK....",
                    ".....KKKKKK.....",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Fish Steak")) {
            // อาหาร: สเต๊กปลาชิ้นหนา โรยพริกไทย บนจาน
            return new String[]{
                    "K#2B1D17 P#E8E2C8 p#B8B0A0 R#D9825B r#B05A3A Y#F2C66B D#3A2614",
                    "................",
                    "................",
                    "................",
                    ".....KKKKKK.....",
                    "...KKRRRRRRKK...",
                    "..KRRYRRDRRRRK..",
                    "..KRRRRRRRYRDK..",
                    "..KrRDRRRRRRrK..",
                    "...KrrRRRDrrK...",
                    "....KKrrrrKK....",
                    "..pPPKKKKKKPPp..",
                    ".pPPPPPPPPPPPPp.",
                    "..ppPPPPPPPPpp..",
                    "....pppppppp....",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Seafood Feast")) {
            // อาหาร: ถาดใหญ่ ปลาย่างทั้งตัว กุ้ง และมะนาว
            return new String[]{
                    "K#2B1D17 P#C9962B p#8E6234 G#E0A23A W#F4E3B5 R#E8562A L#FFE680",
                    "................",
                    "................",
                    ".....KKKKKK.....",
                    "...KKGGGGGGKK.K.",
                    "..KGGWGGGGGGGKK.",
                    "..KGGGGGGGGGGKK.",
                    "...KKGGGGGGKK.K.",
                    ".RR..KKKKKK.LL..",
                    "RRRR........LLL.",
                    ".RR.........LL..",
                    ".KKKKKKKKKKKKKK.",
                    "KPPPPPPPPPPPPPPK",
                    "KpPPPPPPPPPPPPpK",
                    ".KppppppppppppK.",
                    "..KKKKKKKKKKKK..",
                    "................"
            };
        } else if (itemName.equals("Seaweed Snack")) {
            // อาหาร: ข้าวห่อสาหร่าย 2 ชิ้น
            return new String[]{
                    "K#1E4A2A G#3FA34D W#F4F0E0 O#E0A23A",
                    "................",
                    "................",
                    "................",
                    "................",
                    "..KKKK....KKKK..",
                    ".KGGGGK..KGGGGK.",
                    "KGWWWWGKKGWWWWGK",
                    "KGWOOWGKKGWOOWGK",
                    "KGWOOWGKKGWOOWGK",
                    "KGWWWWGKKGWWWWGK",
                    ".KGGGGK..KGGGGK.",
                    "..KKKK....KKKK..",
                    "................",
                    "................",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Herbs")) {
            // เครื่องปรุง: ช่อสมุนไพรมัดเชือก
            return new String[]{
                    "K#1E4A2A G#3FA34D L#7BD67B T#C47A3A",
                    "................",
                    "....K.....K.....",
                    "...KLK...KLK....",
                    "...KGK.K.KGK....",
                    "..KLGKKLKKGLK...",
                    "..KGGLKGKLGGK...",
                    "...KGGKLKGGK....",
                    "....KGLGLGK.....",
                    ".....KGGGK......",
                    "......KTK.......",
                    "......KTK.......",
                    ".....KTTTK......",
                    "......KGK.......",
                    "......KGK.......",
                    ".......K........",
                    "................"
            };
        } else if (itemName.equals("Salt & Pepper")) {
            // เครื่องปรุง: ขวดเกลือ (ขาว) กับขวดพริกไทย (เทาเข้ม)
            return new String[]{
                    "K#2B2B33 W#F4F4F4 w#C8C8D0 D#5A5A62 d#3A3A42 S#B8C2CC",
                    "................",
                    "................",
                    "................",
                    "..KSSK....KSSK..",
                    "..KSSK....KSSK..",
                    ".KWWWWK..KDDDDK.",
                    ".KWKWWK..KDWDDK.",
                    ".KWWWWK..KDDDDK.",
                    ".KWwWWK..KDdDDK.",
                    ".KWWWWK..KDDDDK.",
                    ".KWwWWK..KDdDDK.",
                    ".KWWWWK..KDDDDK.",
                    ".KwwwwK..KddddK.",
                    ".KKKKKK..KKKKKK.",
                    "................",
                    "................"
            };
        } else if (itemName.equals("Spice Box")) {
            // เครื่องปรุง: กล่องไม้ใส่เครื่องเทศ 4 สี
            return new String[]{
                    "K#2B1D17 W#8E5A2B L#B07A3A R#D9452B Y#E8B02A O#C9702B G#6B8E23",
                    "................",
                    "................",
                    "................",
                    "..KKKKKKKKKKKKK.",
                    "..KLLLLLLLLLLLK.",
                    "..KKKKKKKKKKKKK.",
                    "..KRRKYYKOOKGGK.",
                    "..KRRKYYKOOKGGK.",
                    "..KWWKWWKWWKWWK.",
                    "..KWWWWWWWWWWWK.",
                    "..KWWWLLLLLWWWK.",
                    "..KWWWWWWWWWWWK.",
                    "..KKKKKKKKKKKKK.",
                    "................",
                    "................",
                    "................"
            };
        } else {
            return null;
        }
    }
}
