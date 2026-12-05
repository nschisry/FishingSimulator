package exception;

/**
 * อัปเกรดไม่ได้ (เลเวลเต็มแล้ว หรือค้นพบปลายังไม่ครบตามเงื่อนไข)
 */
public class UpgradeLockedException extends Exception {

    public UpgradeLockedException(String reason) {
        super(reason);
    }
}
