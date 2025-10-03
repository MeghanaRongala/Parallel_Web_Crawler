package com.udacity.webcrawler.json;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.*;
import java.nio.file.*;
import java.util.*;
/**
 * A static utility class that loads a JSON configuration file.
 */
public final class ConfigurationLoader {

  private final Path path;

  /**
   * Create a {@link ConfigurationLoader} that loads configuration from the given {@link Path}.
   */
  public ConfigurationLoader(Path path) {
    this.path = Objects.requireNonNull(path);
  }

  /**
   * Loads configuration from this {@link ConfigurationLoader}'s path
   *
   * @return the loaded {@link CrawlerConfiguration}.
   */
  public CrawlerConfiguration load() {
    try (Reader reader = Files.newBufferedReader(path)) {
      return read(reader);
    } catch (IOException e) {
      throw new RuntimeException("Failed to read the configuration file.", e);
    }
  }
  /**
   * Loads crawler configuration from the given reader.
   *
   * @param reader a Reader pointing to a JSON string that contains crawler configuration.
   * @return a crawler configuration
   */
  public static CrawlerConfiguration read(Reader reader){
    Objects.requireNonNull(reader);
    ObjectMapper objMap = new ObjectMapper();
    objMap.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
    objMap.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    CrawlerConfiguration con = null;
    try {
      con = objMap.readValue(reader, CrawlerConfiguration.class);
    } catch (JsonProcessingException jsonException) {
      String error = "Failed to process the configuration JSON.";
      throw new RuntimeException(error, jsonException);
    } catch (IOException ioException) {
      String error = "Failed to read the configuration input.";
      throw new RuntimeException(error, ioException);
    }
    return con;
  }
}

