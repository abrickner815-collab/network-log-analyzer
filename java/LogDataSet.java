//LogDataSet stores all the requests in an array and performs the counting, time filtering, and alert detection
import java.io.File;
import java.io.IOException;
// writes text to a file
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
//Represents a date and time so we can compare requests and select time ranges.
import java.time.LocalDateTime;
//Defines the timestamp format, such as 2026-12-06T10:05:00.
import java.time.format.DateTimeFormatter;
//Handles timestamps that cannot be converted into dates and times.
import java.time.format.DateTimeParseException;
//Makes date validation strict, so a date such as February 30 is rejected.
import java.time.format.ResolverStyle;
import java.util.Scanner;

/** Stores log events and calculates statistics using arrays and loops. */
public class LogDataSet {
    private LogEvent[] events = new LogEvent[0];
    private File loadedFile;
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter
            .ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    public static LocalDateTime parseTime(String text) {
        return LocalDateTime.parse(text, TIMESTAMP);
    }

    // Builds a separate array so a failed load preserves the previous data.
    public void load(File file) throws IOException {
        File source = file.getCanonicalFile();
        LogEvent[] loaded = new LogEvent[0];
        try (Scanner input = new Scanner(source, "UTF-8")) {
            if (!input.hasNextLine()) {
                throw new IOException("Expected plain, unquoted CSV with the header timestamp,ip,status.");
            }
            String header = input.nextLine();
            if (!header.replace("\uFEFF", "").replace(" ", "")
                    .equalsIgnoreCase("timestamp,ip,status")) {
                throw new IOException("Expected plain, unquoted CSV with the header timestamp,ip,status.");
            }
            int lineNumber = 1;
            while (input.hasNextLine()) {
                String line = input.nextLine();
                lineNumber++;
                if (!line.isBlank()) {
                    String[] fields = line.split(",", -1);
                    try {
                        if (line.contains("\"")) {
                            throw new IllegalArgumentException("Use plain, unquoted CSV fields: timestamp,ip,status.");
                        }
                        if (fields.length != 3) {
                            throw new IllegalArgumentException("Expected three comma-separated fields.");
                        }
                        LocalDateTime time = parseTime(fields[0]);
                        String ip = fields[1].trim();
                        int status = Integer.parseInt(fields[2].trim());
                        LogEvent event = new LogEvent(time, ip, status);

                        // Extends the array in a similar way to 'add' in HW7's DataSet.
                        LogEvent[] expanded = new LogEvent[loaded.length + 1];
                        for (int i = 0; i < loaded.length; i++) {
                            expanded[i] = loaded[i];
                        }
                        expanded[loaded.length] = event;
                        loaded = expanded;
                    } catch (IllegalArgumentException error) {
                        throw new IOException("Line " + lineNumber + ": " + error.getMessage(), error);
                    } catch (DateTimeParseException error) {
                        throw new IOException("Line " + lineNumber + ": invalid timestamp.", error);
                    }
                }
            }
            if (input.ioException() != null) {
                throw new IOException("Could not finish reading the file.", input.ioException());
            }
        }
        events = loaded;
        loadedFile = source;
    }

    public boolean isLoaded() {
        return loadedFile != null;
    }
    public String getLoadedFilename() {
    if (loadedFile == null) {
        return "None";
    }
    return loadedFile.getName();
}

    // The UI also checks this before asking for analysis options.
    private void requireLoaded() {
        if (!isLoaded()) {
            throw new IllegalStateException("Load a CSV file first using the load command.");
        }
    }

    public int size() {
        return events.length;
    }

    private boolean inRange(LogEvent event, LocalDateTime start, LocalDateTime end) {
        if (start == null) {
            return true;
        }
        return !event.getTimestamp().isBefore(start) && event.getTimestamp().isBefore(end);
    }

    private void validateRange(LocalDateTime start, LocalDateTime end) {
        requireLoaded();
        if (start == null && end == null) {
            return;
        }
        if (start == null || end == null) {
            throw new IllegalArgumentException("Provide both start and end, or select all times.");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Start must precede end.");
        }
    }

