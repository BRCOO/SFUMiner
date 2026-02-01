package SFU_SM;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/**
 * SFUMiner: Skyline Frequency-Utility Sequential Pattern Mining.
 *
 * <p>This class is a refactored, single-entry implementation that consolidates the previous
 * {@code skyline_sequence_mining} and {@code OptimizedSkylineMiner} versions. All optimizations
 * are enabled by default and there are no runtime feature toggles.</p>
 *
 * @author Xingyu Wang
 */
public class SFUMinerNO {

    /**
     * Skyline set maintained during mining.
     *
     * <p>We store the skyline in the (support -> maxUtility) space. In the paper,
     * {@code support} corresponds to frequency (F), and {@code utility} corresponds to utility (U).</p>
     */

    protected TreeMap<Integer, Integer> skylineFU;

    /**
     * SDIA rightward-maximum augmentation: for each support s in the skyline map,
     * store Umax(s) = max{ U(Y,D) | Y in skyline, F(Y,D) >= s } to answer envelope
     * queries in O(log |S^FU|) time.
     *
     * See Def. 9 and the skyline-envelope test in the manuscript.
     */
    private final TreeMap<Integer, Integer> sdiaRightMax = new TreeMap<>();
    protected Map<Integer,ArrayList<Integer>> skylinePatternByFrequency;
    protected Map<Integer, Integer> singletonFrequency;

    //protected Skyline_Max_Dominated_points skyline_max_dominated_points;
    // Input dataset path.
    protected String pathname;

    protected long searchSpaceCount;
    protected long candidateCount;

    protected boolean isDebug;
    protected ArrayList<String> patterns;
    protected boolean isWriteToFile;
    protected String output;

    protected long currentTime;

    protected boolean[] isRemove;
    boolean dbUpdated;

    protected BufferedWriter writer;
    //    ArrayList<ULinkList> uLinkListDB = new ArrayList<ULinkList>();
    ULinkList[] uLinkListDB;
    ArrayList<Integer> prefix;
    protected Boolean firstPEU;

    protected class LastId {
        public int swu;
        public ULinkList uLinkList;

        public LastId(int swu, ULinkList uLinkList) {
            this.swu = swu;
            this.uLinkList = uLinkList;
        }
    }

    public SFUMinerNO(String pathname,String output) {
        this.pathname = pathname;
        this.output = output;

        candidateCount = 0;
        searchSpaceCount = 0;
        isDebug = false;
        isWriteToFile = (output != null && !output.isEmpty());
    }

    public void runAlgo() throws IOException {
        if (isWriteToFile) patterns = new ArrayList<String>();
        currentTime = System.currentTimeMillis();

        // reset maximum memory
        MemoryLogger.getInstance().reset();

        getDBFromTxt_Reduce(pathname);
        MemoryLogger.getInstance().checkMemory();
        // call the mining function
        firstUSpan();

        MemoryLogger.getInstance().checkMemory();
        if (isWriteToFile) writeToFile();
    }

