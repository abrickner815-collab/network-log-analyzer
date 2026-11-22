import java.util.Scanner;

/** Initial project entry point. Analysis and visualization are planned next. */
public class LogAnalyzer {
    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            System.out.println("Network Log Analyzer - initial project draft");
            System.out.println("Enter help or quit.");
            while (input.hasNextLine()) {
                String command = input.nextLine().trim().toLowerCase();
                if (command.equals("quit")) {
                    System.out.println("Goodbye!");
                    return;
                }
                if (command.equals("help")) {
                    System.out.println("Available now: help, quit");
                    System.out.println("Planned: load, summary, top, alerts, heatmap, save");
                } else {
                    System.out.println("Enter help for available commands.");
                }
            }
        }
    }
}
