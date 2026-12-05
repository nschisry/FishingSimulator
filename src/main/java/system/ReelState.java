package system;

/**
 * สถานะของการดึงปลา
 */
public enum ReelState {
    REELING,      // กำลังดึงอยู่
    CAUGHT,       // ดึงปลาถึงฝั่ง จับได้
    ESCAPED,      // ปลาว่ายหนีไปไกลเกิน
    LINE_BROKEN   // สายตึงเกินจนขาด
}
