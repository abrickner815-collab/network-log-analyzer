/**
 * LogEvent represents one request and stores its information
 * Represents one web request with a timestamp, source IP address, and HTTP status. 
 * Its constructor sets these fields, and getter methods let the analysis code read them.
 */
import java.time.LocalDateTime;

public class LogEvent {
    private final LocalDateTime timestamp;
    private final String ip;
    private final int status;

    public LogEvent(LocalDateTime timestamp, String ip, int status) {
        if (timestamp == null || ip == null || ip.isBlank()) {
            throw new IllegalArgumentException("A timestamp and source IP are required.");
        }
        if (!isValidIp(ip)) {
            throw new IllegalArgumentException("Expected an IPv4 address such as 192.0.2.10 (four numbers from 0 to 255).");
        }
        if (status < 100 || status > 599) {
            throw new IllegalArgumentException("HTTP status must be between 100 and 599.");
        }
        this.timestamp = timestamp;
        this.ip = ip;
        this.status = status;
    }

    // Check the four numeric parts of an IPv4 address.
    private static boolean isValidIp(String ip) {
        String[] parts = ip.split("\\.", -1);
        if (parts.length != 4) {
            return false;
        }
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].matches("[0-9]{1,3}")) {
                return false;
            }
            if (Integer.parseInt(parts[i]) > 255) {
                return false;
            }
        }
        return true;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getIp() { return ip; }
    public int getStatus() { return status; }
}
