package hotelhub.report;

import java.nio.file.Path;

public interface ReportExporter {
    void export(MonthlyReport report, Path destination);
}
