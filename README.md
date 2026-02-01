# SFUMiner

SFUMiner is an implementation of Skyline Frequency-Utility Sequential Pattern Mining.
It mines skyline patterns in the (frequency, utility) space from a sequence database
using projection-based search with pruning via skyline dominance tests.

Author: Xingyu Wang

## Project Layout

- `skyline/`: Java source code (package `SFU_SM`)
- `datasets/`: Example sequence databases
- `out/`: Compiled classes (if you build locally)

## Data Format

Each line is one sequence. Items are written as `item[utility]`.
Itemsets are separated by `-1`, and the sequence ends with `-2`.
The sequence utility can be provided after `-2` (e.g., `SUtility:702`).

Example:
```
1137[24] 4477[14] -1 927[40] -1 -2 SUtility:702
```

## Build

Requires JDK 8+.

PowerShell build example from the repository root:
```
javac -d out (Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```

## Run

Use the provided entry points:

```
java -cp out SFU_SM.SFUMinerTest <inputFile> [outputFile]
```

There is also `SFU_SM.SFUMinerNOTest` for the alternative implementation.

## Notes

- If `outputFile` is provided, the miner writes a full skyline list plus summary statistics.
- Update the default dataset path inside `SFUMinerTest` or pass a path via CLI.
