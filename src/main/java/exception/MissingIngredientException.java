package exception;

/**
 * ทำอาหารแต่วัตถุดิบไม่ครบ (ปลา เครื่องปรุง หรือสาหร่ายไม่พอ)
 */
public class MissingIngredientException extends Exception {

    private final String missingText;

    /**
     * @param recipeName  ชื่ออาหาร เช่น "Fish Steak"
     * @param missingText วัตถุดิบที่ขาด เช่น "1 Rare fish, Salt &amp; Pepper"
     */
    public MissingIngredientException(String recipeName, String missingText) {
        super("Missing ingredients for " + recipeName + ": " + missingText);
        this.missingText = missingText;
    }

    public String getMissingText() {
        return missingText;
    }
}
