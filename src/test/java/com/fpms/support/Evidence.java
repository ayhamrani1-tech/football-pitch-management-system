package com.fpms.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.platform.commons.annotation.Testable;
import org.junit.platform.commons.support.AnnotationSupport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Records the real outcome of each documented test case (black-box and white-box) to
 * target/test-evidence/evidence.jsonl. The report generator builds the Actual Output and
 * Pass/Fail columns of the assignment tables from this file, so nothing is typed by hand.
 */
public final class Evidence {

    public enum Kind { EP, BVA, STATEMENT, BRANCH }

    private static final Path FILE = Paths.get("target", "test-evidence", "evidence.jsonl");
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final StackWalker STACK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    private Evidence() {
    }

    static String testMethod() {
        return STACK.walk(frames -> frames.filter(Evidence::isTestMethod).findFirst()
                .map(frame -> frame.getDeclaringClass().getSimpleName() + "." + frame.getMethodName())
                .orElseThrow(() -> new IllegalStateException("Evidence must be recorded by a JUnit test method")));
    }

    private static boolean isTestMethod(StackWalker.StackFrame frame) {
        if (!frame.getClassName().startsWith("com.fpms.") || frame.getMethodName().startsWith("lambda$")) {
            return false;
        }
        try {
            return AnnotationSupport.isAnnotated(frame.getDeclaringClass().getDeclaredMethod(frame.getMethodName(),
                    frame.getMethodType().parameterArray()), Testable.class);
        } catch (NoSuchMethodException ignored) {
            return false;
        }
    }

    public static synchronized void record(String requirement, Kind kind, String id, String condition, String input,
                                           String expected, String actual, boolean pass, String testMethod) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("requirement", requirement);
        row.put("kind", kind.name());
        row.put("id", id);
        row.put("condition", condition);
        row.put("input", input);
        row.put("expected", expected);
        row.put("actual", actual);
        row.put("pass", pass);
        row.put("test", testMethod);
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, MAPPER.writeValueAsString(row) + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