    public int countRequests(String ip, LocalDateTime start, LocalDateTime end) {
        validateRange(start, end);
        int count = 0;
        for (int i = 0; i < events.length; i++) {
            if (inRange(events[i], start, end)) {
                if (ip == null || events[i].getIp().equals(ip)) {
                    count++;
                }
            }
        }
        return count;
    }
    public String[] requestsForIp(String ip, LocalDateTime start,
        LocalDateTime end) {

    if (ip == null || ip.equals("")) {
        throw new IllegalArgumentException("Enter an IP address.");
    }

    int count = countRequests(ip, start, end);
    String[] results = new String[count];
    int next = 0;

    for (int i = 0; i < events.length; i++) {
        if (events[i].getIp().equals(ip)
                && inRange(events[i], start, end)) {

            results[next] = events[i].getTimestamp().format(TIMESTAMP)
                    + " | " + events[i].getIp()
                    + " | " + events[i].getStatus();

            next++;
        }
    }

    return results;
}

    // Store each matching IP once in a String array.
    private String[] uniqueIps(LocalDateTime start, LocalDateTime end) {
        String[] ips = new String[events.length];
        int count = 0;
        for (int i = 0; i < events.length; i++) {
            if (inRange(events[i], start, end)) {
                boolean found = false;
                for (int j = 0; j < count; j++) {
                    if (ips[j].equals(events[i].getIp())) {
                        //found keeps track of whether the current IP address is already in the array.
                        found = true;
                    }
                }
                if (!found) {
                    ips[count] = events[i].getIp();
                    count++;
                }
            }
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = ips[i];
        }
        return result;
    }

    public String summary(LocalDateTime start, LocalDateTime end) {
        validateRange(start, end);
        int[] statusCounts = new int[600];
        LocalDateTime first = null;
        LocalDateTime last = null;
        int total = 0;
        for (int i = 0; i < events.length; i++) {
            if (inRange(events[i], start, end)) {
                total++;
                statusCounts[events[i].getStatus()]++;
                LocalDateTime time = events[i].getTimestamp();
                if (first == null || time.isBefore(first)) {
                    first = time;
                }
                if (last == null || time.isAfter(last)) {
                    last = time;
                }
            }
        }
        String[] ips = uniqueIps(start, end);
        String result = "Requests: " + total + "\nUnique IPs: " + ips.length;
        if (first != null) {
            result = result + "\nFirst request: " + first.format(TIMESTAMP);
            result = result + "\nLast request: " + last.format(TIMESTAMP);
        }
        result = result + "\nHTTP status counts:";
        for (int status = 100; status < statusCounts.length; status++) {
            if (statusCounts[status] > 0) {
                result = result + "\n  " + status + ": " + statusCounts[status];
            }
        }
        return result;
    }

