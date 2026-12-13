package screen.art;

import javafx.scene.paint.Color;

/**
 * ข้อมูลรูปร่างและสีของปลา 1 ชนิด ใช้กับ FishArt เท่านั้น
 *
 * คลาสนี้ไม่ได้ใส่ public ไว้ จึงใช้ได้แค่ในแพ็กเกจ screen
 * field ก็ไม่ได้ใส่ private เพื่อให้ FishArt ตั้งค่าได้ตรง ๆ แบบกล่องเก็บข้อมูล
 */
class FishLook {

    int length;          // ความยาวลำตัว (ช่อง)
    double height;       // ครึ่งหนึ่งของความสูงลำตัว (ช่อง)
    double taper;        // ลำตัวเรียวไปทางหางมากแค่ไหน 0-1

    Color back;          // สีหลัง
    Color belly;         // สีท้อง
    Color fin;           // สีครีบและหาง
    Color accent;        // สีลาย

    String body = "NORMAL";     // NORMAL, RAY (กระเบน มองจากด้านบน), SQUID (ปลาหมึก Kraken)
    String tail = "FORK";       // FORK, ROUND, CRESCENT, LONG, POINT (ปลาไหล), SHARK (ฉลาม)
    String pattern = "NONE";    // NONE, STRIPES, SPOTS, SCALES, PATCHES, LATERAL, SCUTES, SCARS, BARS, WAVES, ZIGZAG
    String dorsal = "NORMAL";   // NORMAL, LONG, SAIL, SPIKES, RIBBON (ครีบยาวตลอดหลัง), BELLY (ครีบยาวใต้ท้อง), FRINGE (ทั้งบนและล่าง), SHARK
    String extra = "NONE";      // NONE, WHISKERS, LONG_WHISKERS, BILL, SNOUT, JAWS, EAR_SPOT, RED_TAIL, HORN,
                                // HAMMER, SHARK_MOUTH, SPINES, TWO_EYES, TAIL_SPOT, CHIN_BARBELS, CREST

    boolean bigEye = false;
    boolean glowEye = false;
    boolean sparkle = false;    // ประกายรอบตัว (ปลาระดับ Legendary)

    FishLook(int length, double height, double taper,
             String back, String belly, String fin, String accent) {
        this.length = length;
        this.height = height;
        this.taper = taper;
        this.back = Color.web(back);
        this.belly = Color.web(belly);
        this.fin = Color.web(fin);
        this.accent = Color.web(accent);
    }
}
