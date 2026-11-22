# Network Log Analyzer

CIS 284 Java final project by Aidan Brickner.

## Initial foundation

The console currently supports `help` and `quit`. LogEvent, LogDataSet, and HeatmapView are class outlines for the proposed implementation. The Word design document specifies the planned APIs. Log loading, analysis, and graphics will be implemented in later work.

## Open and run

Open this folder in VS Code with Java support and JDK 21. Run `src/LogAnalyzer.java`, or compile and run from the project directory:

```powershell
javac -d bin src/*.java
java -cp bin LogAnalyzer
```

## Planned behavior

Load the simplified CSV format illustrated in `data/sample.csv`, find the busiest IPs and repeated 401 responses in fixed five-minute intervals, save a report, and explore a labeled heatmap with mouse selection and time-range zoom. The sample uses documentation IP addresses and invented requests.

The heatmap will use the class textbook StdDraw library. Add the course library to `lib/` when graphics implementation begins.