    public String[] topIps(int limit, LocalDateTime start, LocalDateTime end) {
        validateRange(start, end);
        if (limit <= 0) {
            throw new IllegalArgumentException("The limit must be positive.");
        }
        String[] ips = uniqueIps(start, end);
        int[] counts = new int[ips.length];
        for (int i = 0; i < ips.length; i++) {
            counts[i] = countRequests(ips[i], start, end);
        }

        // Selection sort keeps each IP next to its request count.
        for (int i = 0; i < ips.length; i++) {
            int best = i;
            for (int j = i + 1; j < ips.length; j++) {
                if (counts[j] > counts[best]
                        || (counts[j] == counts[best] && ips[j].compareTo(ips[best]) < 0)) {
                    best = j;
                }
            }
            String savedIp = ips[i];
            ips[i] = ips[best];
            ips[best] = savedIp;
            int savedCount = counts[i];
            counts[i] = counts[best];
            counts[best] = savedCount;
        }
        int resultSize = Math.min(limit, ips.length);
        String[] results = new String[resultSize];
        for (int i = 0; i < results.length; i++) {
            results[i] = ips[i] + " - " + counts[i] + " requests";
        }
        return results;
    }
    private LocalDateTime intervalStart(LocalDateTime time) {
    int minute = time.getMinute() / 5 * 5;
    return time.withMinute(minute).withSecond(0).withNano(0);
}

public String[] intervalCounts(LocalDateTime start, LocalDateTime end) {
    validateRange(start, end);

    LocalDateTime[] intervals = new LocalDateTime[events.length];
    int[] counts = new int[events.length];
    int intervalCount = 0;

    for (int i = 0; i < events.length; i++) {
        if (inRange(events[i], start, end)) {
            LocalDateTime time = events[i].getTimestamp();
            LocalDateTime interval = intervalStart(time);

            int match = -1;

            for (int j = 0; j < intervalCount; j++) {
                if (intervals[j].equals(interval)) {
                    match = j;
                }
            }

            if (match == -1) {
                match = intervalCount;
                intervals[match] = interval;
                intervalCount++;
            }

            counts[match]++;
        }
    }

    // Sort the intervals from earliest to latest.
    for (int i = 0; i < intervalCount; i++) {
        int earliest = i;

        for (int j = i + 1; j < intervalCount; j++) {
            if (intervals[j].isBefore(intervals[earliest])) {
                earliest = j;
            }
        }

        LocalDateTime savedTime = intervals[i];
        intervals[i] = intervals[earliest];
        intervals[earliest] = savedTime;

        int savedCount = counts[i];
        counts[i] = counts[earliest];
        counts[earliest] = savedCount;
    }

    String[] results = new String[intervalCount];

    for (int i = 0; i < intervalCount; i++) {
        results[i] = intervals[i].format(TIMESTAMP)
                + " | " + counts[i] + " requests";
    }

    return results;
}
public String[] getHeatmapIps(LocalDateTime start, LocalDateTime end) {
    validateRange(start, end);
    return uniqueIps(start, end);
}

public LocalDateTime[] getHeatmapIntervals(
        LocalDateTime start, LocalDateTime end) {

    validateRange(start, end);

    LocalDateTime[] intervals = new LocalDateTime[events.length];
    int count = 0;

    for (int i = 0; i < events.length; i++) {
        if (inRange(events[i], start, end)) {
            LocalDateTime time = events[i].getTimestamp();
            LocalDateTime interval = intervalStart(time);

            boolean found = false;

            for (int j = 0; j < count; j++) {
                if (intervals[j].equals(interval)) {
                    found = true;
                }
            }

            if (!found) {
                intervals[count] = interval;
                count++;
            }
        }
    }

    // Sort the interval starting times.
    for (int i = 0; i < count; i++) {
        int earliest = i;

        for (int j = i + 1; j < count; j++) {
            if (intervals[j].isBefore(intervals[earliest])) {
                earliest = j;
            }
        }

        LocalDateTime savedTime = intervals[i];
        intervals[i] = intervals[earliest];
        intervals[earliest] = savedTime;
    }

    // Return only the positions that contain interval times.
    LocalDateTime[] results = new LocalDateTime[count];

    for (int i = 0; i < count; i++) {
        results[i] = intervals[i];
    }

    return results;
}

public int[][] buildHeatmapCounts(String[] ips,
        LocalDateTime[] intervals,
        LocalDateTime start, LocalDateTime end, boolean only401) {

    validateRange(start, end);

    int[][] counts = new int[ips.length][intervals.length];

    for (int row = 0; row < ips.length; row++) {
        for (int col = 0; col < intervals.length; col++) {
            for (int i = 0; i < events.length; i++) {

                if (events[i].getIp().equals(ips[row])
                        && inRange(events[i], start, end)) {

                    LocalDateTime time = events[i].getTimestamp();
                    LocalDateTime interval = intervalStart(time);

                    if (interval.equals(intervals[col])) {
                        if (only401 == false || events[i].getStatus() == 401) {
                        counts[row][col]++;
                        }
                    }
                }
            }
        }
    }

    return counts;
}

