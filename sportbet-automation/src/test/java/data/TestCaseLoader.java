package data;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import config.TestConfig;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class TestCaseLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    private TestCaseLoader() {
    }

    public static TestCaseDocument loadDocument() {
        try (InputStream in = TestCaseLoader.class.getClassLoader().getResourceAsStream("testcases.json")) {
            if (in == null) {
                throw new IllegalStateException("testcases.json not found on classpath");
            }
            TestCaseDocument doc = MAPPER.readValue(in, TestCaseDocument.class);
            for (TestCaseDocument.TestGroup group : doc.getGroups()) {
                for (TestCaseDocument.TestCase testCase : group.getCases()) {
                    testCase.setGroupId(group.getGroupId());
                    testCase.setGroupName(group.getGroupName());
                }
            }
            return doc;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to load testcases.json", ex);
        }
    }

    public static List<TestCaseDocument.TestCase> loadFilteredCases() {
        TestCaseDocument doc = loadDocument();
        List<TestCaseDocument.TestCase> all = new ArrayList<>();
        for (TestCaseDocument.TestGroup group : doc.getGroups()) {
            all.addAll(group.getCases());
        }
        Stream<TestCaseDocument.TestCase> stream = all.stream();
        if (!TestConfig.FILTER_CASE_ID.isBlank()) {
            stream = stream.filter(c -> c.getCaseId().equalsIgnoreCase(TestConfig.FILTER_CASE_ID.trim()));
        }
        if (!TestConfig.FILTER_GROUP.isBlank()) {
            String g = TestConfig.FILTER_GROUP.trim();
            if (g.matches("(?i)P\\d+")) {
                stream = stream.filter(c -> c.getPriority().equalsIgnoreCase(g));
            } else {
                stream = stream.filter(c ->
                        c.getGroupId().equalsIgnoreCase(g)
                                || (c.getGroupName() != null && c.getGroupName().contains(g))
                                || c.getCaseId().startsWith(prefixFromGroup(g.toUpperCase(Locale.ROOT))));
            }
        }
        if (!TestConfig.FILTER_PRIORITY.isBlank()) {
            stream = stream.filter(c -> c.getPriority().equalsIgnoreCase(TestConfig.FILTER_PRIORITY.trim()));
        }
        return stream
                .sorted(Comparator
                        .comparing((TestCaseDocument.TestCase c) -> priorityRank(c.getPriority()))
                        .thenComparing(TestCaseDocument.TestCase::getCaseId))
                .toList();
    }

    private static int priorityRank(String priority) {
        if ("P0".equalsIgnoreCase(priority)) {
            return 0;
        }
        if ("P1".equalsIgnoreCase(priority)) {
            return 1;
        }
        return 2;
    }

    private static String prefixFromGroup(String group) {
        return switch (group.toUpperCase(Locale.ROOT)) {
            case "G01", "P0", "BACCARAT" -> "BC";
            case "G02", "LUCKY6" -> "L6";
            case "G03", "FINANCE" -> "FF";
            case "G04", "RISK", "EX" -> "EX";
            default -> "";
        };
    }
}
