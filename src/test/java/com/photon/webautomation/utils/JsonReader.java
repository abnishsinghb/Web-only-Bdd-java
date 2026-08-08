package com.photon.webautomation.utils;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.photon.webautomation.constants.FrameworkConstants;
import com.photon.webautomation.core.exceptions.FrameworkException;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * JSON test data reader. JSON is the default format because - unlike Excel -
 * it DIFFS AND MERGES. You can see in a pull request exactly what data changed,
 * and two people can edit it in the same sprint without a binary conflict.
 *
 * The stronger position (worth stating in interview): most test data should not
 * be in a file at all. Generate it over the API in a setup hook, use it, delete
 * it. Static files create order dependence and stale-data failures. Files are
 * for REFERENCE data - currencies, product codes, holiday calendars.
 */
public final class JsonReader {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private JsonReader() {
    }

    public static <T> T read(String fileName, Class<T> type) {
        try (InputStream in = open(fileName)) {
            return MAPPER.readValue(in, type);
        } catch (IOException e) {
            throw new FrameworkException("Failed to parse test data file: " + fileName, e);
        }
    }

    public static <T> List<T> readList(String fileName, Class<T> type) {
        try (InputStream in = open(fileName)) {
            return MAPPER.readValue(in,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, type));
        } catch (IOException e) {
            throw new FrameworkException("Failed to parse test data list: " + fileName, e);
        }
    }

    public static JsonNode tree(String fileName) {
        try (InputStream in = open(fileName)) {
            return MAPPER.readTree(in);
        } catch (IOException e) {
            throw new FrameworkException("Failed to read test data: " + fileName, e);
        }
    }

    public static String toJson(Object value) {
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (IOException e) {
            throw new FrameworkException("Failed to serialise " + value.getClass().getSimpleName(), e);
        }
    }

    private static InputStream open(String fileName) {
        String path = fileName.contains("/") ? fileName : FrameworkConstants.TESTDATA_DIR + fileName;
        InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new FrameworkException("Test data file not found on classpath: " + path);
        }
        return in;
    }
}
