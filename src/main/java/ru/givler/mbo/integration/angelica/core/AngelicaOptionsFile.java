package ru.givler.mbo.integration.angelica.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

public final class AngelicaOptionsFile {
  private AngelicaOptionsFile() {}

  public static Path writeString(Path path, CharSequence text, OpenOption... options) throws IOException {
    byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
    if (options.length != 0 || Files.isSymbolicLink(path)) return Files.write(path, bytes, options);
    // Angelica calls writeChanges even on startup. Windows refuses to truncate a mapped file.
    if (Files.exists(path) && Arrays.equals(bytes, Files.readAllBytes(path))) return path;
    Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), "angelica-options-", ".tmp");
    try {
      Files.write(temp, bytes);
      try {
        Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException unsupported) {
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
      } catch (AccessDeniedException locked) {
        if (!Files.isRegularFile(path) || !Files.isWritable(path)) throw locked;
        // Windows can rename a mapped file even when it forbids replacing it.
        Path previous = temp.resolveSibling(temp.getFileName() + ".bak");
        Files.move(path, previous);
        try {
          Files.move(temp, path);
        } catch (IOException failure) {
          try {
            Files.move(previous, path);
          } catch (IOException rollback) {
            failure.addSuppressed(rollback);
          }
          throw failure;
        }
        try {
          Files.delete(previous);
        } catch (IOException stillMapped) {
          previous.toFile().deleteOnExit();
        }
      }
      return path;
    } finally {
      Files.deleteIfExists(temp);
    }
  }
}
