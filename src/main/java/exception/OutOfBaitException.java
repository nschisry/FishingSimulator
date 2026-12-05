package exception;

/**
 * เหยื่อที่เลือกหมดแล้ว
 */
public class OutOfBaitException extends Exception {

    private final String baitName;

    public OutOfBaitException(String baitName) {
        super("Out of " + baitName + "! Buy more at the shop.");
        this.baitName = baitName;
    }

    public String getBaitName() {
        return baitName;
    }
}