    void getDBFromTxt_Reduce(String fileName) throws IOException {
        Map<Integer, Integer> mapItemToSWU = new HashMap<>();

        ArrayList<UItem[]> rawDB = new ArrayList<>();

        BufferedReader myInput = null;

        String thisLine;

        skylinePatternByFrequency = new HashMap<>();
        skylineFU = new TreeMap<>();

        singletonFrequency = new HashMap<>();
        Map<Integer, Integer> itemutility = new HashMap<>();
        try {
            myInput = new BufferedReader(new InputStreamReader(new FileInputStream(new File(fileName))));

            while ((thisLine = myInput.readLine()) != null)
            {

                if (thisLine.isEmpty() == true || thisLine.charAt(0) == '#' || thisLine.charAt(0) == '%' || thisLine.charAt(0) == '@'
                ) {
                    continue;
                }

                HashSet<Integer> consideredItems = new HashSet<>();
                // Split by whitespaces (robust to multiple spaces / tabs)
                String[] tokens = thisLine.trim().split("\\s+");

                // Locate end-of-sequence marker "-2"
                int end = -1;
                for (int i = 0; i < tokens.length; i++) {
                    if ("-2".equals(tokens[i])) {
                        end = i;
                        break;
                    }
                }
                if (end == -1) {
                    throw new IOException("Invalid sequence line (missing -2): " + thisLine);
                }

                // Determine sequence token length: exclude "-2" and a trailing "-1" right before it (if present)
                int seqLen = end;
                if (seqLen > 0 && "-1".equals(tokens[seqLen - 1])) {
                    seqLen--;
                }

                UItem[] uItems = new UItem[seqLen];

                // Parse sequence utility from suffix tokens after "-2".
                // Accept formats like: "SUtility:944", "SU:944", "#UTIL: 944", or plain "944".
                int sequenceUtility = 0;
                for (int i = tokens.length - 1; i > end; i--) {
                    String digits = tokens[i].replaceAll("[^0-9\\-]", "");
                    if (!digits.isEmpty() && digits.matches("-?\\d+")) {
                        sequenceUtility = Integer.parseInt(digits);
                        break;
                    }
                }
                Map<Integer, Boolean> itemInSeq = new HashMap<>();

                Map<Integer, Integer> currentitemutility = new HashMap<>();
                for (int i = 0; i <= seqLen - 1; i++)
                {
                    String currentToken = tokens[i];

                    // if the current token is not -1

                    if (currentToken.length() == 0)
                        continue;
                    if (currentToken.charAt(0) != '-') {
                        // find the left brack
                        int positionLeftBracketString = currentToken.indexOf('[');

                        // get the item
                        String itemString = currentToken.substring(0, positionLeftBracketString);
                        int item = Integer.parseInt(itemString);

                        if (singletonFrequency.containsKey(item) == false) {
                            singletonFrequency.put(item, 1);
                        } else {
                            singletonFrequency.put(item, singletonFrequency.get(item) + 1);
                        }
                        // get the utilitiy
                        String itemUtility = currentToken.substring(positionLeftBracketString + 1, currentToken.length() - 1);
                        int utility = Integer.parseInt(itemUtility);

                        uItems[i] = UItem.of(item, utility);

                        if (!currentitemutility.containsKey(item)){
                            currentitemutility.put(item, utility);

                        } else{

                            if (utility > currentitemutility.get(item)) {
                                currentitemutility.put(item, utility);

                            }
                        }

                        if (!consideredItems.contains(item)) {
                            consideredItems.add(item);
                            Integer swu = mapItemToSWU.get(item);

                            // add the utility of sequence utility to the swu of this item
                            swu = (swu == null) ? sequenceUtility : swu + sequenceUtility;
                            mapItemToSWU.put(item, swu);
                        }
                    } else {
                        uItems[i] = UItem.of(-1, 0);
                    }
                }
                for (Map.Entry<Integer, Integer> entry : currentitemutility.entrySet()) {
                    int item = entry.getKey();
                    int utility = entry.getValue();
                    if (!itemutility.containsKey(item)) {
                        itemutility.put(item, utility);
                    }else{
                        itemutility.put(item, itemutility.get(item) + utility);
                    }
                }

                currentitemutility.clear();

                rawDB.add(uItems);
            }
        } catch (Exception e) {
            // catches exception if error while reading the input file
            e.printStackTrace();
        } finally {
            if (myInput != null) {
                myInput.close();

            }
        }

        //Map<Integer, Integer> UMS = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : singletonFrequency.entrySet()) {
            int item = entry.getKey();
            //int quantity = entry.getValue();
            int utility = itemutility.get(item);
            int support = entry.getValue();;

            if (skylineFU.containsKey(support)) {
                int currentUtility = skylineFU.get(support);
                if (currentUtility < utility) {
                    skylineFU.put(support, utility);
                    //candidateCount++;
                    ArrayList<Integer> onesequence=new ArrayList<Integer>();
                    onesequence.add(item);
                    skylinePatternByFrequency.put(support, onesequence);
                    //UMS.put(item,Math.max(quantity, UMS.get(item)));
                }

            } else {
                skylineFU.put(support, utility);
                ArrayList<Integer> onesequence=new ArrayList<Integer>();
                onesequence.add(item);
                skylinePatternByFrequency.put(support, onesequence);
                //UMS.put(item,quantity);
            }
        }
        MemoryLogger.getInstance().checkMemory();
        ParetoDominated();
        candidateCount = skylineFU.size();
        // Transform the raw text database into the internal ULinkList representation.
        ArrayList<ULinkList> uLinkListDBs = new ArrayList<ULinkList>();
        int maxItemName = 0;
        int maxSequenceLength = 0;

