package exception;

/**
 * เงินไม่พอ (ตอนซื้อเหยื่อหรืออัปเกรดอุปกรณ์)
 */
public class NotEnoughCoinsException extends Exception {

    private final int needed;
    private final int have;

    /**
     * @param needed เงินที่ต้องใช้
     * @param have   เงินที่ผู้เล่นมี
     */
    public NotEnoughCoinsException(int needed, int have) {
        super("Not enough coins! Need " + needed + ", you have " + have + ".");
        this.needed = needed;
        this.have = have;
    }

    public int getNeeded() {
        return needed;
    }

    public int getHave() {
        return have;
    }
}
