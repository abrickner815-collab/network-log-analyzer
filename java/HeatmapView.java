import edu.textbook.StdDraw;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class HeatmapView {

    public void show(String[] ips, LocalDateTime[] intervals,
            int[][] counts, String title) {

        if (ips.length == 0 || intervals.length == 0) {
            System.out.println("No requests in the selected time range.");
            return;
        }

        int rows = ips.length;
        int columns = intervals.length;

        int maximum = 0;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                if (counts[row][col] > maximum) {
                    maximum = counts[row][col];
                }
            }
        }

        if (maximum == 0) {
            System.out.println("No matching requests. No new heatmap was drawn.");
            return;
        }

        StdDraw.setCanvasSize(1000, 650);
        StdDraw.setTitle("Network Traffic Heatmap - " + title);
        StdDraw.setXscale(-2, columns + 0.5);
        StdDraw.setYscale(-1.5, rows + 1);
        StdDraw.enableDoubleBuffering();
        StdDraw.clear(StdDraw.WHITE);

        DateTimeFormatter timeFormat =
                DateTimeFormatter.ofPattern("HH:mm");
        DateTimeFormatter dateFormat =
                DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int row = 0; row < rows; row++) {
            double y = rows - row - 0.5;

            StdDraw.setPenColor(StdDraw.BLACK);
            StdDraw.text(-1, y, ips[row]);

            for (int col = 0; col < columns; col++) {
                double x = col + 0.5;

                int shade = 255;

                if (maximum > 0) {
                    shade = 255 - (int)
                            (175.0 * counts[row][col] / maximum);
                }

                StdDraw.setPenColor(255, shade, shade);
                StdDraw.filledSquare(x, y, 0.5);

                StdDraw.setPenColor(StdDraw.BLACK);
                StdDraw.square(x, y, 0.5);
                StdDraw.text(x, y,
                        Integer.toString(counts[row][col]));
            }
        }

        for (int col = 0; col < columns; col++) {
            double x = col + 0.5;

            StdDraw.text(x, -0.3,
                    intervals[col].format(timeFormat));
            StdDraw.text(x, -0.6,
                    intervals[col].format(dateFormat));
        }

        StdDraw.text(columns / 2.0, rows + 0.5, title + " by IP and five-minute interval");

        // Draw a color scale using 100 narrow rectangles.
int steps = 100;
double stripWidth = (double) columns / steps;

for (int i = 0; i < steps; i++) {
    int shade = 255 - (int) (175.0 * i / (steps - 1));

    double x = (i + 0.5) * stripWidth;

    StdDraw.setPenColor(255, shade, shade);
    StdDraw.filledRectangle(x, -1.0, stripWidth / 2.0, 0.08);
}

// Outline and label the scale.
StdDraw.setPenColor(StdDraw.BLACK);

StdDraw.rectangle(columns / 2.0, -1.0,
        columns / 2.0, 0.08);

StdDraw.text(columns / 2.0, -0.8, "Requests per cell");
StdDraw.text(0, -1.3, "0");
StdDraw.text(columns, -1.3, Integer.toString(maximum));

        StdDraw.show();
    }
}