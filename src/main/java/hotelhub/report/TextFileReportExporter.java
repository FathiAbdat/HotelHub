package hotelhub.report;

import hotelhub.exception.HotelHubException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TextFileReportExporter implements ReportExporter {
    @Override
    public void export(MonthlyReport report, Path destination) {
        try {
            Path parent = destination.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(destination, report.asText());
        } catch (IOException exception) {
            throw new HotelHubException("Could not export report to " + destination, exception);
        }
    }
}
