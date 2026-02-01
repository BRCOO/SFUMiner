package SFU_SM;

import java.util.ArrayList;

/**
 * ProjectULinkListNO represents one projected sequence in the NO-frequency miner.
 */
public final class ProjectULinkListNO {

    private final ULinkList uLinkList;
    private final ArrayList<UPositionNO> uPositions;
    private final int utility;

    public ProjectULinkListNO(ULinkList uLinkList, ArrayList<UPositionNO> uPositions, int utility) {
        this.uLinkList = uLinkList;
        this.uPositions = uPositions;
        this.utility = utility;
    }

    public ULinkList getULinkList() { return uLinkList; }

    public ArrayList<UPositionNO> getUPositions() { return uPositions; }

    public int utility() { return utility; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("ProjectULinkListNO{positions=[");
        for (UPositionNO p : uPositions) sb.append(p).append(' ');
        sb.append("], utility=").append(utility).append('}');
        return sb.toString();
    }
}
