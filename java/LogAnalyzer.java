//LogAnalyzer contains the main method and the interactive command loop, 
// which asks for user input and displays the results.
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

//Handles console interaction while LogDataSet performs the analysis. 
public class LogAnalyzer {
    private LogDataSet data;
    private Scanner input;
    private LocalDateTime start;
    private LocalDateTime end;

    public LogAnalyzer() {
        data = new LogDataSet();
        input = new Scanner(System.in);
    }

    private String prompt(String message) {
        System.out.print(message);
        return input.nextLine();
    }

    private int positiveInt(String message) {
        while (true) {
            String answer = prompt(message);
            if (answer.equalsIgnoreCase("help")) {
                System.out.println("Enter a positive whole number, such as 3. The program is asking for a number here.");
            } else {
                // Scanner accepts spaces around a number, like nextInt in homework.
                try (Scanner numberInput = new Scanner(answer)) {
                    if (numberInput.hasNextInt()) {
                        int value = numberInput.nextInt();
                        if (value > 0 && !numberInput.hasNext()) {
                            return value;
                        }
                    }
                }
                System.out.println("Enter a positive whole number, such as 3, or type help.");
            }
        }
    }

    private void saveCommand() throws IOException {
        String filename = prompt("Report file path (example: logs/report.txt): ");
        File file = new File(filename);
        data.checkReportFile(file);
        boolean replaceExisting = false;
        if (file.exists()) {
            String answer = prompt("This report already exists. Replace it? Enter yes or no: ");
            if (!answer.equalsIgnoreCase("yes")) {
                System.out.println("Save cancelled. The existing file was preserved.");
                return;
            }
            replaceExisting = true;
        }
        int threshold = positiveInt("Minimum 401 Unauthorized responses per IP per five-minute interval: ");
        data.saveReport(file, threshold, start, end, replaceExisting);
        System.out.println("Report saved to " + file);
    }

    private void printRows(String[] rows) {
        if (rows.length == 0) {
            System.out.println("No matching results.");
        }
        for (int i = 0; i < rows.length; i++) {
            System.out.println(rows[i]);
        }
    }

