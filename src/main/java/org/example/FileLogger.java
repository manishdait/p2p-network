package org.example;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class FileLogger {
  private final String fileName;
  private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  public FileLogger(String fileName) {
    this.fileName = fileName;
  }

  public synchronized void log(final String message) {
    Objects.requireNonNull(message, "message must not be null");

    try (FileWriter fw = new FileWriter(fileName, true);
         PrintWriter pw = new PrintWriter(fw, true)) {

      String timestamp = LocalDateTime.now().format(formatter);
      pw.printf("[%s] [%s] %s%n", timestamp, Thread.currentThread().getName(), message.trim());
    } catch (IOException e) {
      System.err.println("Failed to write to log file " + fileName + ": " + e.getMessage());
    }
  }
}

