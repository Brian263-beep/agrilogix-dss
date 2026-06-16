package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.config.ProjectPaths;
import zw.ac.msu.gmbdss.data.DatasetInspector;
import zw.ac.msu.gmbdss.data.DatasetReportPrinter;
import zw.ac.msu.gmbdss.data.DatasetSummary;

import java.io.IOException;
import java.nio.file.Path;

public final class App {
    private App() {
    }

    public static void main(String[] args) throws IOException {
        Path dataset = ProjectPaths.mainDataset();
        System.out.println("Reading: " + dataset);

        DatasetInspector inspector = new DatasetInspector();
        DatasetSummary summary = inspector.inspect(dataset);

        DatasetReportPrinter printer = new DatasetReportPrinter();
        printer.print(summary, System.out);
    }
}