    public String[] find401Alerts(int threshold, LocalDateTime start, LocalDateTime end) {
        validateRange(start, end);
        if (threshold <= 0) {
            throw new IllegalArgumentException("The threshold must be positive.");
        }
        String[] ips = new String[events.length];
        LocalDateTime[] intervals = new LocalDateTime[events.length];
        int[] counts = new int[events.length];
        int groupCount = 0;

        for (int i = 0; i < events.length; i++) {
            if (events[i].getStatus() == 401 && inRange(events[i], start, end)) {
                LocalDateTime time = events[i].getTimestamp();
                LocalDateTime interval = intervalStart(time);
                int match = -1;
                for (int j = 0; j < groupCount; j++) {
                    if (ips[j].equals(events[i].getIp()) && intervals[j].equals(interval)) {
                        match = j;
                    }
                }
                if (match == -1) {
                    match = groupCount;
                    ips[match] = events[i].getIp();
                    intervals[match] = interval;
                    groupCount++;
                }
                counts[match]++;
            }
        }

        // Sort groups by time, then by IP, even if file rows were out of order.
        for (int i = 0; i < groupCount; i++) {
            int first = i;
            for (int j = i + 1; j < groupCount; j++) {
                if (intervals[j].isBefore(intervals[first])
                        || (intervals[j].equals(intervals[first]) && ips[j].compareTo(ips[first]) < 0)) {
                    first = j;
                }
            }
            LocalDateTime savedTime = intervals[i];
            intervals[i] = intervals[first];
            intervals[first] = savedTime;
            String savedIp = ips[i];
            ips[i] = ips[first];
            ips[first] = savedIp;
            int savedCount = counts[i];
            counts[i] = counts[first];
            counts[first] = savedCount;
        }
        int alertCount = 0;
        for (int i = 0; i < groupCount; i++) {
            if (counts[i] >= threshold) {
                alertCount++;
            }
        }
        String[] alerts = new String[alertCount];
        int next = 0;
        for (int i = 0; i < groupCount; i++) {
            if (counts[i] >= threshold) {
                alerts[next] = intervals[i].format(TIMESTAMP) + " to "
                        + intervals[i].plusMinutes(5).format(TIMESTAMP)
                        + " | " + ips[i] + " | " + counts[i] + " HTTP 401 Unauthorized responses";
                next++;
            }
        }
        return alerts;
    }

    public String report(int threshold, LocalDateTime start, LocalDateTime end) {
        validateRange(start, end);
        String range = "All times";
        if (start != null) {
            range = start.format(TIMESTAMP) + " to " + end.format(TIMESTAMP);
        }
        String result = "Network Log Analyzer\nRange: " + range + " (end excluded)\n\n";
        result = result + summary(start, end) + "\n\nTop IPs\n";
        String[] top = topIps(10, start, end);
        for (int i = 0; i < top.length; i++) {
            result = result + top[i] + "\n";
        }
        result = result + "\n401 Unauthorized alerts (threshold " + threshold + ")\n";
        result = result + "Only requests in the selected range count toward fixed five-minute intervals.\n";
        String[] alerts = find401Alerts(threshold, start, end);
        for (int i = 0; i < alerts.length; i++) {
            result = result + alerts[i] + "\n";
        }
        return result;
    }

    // Protect the source even if the user spells its path differently.
    public void checkReportFile(File file) throws IOException {
        requireLoaded();
        File destination = file.getCanonicalFile();
        if (destination.equals(loadedFile)) {
            throw new IOException("Choose a different filename. The loaded CSV cannot be overwritten.");
        }
        if (destination.exists() && loadedFile.exists()
                && Files.isSameFile(destination.toPath(), loadedFile.toPath())) {
            throw new IOException("Choose a different filename. The loaded CSV cannot be overwritten.");
        }
        if (destination.isDirectory()) {
            throw new IOException("Choose a report filename, not a folder.");
        }
    }

    // Existing callers get the safe default: an existing report is preserved.
    public void saveReport(File file, int threshold, LocalDateTime start, LocalDateTime end) throws IOException {
        saveReport(file, threshold, start, end, false);
    }

    public void saveReport(File file, int threshold, LocalDateTime start,
            LocalDateTime end, boolean replaceExisting) throws IOException {
        checkReportFile(file);
        File destination = file.getCanonicalFile();
        if (destination.exists() && !replaceExisting) {
            throw new IOException("The report already exists. Confirm replacement using the save command.");
        }
        String text = report(threshold, start, end);

        // Finish writing a temporary file before replacing the destination.
        File temporary = File.createTempFile("log-report-", ".tmp", destination.getParentFile());
        try {
            try (PrintWriter output = new PrintWriter(temporary, "UTF-8")) {
                output.print(text);
                if (output.checkError()) {
                    throw new IOException("Could not finish writing the report.");
                }
            }
            checkReportFile(destination);
            if (replaceExisting) {
                Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temporary.toPath(), destination.toPath());
            }
        //finally is a block that runs after a try block, whether the operation succeeds or throws an error
        } finally {
            temporary.delete();
        }
    }
}
