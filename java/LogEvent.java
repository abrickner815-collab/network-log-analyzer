/**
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
        if (status < 100 || status > 599) {
            throw new IllegalArgumentException("HTTP status must be between 100 and 599.");
        }
        this.timestamp = timestamp;
        this.ip = ip;
        this.status = status;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getIp() { return ip; }
    public int getStatus() { return status; }
}