    public void commandLoop() {
        System.out.println("Network Log Analyzer");
        System.out.println("Type help for commands. Use load, then enter a CSV path such as logs/sample.csv.");
        while (true) {
            System.out.println("\nLoaded file: " + data.getLoadedFilename());
            if (start == null) {
                System.out.println("Time range: All times");
            } else {
                System.out.println("Time range: " + start + " to " + end);
                System.out.println("The end time is excluded.");
}
            System.out.print("\nCommand: ");
            if (!input.hasNextLine()) {
                return;
            }
            String command = input.nextLine().toLowerCase();
            try {
                if (command.equals("help")) {
                    System.out.println("load      - Load a plain, unquoted CSV file (timestamp,ip,status).");
                    System.out.println("summary   - Show request totals, unique IPs, and HTTP status counts.");
                    System.out.println("top       - Show the IP addresses with the most requests.");
                    System.out.println("range     - Select start and end times for analysis.");
                    System.out.println("all       - Clear the time filter and analyze all loaded requests.");
                    System.out.println("alerts    - Find repeated HTTP 401 Unauthorized responses from each IP.");
                    System.out.println("save      - Save the current analysis to a text report.");
                    System.out.println("help      - Show these command descriptions.");
                    System.out.println("quit      - Exit the program.");
                    System.out.println("requests  - Show requests from one IP in the selected time range.");
                    System.out.println("intervals - Count requests in five-minute blocks within the selected range.");
                    System.out.println("heatmap   - Draw request counts by IP and five-minute interval.");
                    System.out.println("File paths are relative to the folder where you started the program, or can be full paths.");
                    System.out.println("CSV source addresses must be IPv4, such as 192.0.2.10.");
                    System.out.println("Times use yyyy-MM-ddTHH:mm:ss. Ranges include start and exclude end.");
                } else if (command.equals("load")) {
                    String filename = prompt("CSV file path (logs/sample.csv, or sample.csv if it is in the current folder): ");
                    File file = new File(filename);
                    data.load(file);
                    start = null;
                    end = null;
                    System.out.println("Loaded " + data.size() + " requests. Range reset to all times.");
                } else if (!data.isLoaded() && (command.equals("summary") || command.equals("top")
                        || command.equals("heatmap")
                        || command.equals("requests") || command.equals("intervals")
                        || command.equals("range") || command.equals("all")
                        || command.equals("alerts") || command.equals("save"))) {
                    System.out.println("Load a CSV file first using the load command.");
                } else if (command.equals("summary")) {
                    System.out.println(data.summary(start, end));
                } else if (command.equals("intervals")) {
                    System.out.println("Interval start | Request count");
                    String[] results = data.intervalCounts(start, end);
                    printRows(results);
                } else if (command.equals("heatmap")) {
                    int choice = positiveInt("Enter 1 for all requests or 2 for 401 Unauthorized: ");
                    if (choice != 1 && choice != 2) {
                            throw new IllegalArgumentException("Choose 1 or 2.");
                        }
                    boolean only401 = false;
                    String title = "All requests";

                    if (choice == 2) {
                            only401 = true;
                            title = "401 Unauthorized requests";
                        }
                    String[] ips = data.getHeatmapIps(start, end);
                    LocalDateTime[] intervals = data.getHeatmapIntervals(start, end);
                    int[][] counts = data.buildHeatmapCounts(
                    ips, intervals, start, end, only401);
                    HeatmapView view = new HeatmapView();
                    view.show(ips, intervals, counts, title);
                } else if (command.equals("top")) {
                    int limit = positiveInt("How many IPs? ");
                    String[] results = data.topIps(limit, start, end);
                    printRows(results);
                } else if (command.equals("requests")) {
                    String ip = prompt("Source IP address: ");
                    String[] results = data.requestsForIp(ip, start, end);
                    System.out.println("Timestamp | Source IP | HTTP status");
                    printRows(results);
                } else if (command.equals("range")) {
                    String startText = prompt("Start time (example: 2026-12-06T10:05:00): ");
                    LocalDateTime newStart = LogDataSet.parseTime(startText);
                    String endText = prompt("End time, excluded (example: 2026-12-06T10:10:00): ");
                    LocalDateTime newEnd = LogDataSet.parseTime(endText);
                    if (!newStart.isBefore(newEnd)) {
                        throw new IllegalArgumentException("Start must precede end.");
                    }
                    start = newStart;
                    end = newEnd;
                    int count = data.countRequests(null, start, end);
                    System.out.println("Time range selected. " + count + " requests.");
                } else if (command.equals("all")) {
                    start = null;
                    end = null;
                    System.out.println("Selected all times.");
                } else if (command.equals("alerts")) {
                    System.out.println("Alerts count HTTP 401 Unauthorized responses from each IP.");
                    System.out.println("Example block: 10:05:00 up to 10:10:00, with 10:10:00 excluded.");
                    System.out.println("Only requests in the selected range count toward each fixed five-minute interval.");
                    int threshold = positiveInt("Minimum 401 Unauthorized responses per IP per interval: ");
                    String[] results = data.find401Alerts(threshold, start, end);
                    printRows(results);
                } else if (command.equals("save")) {
                    saveCommand();
                } else if (command.equals("quit")) {
                    System.out.println("Goodbye!");
                    return;
                } else {
                    System.out.println("Type help for commands.");
                }
            } catch (DateTimeParseException error) {
                System.out.println("Invalid time. Example: 2026-11-22T10:00:00");
            } catch (NumberFormatException error) {
                System.out.println("Enter a positive whole number.");
            } catch (IllegalArgumentException error) {
                System.out.println("Error: " + error.getMessage());
            } catch (IllegalStateException error) {
                System.out.println("Error: " + error.getMessage());
            } catch (IOException error) {
                System.out.println("Error: " + error.getMessage());
            } catch (NoSuchElementException error) {
                return;
            }
        }
    }

    //My project is a Java program that analyzes web server logs. Right now, 
    // I’m using simulated data with a timestamp, source IP address, 
    // and HTTP status code for each request. 
    // Users can load a file, see which IP addresses make the most requests, 
    // select a time range, and save an analysis report. 
    // The program can also flag IP addresses that receive repeated 
    // HTTP 401 Unauthorized responses within a five-minute interval.
    public static void main(String[] args) {
        LogAnalyzer program = new LogAnalyzer();
        program.commandLoop();
        program.input.close();
    }
}