        Iterator<UItem[]> listIterator = rawDB.iterator();
        while (listIterator.hasNext()) {
            UItem[] uItems = listIterator.next();

            ArrayList<UItem> newItems = new ArrayList<>();

            int seqIndex = 0;
            HashMap<Integer, ArrayList<Integer>> tempHeader = new HashMap<>();
            BitSet tempItemSetIndices = new BitSet(uItems.length);

            for (UItem uItem : uItems) {
                if(uItem == null)
                    continue;
                int item = uItem.itemName();

                if (item != -1) {
                    if (!isDominated(singletonFrequency.get(item),mapItemToSWU.get(item))) {
                        newItems.add(uItem);
                        if (item > maxItemName)
                            maxItemName = item;
                        if (tempHeader.containsKey(item))
                            tempHeader.get(item).add(seqIndex++);
                        else {
                            ArrayList<Integer> list = new ArrayList<>();
                            list.add(seqIndex++);
                            tempHeader.put(item, list);
                        }
                    }
                }
                else
                    tempItemSetIndices.set(seqIndex);
            }

            int size = newItems.size();
            if (size > 0) {
                if (size > maxSequenceLength)
                    maxSequenceLength = size;
                ULinkList uLinkList = new ULinkList();
                uLinkList.setSeq(newItems.toArray(new UItem[size]));
                uLinkList.setRemainingUtility(new int[size]);
                uLinkList.setItemSetIndex(tempItemSetIndices);

                int[] header = new int[tempHeader.size()];
                Integer[][] headerIndices = new Integer[tempHeader.size()][];

                int hIndex = 0;
                for (Map.Entry<Integer, ArrayList<Integer>> entry : tempHeader.entrySet()) {
                    header[hIndex++] = entry.getKey();
                }
                Arrays.sort(header);
                for (int i = 0; i < header.length; i++) {
                    int cItem = header[i];
                    ArrayList<Integer> indices = tempHeader.get(cItem);
                    headerIndices[i] = indices.toArray(new Integer[indices.size()]);
                }

                uLinkList.setHeaderAndIndices(header, headerIndices);
                uLinkListDBs.add(uLinkList);
            }
        }
        prefix = new ArrayList<Integer>(maxSequenceLength);
        isRemove = new boolean[maxItemName + 1];
        uLinkListDB =  uLinkListDBs.toArray(new ULinkList[uLinkListDBs.size()]);
        MemoryLogger.getInstance().checkMemory();

    }

    /**
     * Write to file
     */
    protected void writeToFile() {
        if (output == null || output.isEmpty()) {
            return;
        }

        try {
            File outFile = new File(output);
            File parent = outFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8));

            writer.write("Skyline patterns");
            writer.newLine();
            for (Map.Entry<Integer, Integer> entry : skylineFU.entrySet()) {
                int support = entry.getKey();
                int utility = entry.getValue();
                ArrayList<Integer> pattern = skylinePatternByFrequency.get(support);
                writer.write("pattern=" + pattern + " support=" + support + " utility=" + utility);
                writer.newLine();
            }

            writer.newLine();
            writer.write("Statistics");
            writer.newLine();
            writer.write("time(s)=" + (System.currentTimeMillis() - currentTime) / 1000.0);
            writer.newLine();
            writer.write("maxMemory(MB)=" + MemoryLogger.getInstance().getMaxMemory());
            writer.newLine();
            writer.write("candidates=" + candidateCount);
            writer.newLine();
            writer.write("searchSpace=" + searchSpaceCount);
            writer.newLine();
            writer.write("skylineCount=" + skylineFU.size());
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[SFUMinerNO] Failed to write output: " + e.getMessage());
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ignored) {
                    // ignore close failure
                }
                writer = null;
            }
        }
    }

    /**
     * First USpan
     */
    void firstUSpan() throws IOException {
//        for (Map.Entry<Integer, Integer> entry : mapItemSwu.entrySet())
//            if (entry.getValue() < minUtility) isRemove.set(entry.getKey());
        // remove the invalid item

        firstRemoveItem();
        HashMap<Integer, Integer> mapItemSwu1 = getMapItemSwu();
        MemoryLogger.getInstance().checkMemory();
        for (Map.Entry<Integer, Integer> entry : mapItemSwu1.entrySet()) {
            //if (entry.getValue() < minUtility) isRemove[entry.getKey()] = true;
            //entry.getValue() < PSP_QU.get(PSP_itemquantity.get(entry.getKey()))
            if (isDominated(singletonFrequency.get(entry.getKey()),entry.getValue())) isRemove[entry.getKey()] = true;
        }
//      firstRemoveItem();
        mapItemSwu1.clear();
        // call the function of firstConcatenation
        firstConcatenation();

        // check the memory usage
        MemoryLogger.getInstance().checkMemory();
    }

    protected HashMap<Integer, Integer> getMapItemSwu() {
        HashMap<Integer, Integer> mapItemSwu = new HashMap<Integer, Integer>();
        for (ULinkList uLinkList : uLinkListDB) {
            int seqUtility = uLinkList.utility(0) + uLinkList.remainUtility(0);
            for (int item : uLinkList.getHeader()) {
                int twu = mapItemSwu.getOrDefault(item, 0);
                mapItemSwu.put(item, seqUtility + twu);
            }
        }

        return mapItemSwu;
    }


    /**
     * Compute the NO-frequency of the current prefix over a projected database.
     *
     * <p>SFUMinerNO defines frequency as the total number of <em>non-overlapping</em> occurrences
     * across all sequences in the projected DB.</p>
     */
    protected int frequencyOfProjectedDB(List<ProjectULinkListNO> projectedDB) {
        int sum = 0;
        for (ProjectULinkListNO p : projectedDB) {
            sum += nonOverlapCount(p.getUPositions());
        }
        return sum;
    }

    /**
     * Count the maximum number of non-overlapping occurrences in one sequence by greedy
     * earliest-finish selection over occurrence spans [start, end].
     */
    protected int nonOverlapCount(ArrayList<UPositionNO> positions) {
        if (positions == null || positions.isEmpty()) return 0;

        int lastEnd = -1;
        int cnt = 0;
        for (UPositionNO p : positions) {
            if (p.start() > lastEnd) {
                cnt++;
                lastEnd = p.end();
            }
        }
        return cnt;
    }

    protected HashMap<Integer, Integer> getMapItemTRSU() {
        HashMap<Integer, Integer> mapItemSwu = new HashMap<Integer, Integer>();
        for (ULinkList uLinkList : uLinkListDB) {
            for (int item : uLinkList.getHeader()) {
                Integer itemIndex = uLinkList.getItemIndices(item)[0];
                int trsu = uLinkList.utility(itemIndex) + uLinkList.remainUtility(itemIndex);
                int twu = mapItemSwu.getOrDefault(item, 0);
                mapItemSwu.put(item, trsu + twu);
            }
        }

        return mapItemSwu;
    }
    /**
     * Skyline-envelope dominance test in the (F, U) space.
     *
     * <p><b>Important:</b> to keep the behavior consistent with the legacy implementation,
     * this method preserves the original decision logic (including its strict/loose checks),
     * while accelerating the "exists higher-support point with utility >= bound" test using
     * SDIA rightward-maximum augmentation.</p>
     *
     * @param frequency the support/frequency F(X, D)
     * @param utility   the utility value to be tested (e.g., U(X, D) or an upper bound UB(X))
     * @return {@code true} if the (frequency, utility) point is considered dominated by the current skyline
     */
    public boolean isDominated(int frequency, int utility) {
        // (1) Same-frequency quick check (legacy semantics)
        Integer sameFreqUtil = skylineFU.get(frequency);
        if (sameFreqUtil != null) {
            // NOTE: This comparison follows the legacy code path as-is.
            if (sameFreqUtil >= utility) {
                return true;
            }
        }

        // (2) Neighbor frequency check (legacy semantics)
        Integer nextFreqUtil = skylineFU.get(frequency + 1);
        if (nextFreqUtil != null && nextFreqUtil >= utility) {
            return true;
        }

        // (3) Envelope query: exists s' > frequency with Umax(s') >= utility
        // Using SDIA (Def. 9) with rightward-maximum augmentation for O(log n) query time.
        Map.Entry<Integer, Integer> ceil = sdiaRightMax.ceilingEntry(frequency + 1);
        if (ceil != null && ceil.getValue() >= utility) {
            return true;
        }

        return false;
    }
    /**
     * Maintain the current skyline set in the (F, U) space and rebuild SDIA.
     *
     * <p>This procedure removes dominated (frequency, utility) points from {@link #skylineFU}.
     * A point (f1, u1) is dominated if there exists another point (f2, u2) such that
     * f2 &gt; f1 and u2 &gt;= u1 (both objectives are maximized).</p>
     *
     * <p>After pruning, SDIA's rightward-maximum augmentation ({@link #sdiaRightMax}) is rebuilt,
     * enabling O(log |S^FU|) skyline-envelope queries as described in Def. 9 and the envelope
     * test Umax(F(X,D)) >= UB(.) in the manuscript.</p>
     */
    public void ParetoDominated() {
        if (skylineFU == null || skylineFU.isEmpty()) {
            sdiaRightMax.clear();
            return;
        }

        // Prune dominated points efficiently by scanning supports in descending order.
        int maxUtilitySeen = Integer.MIN_VALUE;
        List<Integer> toRemove = new ArrayList<>();

        for (Map.Entry<Integer, Integer> e : skylineFU.descendingMap().entrySet()) {
            int f = e.getKey();
            int u = e.getValue();

            // If some higher-support point already has utility >= u, then (f,u) is dominated.
            if (maxUtilitySeen >= u) {
                toRemove.add(f);
            } else {
                maxUtilitySeen = u;
            }
        }

        for (Integer f : toRemove) {
            skylineFU.remove(f);
            skylinePatternByFrequency.remove(f);
        }

        rebuildSDIA();
    }

    /**
     * Rebuild SDIA rightward-maximum augmentation.
     *
     * <p>For each support key {@code s} in {@link #skylineFU}, store
     * {@code sdiaRightMax[s] = max_{s' >= s} skylineFU[s']}. Envelope queries for an arbitrary
     * support {@code f} are answered by probing {@code sdiaRightMax.ceilingEntry(f)}.</p>
     */
    private void rebuildSDIA() {
        sdiaRightMax.clear();
        int rightMax = Integer.MIN_VALUE;

        for (Map.Entry<Integer, Integer> e : skylineFU.descendingMap().entrySet()) {
            rightMax = Math.max(rightMax, e.getValue());
            sdiaRightMax.put(e.getKey(), rightMax);
        }
    }
    /**
     * First concatenation
     *
     */
    void firstConcatenation() throws IOException {
        HashMap<Integer, Integer> mapItemTRSU = getMapItemTRSU();
        for (Map.Entry<Integer, Integer> entry : mapItemTRSU.entrySet())
        {
            //entry.getValue() >= minUtility
            if (!isDominated(singletonFrequency.get(entry.getKey()),entry.getValue())) {
                //candidateCount += 1;
                searchSpaceCount+=1;
                int addItem = entry.getKey();
                int sumUtility = 0;

                int upperBound = 0;
                //int sumQuantity = 0;
                ArrayList<ProjectULinkListNO> newProjectULinkListDB = new ArrayList<ProjectULinkListNO>();

                for (ULinkList uLinkList : uLinkListDB)
                {
                    Integer[] itemIndices = uLinkList.getItemIndices(addItem);
                    if (itemIndices == null)
                        continue;
                    // addItem should be in the transaction
                    int utilityInTXN = 0;
                    int ubInTXN = 0;

                    //int qbInTXN = 0;
                    ArrayList<UPositionNO> newUPositions = new ArrayList<UPositionNO>();

                    for (int index : itemIndices) {
                        int curUtility = uLinkList.utility(index);

                        utilityInTXN = Math.max(utilityInTXN, curUtility);

                        ubInTXN = Math.max(ubInTXN, getUpperBound(uLinkList, index, curUtility));
                        newUPositions.add(new UPositionNO(index, index, curUtility));
                    }

                    // update the sumUtility and upper-bound
                    if (newUPositions.size() > 0) {

                        newProjectULinkListDB.add(
                                new ProjectULinkListNO(uLinkList, newUPositions, utilityInTXN));
                        sumUtility += utilityInTXN;
                        upperBound += ubInTXN;
                    }

                }
                int support = frequencyOfProjectedDB(newProjectULinkListDB);

                // upperBound >= minUtility
                //sumUtility >= minUtility
                if (!isDominated(support,sumUtility)) {
                    candidateCount += 1;

                    prefix.add(addItem);
                    skylineFU.put(support, sumUtility);
                    skylinePatternByFrequency.put(support, new ArrayList<Integer>(prefix));
                    ParetoDominated();
                    prefix.remove(prefix.size() - 1);
                }
                if (!isDominated(support,upperBound)) {
                    prefix.add(addItem);
                    // call the function
                    HashMap<Integer, LastId> mapItemExtensionUtility = getMapItemExtensionUtility(newProjectULinkListDB);
                    HashMap<Integer, LastId> mapItemIConcatenationSwu = getMapItemIConcatenationSwu(newProjectULinkListDB);
                    HashMap<Integer, LastId> mapItemSConcatenationSwu = getMapItemSConcatenationSwu(newProjectULinkListDB);
                    runSkylineSM(newProjectULinkListDB);
                    prefix.remove(prefix.size() - 1);
                }
            }
        }

        //pool.shutdown();
    }



    protected void runSkylineSM(ArrayList<ProjectULinkListNO> projectULinkListDB) throws IOException {
        HashMap<Integer, LastId> mapItemExtensionUtility = getMapItemExtensionUtility(projectULinkListDB);
        // remove the item has low RSU
        int support = frequencyOfProjectedDB(projectULinkListDB);
        for (Map.Entry<Integer, LastId> entry : mapItemExtensionUtility.entrySet()) {
            int item = entry.getKey();
            int swu = entry.getValue().swu;

            //swu < minUtility
            if (isDominated(support,swu)) {
                isRemove[item] = true;
                dbUpdated = true;
            }
        }

        removeItem(projectULinkListDB);

        // call the iConcatenation function
        HashMap<Integer, LastId> mapItemIConcatenationSwu = getMapItemIConcatenationSwu(projectULinkListDB);
        iConcatenation(projectULinkListDB, mapItemIConcatenationSwu);

        // check the memory usage
        MemoryLogger.getInstance().checkMemory();

        // call the sConcatenation function
        HashMap<Integer, LastId> mapItemSConcatenationSwu = getMapItemSConcatenationSwu(projectULinkListDB);
        sConcatenation(projectULinkListDB, mapItemSConcatenationSwu);

        // check the memory usage
        MemoryLogger.getInstance().checkMemory();

        for (Map.Entry<Integer, LastId> entry : mapItemExtensionUtility.entrySet()) {
            int item = entry.getKey();
            int swu = entry.getValue().swu;
            //int quantity =entry.getValue().quantity;

            //swu < minUtility
            if (isDominated(support,swu)) {
                isRemove[item] = false;
                dbUpdated = true;
            }
        }

        removeItem(projectULinkListDB);
    }

    /**
     * items appear after prefix in the same itemset in difference sequences;
     * SWU = the sum these sequence utilities for each item as their upper bounds under prefix
     * should not add sequence utility of same sequence more than once
     *
     * @param projectedDB: database
     * @return upper-bound
     */
    protected HashMap<Integer, LastId> getMapItemIConcatenationSwu(ArrayList<ProjectULinkListNO> projectedDB) {
        HashMap<Integer, LastId> mapItemIConcatenationSwu = new HashMap<Integer, LastId>();

        for (ProjectULinkListNO projectULinkList : projectedDB)
        {
            ULinkList uLinkList = projectULinkList.getULinkList();
            ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();
            int localSwu = getItemUpperBound(projectULinkList);

            for (UPositionNO uPosition : uPositions)
            {
                int nextItemsetPos = uLinkList.nextItemsetPos(uPosition.index());
                if (nextItemsetPos == -1)
                    nextItemsetPos = uLinkList.length();

                for (int index = uPosition.index() + 1; index < nextItemsetPos; ++index)
                {
                    int item = uLinkList.itemName(index);
                    if (!isRemove[item])
                    {
                        LastId lastId = mapItemIConcatenationSwu.get(item);
                        if (lastId == null)
                        {
                            int trsu = get_TRSU(projectULinkList, index);

                            mapItemIConcatenationSwu.put(item, new LastId(localSwu - trsu, uLinkList));
                        } else
                        {
                            // should not add sequence utility of same sequence more than once
                            // since many UPositionNO may have same item, [a b] [a b]
                            if (lastId.uLinkList != uLinkList)
                            {
                                int trsu = get_TRSU(projectULinkList, index);

                                lastId.swu += (localSwu - trsu);
                                lastId.uLinkList = uLinkList;

                            }
                        }
                    }

                }
            }
        }

        return mapItemIConcatenationSwu;
    }

    private int get_TRSU(ProjectULinkListNO projectULinkList, int index) {
        if (!firstPEU) {
            return 0;
        }
        ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();
        ULinkList uLinkList = projectULinkList.getULinkList();
        int trsu = 0;
        int pIndex = 0;
        for (UPositionNO position : uPositions) {
            if (position.index() < index) {
                pIndex = position.index();
            } else {
                break;
            }
        }
        trsu = uLinkList.remainUtility(pIndex) - uLinkList.remainUtility(index - 1);
        return trsu >= 0 ? trsu : 0;
    }

    /**
     * items appear from the next itemset after prefix in difference sequences;
     * SWU = sum these sequence utilities for each item as their upper bounds under prefix
     * should not add sequence utility of same sequence more than once
     *
     * @param projectedDB: database
     * @return upper-bound
     */
    protected HashMap<Integer, LastId> getMapItemSConcatenationSwu(ArrayList<ProjectULinkListNO> projectedDB) {
        HashMap<Integer, LastId> mapItemSConcatenationSwu = new HashMap<Integer, LastId>();
        int sumquantity = 0;
        for (ProjectULinkListNO projectULinkList : projectedDB)
        {
            ULinkList uLinkList = projectULinkList.getULinkList();
            ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();
            int localSwu = getItemUpperBound(projectULinkList);

            int addItemPos = uLinkList.nextItemsetPos(uPositions.get(0).index());

            // two methods to calc swu of s-concatenation
            // first one is to traverse the last positions of items in header,
            // which will not repeat adding swu of item in the same transaction.
//            if (addItemPos != -1 && uLinkList.length() - addItemPos + 1 > uLinkList.headerLength()) {
//                for (int i = 0; i < uLinkList.headerLength(); ++i) {
//                    if (uLinkList.lastPosOfItemByInd(i) >= addItemPos) {
//                        LastId lastId = mapItemSConcatenationSwu.get(uLinkList.header(i));
//                        if (lastId == null) {
//                            mapItemSConcatenationSwu.put(uLinkList.header(i), new LastId(localSwu, uLinkList));
//                        } else {
//                        	// update the WSU of lastID
//                            lastId.swu += localSwu;
//                        }
//                    }
//                }
//            } else {
            // the second one is to traverse from the position of next itemset of addItem to
            // the end of transaction, which may repeat adding swu of item in the same transaction.
            Map<Integer, Integer> itemquantity = new HashMap<Integer, Integer>();
            for (int index = addItemPos; index < uLinkList.length() && index != -1; ++index)
            {
                int item = uLinkList.itemName(index);

                if (!isRemove[item]) {

                    LastId lastId = mapItemSConcatenationSwu.get(item);
                    if (lastId == null) {
                        int trsu = get_TRSU(projectULinkList, index);
                        mapItemSConcatenationSwu.put(item, new LastId(localSwu - trsu, uLinkList));

                    } else {
                        // should not add sequence utility of same sequence more than once
                        if (lastId.uLinkList != uLinkList) {
                            int trsu = get_TRSU(projectULinkList, index);
                            lastId.swu += localSwu - trsu;
                            lastId.uLinkList = uLinkList;

                            //lastId.quantity += quantity;
                        }
                    }
                }
            }

        }
//        }

        for (Map.Entry<Integer, LastId> entry : mapItemSConcatenationSwu.entrySet())
        {
            int item=entry.getKey();
            LastId lastId = entry.getValue();

            mapItemSConcatenationSwu.put(item, lastId);
        }
        return mapItemSConcatenationSwu;
    }

    /**
     * I-concatenation
     * <p>
     * current item should be larger than last item in prefix
     * avoiding repetition: e.g. <[a a]>, <[a b]> and <[b a]>
     * candidate sequences are evaluated by (prefix utility + remaining utility) (PU)
     *
     * @param projectedDB:              database
     * @param mapItemIConcatenationSwu: upper-bound of addItem
     */
    protected void iConcatenation(ArrayList<ProjectULinkListNO> projectedDB,
                                  HashMap<Integer, LastId> mapItemIConcatenationSwu) throws IOException {

        for (Map.Entry<Integer, LastId> entry : mapItemIConcatenationSwu.entrySet()) {
            //entry.getValue().swu >= minUtility
            int support = frequencyOfProjectedDB(projectedDB);
            if (!isDominated(support,entry.getValue().swu))
            {
                //candidateCount += 1;
                searchSpaceCount++;
                int addItem = entry.getKey();
               /* if (prefix.size() > 0 && prefix.get(prefix.size() - 1) == addItem)
                {
                    continue;
                }*/
                int sumUtility = 0;
                int upperBound = 0;

                ArrayList<ProjectULinkListNO> newProjectULinkListDB = new ArrayList<ProjectULinkListNO>();

                for (ProjectULinkListNO projectULinkList : projectedDB)
                {
                    ULinkList uLinkList = projectULinkList.getULinkList();
                    ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();

                    Integer[] itemIndices = uLinkList.getItemIndices(addItem);

                    /*
                     * 1. addItem should in the header of transaction
                     * 2. addItem should be larger than UPositionNO (last item in prefix), avoiding
                     * repetition.  e.g. <[a a]>, <[a b]> and <[b a]>
                     */
                    if (itemIndices == null)
                        continue;
                    int utilityInTXN = 0;
                    int ubInTXN = 0;
                    int quantityInTXN=0;

                    ArrayList<UPositionNO> newUPositions = new ArrayList<UPositionNO>();

                    /*
                     * i: index of UPositionNO (prefix), UPositionNO contains position and prefix
                     * utility.
                     * addItemInd: position of addItem in transaction, can get item utility.
                     *
                     * addItem should in the same itemset with UPositionNO (last item of prefix),
                     * which indicates that prefixItemsetIndex == addItemItemsetIndex
                     */
                    int addItemInd;
                    for (int i = 0, j = 0; i < uPositions.size() && j < itemIndices.length; )
                    {
                        addItemInd = itemIndices[j];
                        UPositionNO uPosition = uPositions.get(i);
                        int uPositionItemsetIndex = uLinkList.whichItemset(uPosition.index());
                        int addItemItemsetIndex = uLinkList.whichItemset(addItemInd);

                        if (uPositionItemsetIndex == addItemItemsetIndex)
                        {
                            int curUtility = uLinkList.utility(addItemInd) + uPosition.utility();

                            utilityInTXN = Math.max(utilityInTXN, curUtility);

                            ubInTXN = Math.max(ubInTXN, getUpperBound(uLinkList, addItemInd, curUtility));
                            newUPositions.add(new UPositionNO(uPosition.start(), addItemInd, curUtility));

                            i++;
                            j++;
                        } else if (uPositionItemsetIndex > addItemItemsetIndex) {
                            j++;
                        } else if (uPositionItemsetIndex < addItemItemsetIndex) {
                            i++;
                        }
                    }

                    // if exist new positions, update the sumUtility and upper-bound
                    if (newUPositions.size() > 0)
                    {

                        newProjectULinkListDB.add(new ProjectULinkListNO(uLinkList, newUPositions, utilityInTXN));
                        sumUtility += utilityInTXN;

                        upperBound += ubInTXN;
                    }

                }
                //searchSpaceCount++;
                //boolean Dominated = false;
                //sumUtility >= minUtility
                int newSupport=frequencyOfProjectedDB(newProjectULinkListDB);
                if (!isDominated(newSupport,sumUtility)) {
                    //Dominated=true;
                    candidateCount++;
                    prefix.add(addItem);
                    skylineFU.put(newSupport, sumUtility);
                    skylinePatternByFrequency.put(newSupport,new ArrayList<Integer>(prefix));
                    ParetoDominated();
                    prefix.remove(prefix.size() - 1);
                }
                // upperBound >= minUtility
                if (!isDominated(newSupport,upperBound)) {
                    prefix.add(addItem);
                    // call the function
                    runSkylineSM(newProjectULinkListDB);
                    prefix.remove(prefix.size() - 1);
                }
            }
        }
    }

    /**
     * S-concatenation
     * <p>
     * each addItem (candidate item) has multiple index in the sequence
     * each index can be s-concatenation with multiple UPositions before this index
     * but these UPositions s-concatenation with the same index are regarded as one sequence
     * so for each index, choose the UPositionNO with maximal utility
     * <p>
     * candidate sequences are evaluated by (prefix utility + remaining utility) (PU)
     *
     * @param projectedDB:              database
     * @param mapItemSConcatenationSwu: upper-bound of addItem
     */
    protected void sConcatenation(ArrayList<ProjectULinkListNO> projectedDB,
                                  HashMap<Integer, LastId> mapItemSConcatenationSwu) throws IOException {
        for (Map.Entry<Integer, LastId> entry : mapItemSConcatenationSwu.entrySet()) {
            //entry.getValue().swu >= minUtility
            int support = frequencyOfProjectedDB(projectedDB);
            if (!isDominated(support,entry.getValue().swu)) {
                //candidateCount += 1;
                searchSpaceCount++;
                int addItem = entry.getKey();
                int sumUtility = 0;
                int upperBound = 0;

                ArrayList<ProjectULinkListNO> newProjectULinkListDB = new ArrayList<ProjectULinkListNO>();
                for (ProjectULinkListNO projectULinkList : projectedDB) {
                    ULinkList uLinkList = projectULinkList.getULinkList();
                    ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();

                    Integer[] itemIndices = uLinkList.getItemIndices(addItem);
                    if (itemIndices == null)  // addItem should be in the transaction
                        continue;
                    int utilityInTXN = 0;
                    int ubInTXN = 0;

                    ArrayList<UPositionNO> newUPositions = new ArrayList<UPositionNO>();

                    /*
                     * each addItem has multiple index (will become new UPositionNO) in the
                     * sequence, each index (will become new UPositionNO) can be s-concatenation
                     * with multiple UPositions (contain position of last item in prefix)
                     * before this index, but multiple UPositions s-concatenation with the same
                     * index are regarded as one new UPositionNO, so for each index, choose the
                     * maximal utility of UPositions before this index as prefix utility for
                     * this index.
                     */

                    int maxPositionUtility = 0;
                    int maxPositionStart = -1;
                    int uPositionNextItemsetPos = -1;
                    int addItemInd;
                    for (int i = 0, j = 0; j < itemIndices.length; j++)
                    {
                        addItemInd = itemIndices[j];
                        for (; i < uPositions.size(); i++)
                        {
                            uPositionNextItemsetPos = uLinkList.nextItemsetPos(uPositions.get(i).index());

                            // 1. next itemset should be in transaction
                            // 2. addItem should be after or equal to the next itemset of UPositionNO
                            if (uPositionNextItemsetPos != -1 && uPositionNextItemsetPos <= addItemInd) {
                                if (maxPositionUtility < uPositions.get(i).utility()) {
                                    maxPositionUtility = uPositions.get(i).utility();
                                    maxPositionStart = uPositions.get(i).start();
                                }
                            } else {
                                break;
                            }
                        }

                        // maxPositionUtility is initialized outside the loop,
                        // will be the same or larger than before
                        if (maxPositionUtility != 0)
                        {
                            int curUtility = uLinkList.utility(addItemInd) + maxPositionUtility;

                            newUPositions.add(new UPositionNO(maxPositionStart, addItemInd, curUtility));
                            utilityInTXN = Math.max(utilityInTXN, curUtility);

                            ubInTXN = Math.max(ubInTXN, getUpperBound(uLinkList, addItemInd, curUtility));
                        }
                    }

                    // if exist new positions, update the sumUtility and upper-bound
                    if (newUPositions.size() > 0)
                    {

                        newProjectULinkListDB.add(
                                new ProjectULinkListNO(uLinkList, newUPositions, utilityInTXN));

                        sumUtility += utilityInTXN;
                        upperBound += ubInTXN;
                    }

                }
                //searchSpaceCount++;
                int newSupport=frequencyOfProjectedDB(newProjectULinkListDB);
                if (!isDominated(newSupport,sumUtility)) {
                    candidateCount++;
                    prefix.add(-1);
                    prefix.add(addItem);
                    skylineFU.put(newSupport, sumUtility);
                    skylinePatternByFrequency.put(newSupport,new ArrayList<Integer>(prefix));
                    ParetoDominated();

                    prefix.remove(prefix.size() - 1);
                    prefix.remove(prefix.size() - 1);
                }
                // upperBound >= minUtility
                if (!isDominated(newSupport,upperBound)) {
                    prefix.add(-1);
                    prefix.add(addItem);
                    // call the function
                    runSkylineSM(newProjectULinkListDB);
                    prefix.remove(prefix.size() - 1);
                    prefix.remove(prefix.size() - 1);
                }
            }
        }
    }

    /**
     *
     * Example for check of S-Concatenation
     * <[(3:25)], [(1:32) (2:18) (4:10) (5:8)], [(2:12) (3:40) (5:1)]> 146
     * Pattern: 3 -1 2
     * UPositions: (3:25), (3:40)
     * For
     * addItemInd = firstPosOfItemByName = (2:18)
     *   UPositionNO = (3:25)
     *   uPositionNextItemsetPos = [(1:32) (2:18) (4:10) (5:8)]
     *   maxPositionUtility = 25
     *   UPositionNO = (3:40)
     *   uPositionNextItemsetPos = -1 -> break
     * newUPosition = 25 + 18
     * addItemInd = (2:12)
     *   UPositionNO = (3:40)
     *   uPositionNextItemsetPos = -1 -> break
     * newUPosition = 25 + 12
     * End
     */

    /**
     * PEU
     *
     * @param uLinkList
     * @param index
     * @param curUtility
     * @return
     */
    protected int getUpperBound(ULinkList uLinkList, int index, int curUtility) {
        return curUtility + uLinkList.remainUtility(index);
    }

    /**
     * PEU
     *
     * @param projectULinkList
     * @return
     */
    protected int getItemUpperBound(ProjectULinkListNO projectULinkList) {
        ULinkList uLinkList = projectULinkList.getULinkList();
        ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();
        int upperBound = 0;
        byte count = 0;
        for (UPositionNO uPosition : uPositions) {
            count++;
            int localPeu = uPosition.utility() + uLinkList.remainUtility(uPosition.index());
            if (localPeu > upperBound) {
                upperBound = localPeu;
                firstPEU = true;
                if (count != 1) {
                    firstPEU = false;
                    break;
                }
            }
        }

        // return upper-bound
        return upperBound;
    }

    /**
     * reset remaining utility for not removed item.
     */
    void firstRemoveItem() {
        for (ULinkList uLinkList : uLinkListDB) {
            int remainingUtility = 0;
            for (int i = uLinkList.length() - 1; i >= 0; --i) {
                int item = uLinkList.itemName(i);

                if (!isRemove[item]) {
                    uLinkList.setRemainUtility(i, remainingUtility);
                    remainingUtility += uLinkList.utility(i);
                }
            }
        }
        dbUpdated = false;
    }

    /**
     * items appear after prefix (including I-Concatenation and S-Concatenation item) in difference
     * sequences;
     * sum these MEU for each item as their upper bounds under prefix
     * PEU = max{position.utility + position.remaining utility}
     * should not add sequence utility of same sequence more than once
     * used for removing items to reduce remaining utility
     */

    /**
     * Get MapItemExtension utility
     *
     * @param projectULinkListDB
     * @return
     */
    protected HashMap<Integer, LastId> getMapItemExtensionUtility(
            ArrayList<ProjectULinkListNO> projectULinkListDB) {
        HashMap<Integer, LastId> mapItemExtensionUtility = new HashMap<Integer, LastId>();

        //int sid=0;
        Map<Integer, Integer> sidMap = new HashMap<Integer, Integer>();
        for (ProjectULinkListNO projectULinkList : projectULinkListDB)
        {
            ULinkList uLinkList = projectULinkList.getULinkList();
            ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();
            int swuInT = getItemUpperBound(projectULinkList);

            UPositionNO uPosition = uPositions.get(0);
            Map<Integer, Integer> itemquantity = new HashMap<Integer, Integer>();
            for (int i = uPosition.index() + 1; i < uLinkList.length(); ++i)
            {
                int item = uLinkList.itemName(i);
                if (!isRemove[item])
                {
                    LastId lastId = mapItemExtensionUtility.get(item);
                    if (lastId == null) {

                        mapItemExtensionUtility.put(item, new LastId(swuInT, uLinkList));

                    } else
                    {
                        if (lastId.uLinkList != uLinkList)
                        {
                            lastId.swu += swuInT;
                            lastId.uLinkList = uLinkList;

                        }
                    }
                }
            }

        }
        for(Map.Entry<Integer, LastId> entry : mapItemExtensionUtility.entrySet()) {
            int item = entry.getKey();
            LastId lastId = entry.getValue();

            mapItemExtensionUtility.put(item, lastId);
        }
        return mapItemExtensionUtility;
    }

    /**
     * Funtion of removeItem, using the position of remaining utility
     * used for mapItemSwu(swu = position.utility + position.remaining utility)
     *
     * @param projectULinkListDB
     */
    protected void removeItem(ArrayList<ProjectULinkListNO> projectULinkListDB) {
        if(!dbUpdated)
            return;
        for (ProjectULinkListNO projectULinkList : projectULinkListDB) {
            ULinkList uLinkList = projectULinkList.getULinkList();
            ArrayList<UPositionNO> uPositions = projectULinkList.getUPositions();
            int positionIndex = uPositions.get(0).index();
            int remainingUtility = 0;

            for (int i = uLinkList.length() - 1; i >= positionIndex; --i) {
                int item = uLinkList.itemName(i);

                if (!isRemove[item]) {
                    uLinkList.setRemainUtility(i, remainingUtility);
                    remainingUtility += uLinkList.utility(i);
                } else {  // Removed items are kept for correct remaining-utility recomputation (do not physically delete).
                    // no, someone >= minUtility should reset remaining utility
                    uLinkList.setRemainUtility(i, remainingUtility);
                }
            }
        }
        dbUpdated = false;
    }

    @Override
    public String toString() {
        return "Skyline-SMMiner{" +

                ", DB= '" + pathname.split("/")[pathname.split("/").length - 1] +
                ", candidateCount= " + candidateCount +
                '}';
    }

    public ArrayList<String> getResults() {
        ArrayList<String> ret = new ArrayList<String>();
        ret.add("Skyline-SMMiner");

        ret.add("" + candidateCount);
        return ret;
    }

    /**
     * Print statistics about the algorithm execution
     */
    public void printStatistics()  {
        for(Map.Entry<Integer, ArrayList<Integer>> entry : skylinePatternByFrequency.entrySet()) {
            System.out.println( entry.getValue()+"      support: "+entry.getKey()+"      utility: "+ skylineFU.get(entry.getKey()));
        }
        System.out.println("=============  Skyline-FU-SM ALGORITHM - STATS ============");
        System.out.println("time: " + (System.currentTimeMillis() - currentTime)/1000.0 + " s");
        System.out.println("Max memory: " + MemoryLogger.getInstance().getMaxMemory() + "  MB");
        System.out.println("Candidates: " + candidateCount);
        System.out.println("Search space size: "+ searchSpaceCount);
        System.out.println("Skyline patterns number: " + skylineFU.size());
    }

}
