package cloudsimds.algorithms.lace;

/**
 * Thresholds from Shaden M. Alismail's thesis, Section 3.2 and Table 4.1.
 *
 * @author Shaden M. Alismail
 */
public final class LaceConstants {
    private LaceConstants() {}
    public static final int PCT = 1000;
    public static final double FIXED_CT = 300.0;
    public static final double BROADCAST_CHANGE = 0.20;

    public enum Threshold {
        DYNAMIC, FIXED;
        public double mips(int resident, int servers) {
            return this == FIXED ? FIXED_CT : 100.0 * resident / servers;
        }
    }

}
