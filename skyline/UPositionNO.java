package SFU_SM;

/**
 * UPositionNO records one occurrence span [start, end] of a prefix within a sequence,
 * together with the accumulated utility of that occurrence.
 */
public final class UPositionNO {

    private final int start;
    private final int end;
    private final int utility;

    public UPositionNO(int start, int end, int utility) {
        this.start = start;
        this.end = end;
        this.utility = utility;
    }

    public int start() { return start; }
    public int end() { return end; }

    /** Keep a compatible naming with old code: index() means the end position. */
    public int index() { return end; }

    public int utility() { return utility; }

    @Override
    public String toString() {
        return "(start:" + start + ", end:" + end + ", utility:" + utility + ")";
    }
}
