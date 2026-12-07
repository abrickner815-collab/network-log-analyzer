import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Handles console interaction while LogDataSet performs the analysis. */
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
        int value = Integer.parseInt(prompt(message));
        if (value <= 0) {
            throw new IllegalArgumentException("Enter a positive whole number.");
        }
        return value;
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
        System.out.println("Type help for commands. Start with load and data/sample.csv.");
        while (true) {
            System.out.print("\nCommand: ");
            if (!input.hasNextLine()) {
                return;
            }
            String command = input.nextLine().toLowerCase();
            try {
                if (command.equals("help")) {
                    System.out.println("load, summary, top, range, all, alerts, save, help, quit");
                    System.out.println("Times use yyyy-MM-ddTHH:mm:ss. Ranges include start and exclude end.");
                } else if (command.equals("load")) {
                    String filename = prompt("CSV file path: ");
                    File file = new File(filename);
                    data.load(file);
                    start = null;
                    end = null;
                    System.out.println("Loaded " + data.size() + " requests. Range reset to all times.");
                } else if (command.equals("summary")) {
                    System.out.println(data.summary(start, end));
                } else if (command.equals("top")) {
                    int limit = positiveInt("How many IPs? ");
                    String[] results = data.topIps(limit, start, end);
                    printRows(results);
                } else if (command.equals("range")) {
                    String startText = prompt("Start time: ");
                    LocalDateTime newStart = LogDataSet.parseTime(startText);
                    String endText = prompt("End time (excluded): ");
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
                    System.out.println("Only requests in the selected range count toward each fixed five-minute interval.");
                    int threshold = positiveInt("Minimum 401 responses per IP per interval: ");
                    String[] results = data.find401Alerts(threshold, start, end);
                    printRows(results);
                } else if (command.equals("save")) {
                    String filename = prompt("Report file path: ");
                    File file = new File(filename);
                    int threshold = positiveInt("401 alert threshold for report: ");
                    data.saveReport(file, threshold, start, end);
                    System.out.println("Report saved to " + file);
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
            } catch (IOException error) {
                System.out.println("Error: " + error.getMessage());
            } catch (NoSuchElementException error) {
                return;
            }
        }
    }

    public static void main(String[] args) {
        LogAnalyzer program = new LogAnalyzer();
        program.commandLoop();
        program.input.close();
    }
}
