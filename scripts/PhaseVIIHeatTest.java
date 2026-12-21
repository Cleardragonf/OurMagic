import com.ourmagic.cooking.KitchenHeatControl;

public final class PhaseVIIHeatTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        for (long tick = 0; tick < 200; tick++) {
            check(KitchenHeatControl.units(0, tick) == 1, "Medium heat");
            check(KitchenHeatControl.units(1, tick) == (tick % 2 == 0 ? 1 : 0), "Low heat");
            check(KitchenHeatControl.units(2, tick) == 2, "High heat");
            check(KitchenHeatControl.units(-1, tick) == 1, "Negative mode fallback");
            check(KitchenHeatControl.units(3, tick) == 1, "Invalid mode fallback");
        }
        check(KitchenHeatControl.normalize(0) == 0, "Legacy mode");
        check(KitchenHeatControl.normalize(1) == 1, "Simmer mode");
        check(KitchenHeatControl.normalize(2) == 2, "Sear mode");
        System.out.println("Phase VII heat mode checks passed");
    }
}
