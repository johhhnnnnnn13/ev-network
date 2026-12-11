package com.evnetwork.importer;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class ImportRunner implements ApplicationRunner {
  private final CsvImportService importer;
  private final String directory;

  public ImportRunner(CsvImportService importer, @Value("${app.data-dir}") String directory) {
    this.importer = importer;
    this.directory = directory;
  }

  public void run(ApplicationArguments args) throws Exception {
    if (args.containsOption("import")) importer.reload(Path.of(directory));
  }
}
