package interfaces;

/**
 * สิ่งของในโลกที่ผู้เล่นเดินไปใกล้ ๆ แล้วกด E เพื่อโต้ตอบได้
 * เช่น ร้านค้า บอร์ดสมุดสะสมปลา
 *
 * FishingWorld ไม่ต้องรู้ว่าเป็นของชนิดไหน
 * แค่เรียก isNear() และ interact() ผ่าน interface นี้
 */
public interface Interactable {

    /** ผู้เล่นที่ตำแหน่ง (px, py) อยู่ใกล้พอจะโต้ตอบได้ไหม */
    boolean isNear(double px, double py);

    /** ข้อความที่แสดงเหนือของชิ้นนั้น เช่น "[E] Shop" */
    String getPromptText();

    /** สิ่งที่เกิดขึ้นเมื่อกด E */
    void interact();
}
