package exception;

/**
 * เลือกปลาที่ยังไม่เคยจับได้ (ยังไม่อยู่ในสมุดสะสมปลา) ไปโชว์ในตู้ปลา
 */
public class FishNotDiscoveredException extends Exception {

    private final String fishName;

    /**
     * @param fishName ชื่อปลาที่ยังไม่ค้นพบ
     */
    public FishNotDiscoveredException(String fishName) {
        super(fishName + " has not been discovered yet!");
        this.fishName = fishName;
    }

    public String getFishName() {
        return fishName;
    }
}
