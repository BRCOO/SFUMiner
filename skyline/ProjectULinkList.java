package SFU_SM;

import java.util.ArrayList;

/**
 * ProjectULinkList represents one projected sequence in the pseudo-projected database.
 *
 * <ul>
 *   <li>{@code uLinkList}: the underlying sequence</li>
 *   <li>{@code uPositions}: all matched end positions of the current prefix within this sequence</li>
 *   <li>{@code utility}: the maximal utility among all matches (max over {@code uPositions})</li>
 * </ul>
 *
 * <p>Created by Jiexiong Zhang, Wensheng Gan @HITsz, China</p>
 *
 * @author Xingyu Wang
 */
public final class ProjectULinkList {

    private final ULinkList uLinkList;
    private final ArrayList<UPosition> uPositions;
    private final int utility;

    public ProjectULinkList(ULinkList uLinkList, ArrayList<UPosition> uPositions, int utility) {
        this.uLinkList = uLinkList;
        this.uPositions = uPositions;
        this.utility = utility;
    }

    public ULinkList getULinkList() { return uLinkList; }

    /** Exposes internal list for performance (consistent with existing miner implementation). */
    public ArrayList<UPosition> getUPositions() { return uPositions; }

    public int utility() { return utility; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("ProjectULinkList{positions=[");
        for (UPosition p : uPositions) sb.append(p).append(' ');
        sb.append("], utility=").append(utility).append('}');
        return sb.toString();
    }
}
