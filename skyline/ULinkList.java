package SFU_SM;

import java.util.Arrays;
import java.util.BitSet;

/**
 * ULinkList is a compact representation of a sequence used by projection-based mining.
 *
 * <ul>
 *   <li>{@code seq}: items and utilities (as {@link UItem})</li>
 *   <li>{@code remainingUtility}: suffix utility upper bounds aligned with {@code seq}</li>
 *   <li>{@code itemSetIndex}: BitSet marking itemset separator positions</li>
 *   <li>{@code header/headerIndices}: vertical index for fast item occurrence lookup</li>
 * </ul>
 *
 * <p>Created by Jiexiong Zhang, Wensheng Gan @HITsz, China</p>
 *
 * @author Xingyu Wang
 */
public class ULinkList {

    private UItem[] seq;
    private int[] remainingUtility;

    private BitSet itemSetIndex;

    private int[] header;
    private Integer[][] headerIndices;

    public ULinkList() {}

    // -------------------- Sequence-level accessors --------------------
    public int length() { return seq.length; }

    public int itemName(int ind) { return seq[ind].itemName(); }

    public int utility(int ind) { return seq[ind].utility(); }

    public int remainUtility(int ind) { return remainingUtility[ind]; }

    public void setRemainUtility(int ind, int remainUtility) { this.remainingUtility[ind] = remainUtility; }

    // -------------------- Header / index accessors --------------------
    public int headerLength() { return header.length; }

    /** Returns the sorted header items (read-only reference). */
    public int[] getHeader() { return header; }

    public Integer[] getItemIndices(int item) {
        int i = Arrays.binarySearch(header, item);
        if (i < 0) return null;
        return headerIndices[i];
    }

    /** Returns the position of the next itemset separator after {@code ind}, or -1 if none. */
    public int nextItemsetPos(int ind) {
        return itemSetIndex.nextSetBit(ind + 1);
    }

    /** Returns the separator position that belongs to the same itemset as {@code ind}. */
    public int whichItemset(int ind) {
        return itemSetIndex.previousSetBit(ind);
    }

    // -------------------- Setters used by database parser --------------------
    public void setSeq(UItem[] seq) { this.seq = seq; }

    public void setRemainingUtility(int[] remainingUtility) { this.remainingUtility = remainingUtility; }

    public void setItemSetIndex(BitSet itemSetIndex) { this.itemSetIndex = itemSetIndex; }

    public void setHeaderAndIndices(int[] header, Integer[][] headerIndices) {
        this.header = header;
        this.headerIndices = headerIndices;
    }

    // -------------------- Debug printing --------------------
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(256);
        sb.append("ULinkList{\n");
        sb.append("  seq=").append(Arrays.toString(seq)).append('\n');
        sb.append("  remainingUtility=").append(Arrays.toString(remainingUtility)).append('\n');
        sb.append("  header=").append(Arrays.toString(header)).append('\n');
        sb.append("  itemSetIndex=").append(itemSetIndex).append('\n');
        sb.append('}');
        return sb.toString();
    }
}
