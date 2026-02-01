package SFU_SM;

import java.io.IOException;

/**
 * SFUMinerNOTest
 *
 * A simple entry for running SFUMinerNO (Non-overlapping Frequency version)
 * on a given dataset.
 *
 * Author: Xingyu Wang
 */
public class SFUMinerNOTest {

    /**
     * Usage (optional):
     *   java SFU_SM.SFUMinerNOTest <inputFile> [outputFile]
     *
     * Notes:
     * - In IDE debug mode, you can ignore args and just set the default path below.
     * - outputFile is optional (consistent with the original SFUMinerTest style).
     */
    public static void main(String[] args) {
        // 1) Parse arguments or set default paths here
        String inputFile;
        String outputFile = null; // optional

        if (args.length >= 1) {
            inputFile = args[0];
            if (args.length >= 2) {
                outputFile = args[1];
            }
        } else {
            // TODO: Replace with your local dataset path
            inputFile = "D:\\wxy\\Skyline-FU\\code\\SFUSM-P\\datasets\\BIBLE.txt";
            // outputFile = "output/sfu_no_results.txt";
        }

        // 2) Run miner
        SFUMinerNO miner = new SFUMinerNO(inputFile, outputFile);
        try {
            miner.runAlgo();
            miner.printStatistics();
        } catch (IOException e) {
            System.err.println("[SFUMinerNOTest] IO error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("[SFUMinerNOTest] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
