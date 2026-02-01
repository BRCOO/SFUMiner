package SFU_SM;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * UItem represents an (item, utility) pair in a sequence.
 *
 * <p>Flyweight/interning is used to reduce duplicate object allocations.</p>
 *
 * <p>Created by Jiexiong Zhang, Wensheng Gan @HITsz, China</p>
 *
 * @author Xingyu Wang
 */
public final class UItem {

    private final int itemName;
    private final int utility;

    /** Sentinel instance representing an itemset separator (-1). */
    public static final UItem ITEMSET_SEPARATOR = new UItem(-1, 0);

    /** Sentinel instance representing an end-of-sequence marker (-2). */
    public static final UItem SEQUENCE_SEPARATOR = new UItem(-2, 0);

    /**
     * Thread-safe interning cache. It may grow with distinct (item, utility) pairs.
     * If bounded memory is required, replace with an LRU cache implementation.
     */
    private static final ConcurrentMap<Long, UItem> CACHE = new ConcurrentHashMap<>();

    private UItem(int item, int utility) {
        this.itemName = item;
        this.utility = utility;
    }

    /**
     * Factory method: returns a pooled instance for the given (item, utility).
     * Sentinels (-1/-2) are returned as dedicated singletons.
     */
    public static UItem of(int item, int utility) {
        if (item == -1) return ITEMSET_SEPARATOR;
        if (item == -2) return SEQUENCE_SEPARATOR;

        long key = packKey(item, utility);
        return CACHE.computeIfAbsent(key, k -> new UItem(item, utility));
    }

    private static long packKey(int item, int utility) {
        return (((long) item) << 32) | (utility & 0xffffffffL);
    }

    /** Utility value of this item occurrence. */
    public int utility() { return utility; }

    /** Item identifier. */
    public int itemName() { return itemName; }

    @Override
    public String toString() {
        return "(item: " + itemName + ", utility: " + utility + ")";
    }
}
