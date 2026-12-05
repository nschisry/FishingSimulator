package exception;

/**
 * ยังซื้อตั๋วเรือไปทะเลไม่ได้ เพราะค้นพบปลายังไม่ครบตามเงื่อนไข (SeaMap.REQUIRED_SPECIES)
 * ตรวจก่อนหักเงิน จึงไม่เสียเงินถ้าโยน exception นี้
 */
public class SeaLockedException extends Exception {

    private final int required;
    private final int have;

    /**
     * @param required จำนวนชนิดที่ต้องค้นพบ
     * @param have     จำนวนชนิดที่ผู้เล่นค้นพบแล้ว
     */
    public SeaLockedException(int required, int have) {
        super("Discover " + required + " fish species to buy the sea ticket! (you have " + have + ")");
        this.required = required;
        this.have = have;
    }

    public int getRequired() {
        return required;
    }

    public int getHave() {
        return have;
    }
}
