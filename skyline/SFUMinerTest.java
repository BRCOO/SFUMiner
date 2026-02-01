package SFU_SM;

import java.io.IOException;

/**
 * SFUMinerTest
 *
 * A simple entry for running SFUMiner on a given dataset.
 *
 * Author: Xingyu Wang
 */
public class SFUMinerTest {

    /**
     * Usage:
     *   java SFU_SM.SFUMinerTest <inputFile> [outputFile]
     *
     * Notes:
     * - outputFile is optional. Current SFUMiner may not persist results if writeToFile is empty.
     * - This test only runs the miner and prints statistics.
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
            inputFile ="D:\\wxy\\Skyline-FU\\code\\SFUSM-P\\datasets\\tafeng.txt";
            // outputFile = "output/sfu_results.txt";
        }

        // 2) Run miner
        SFUMiner miner = new SFUMiner(inputFile, outputFile);
        try {
            miner.runAlgo();
            miner.printStatistics();
        } catch (IOException e) {
            System.err.println("[SFUMinerTest] IO error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("[SFUMinerTest] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
