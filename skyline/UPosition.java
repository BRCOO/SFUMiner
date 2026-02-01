package SFU_SM;

/**
 * UPosition records one match position of a prefix within a sequence,
 * together with the accumulated utility of that match.
 *
 * <p>Created by Jiexiong Zhang, Wensheng Gan @HITsz, China</p>
 *
 * @author Xingyu Wang
 */
public final class UPosition {

    private final int index;
    private final int utility;

    public UPosition(int index, int utility) {
        this.index = index;
        this.utility = utility;
    }

    public int index() { return index; }

    public int utility() { return utility; }

    @Override
    public String toString() {
        return "(index: " + index + ", utility: " + utility + ")";
    }
}
