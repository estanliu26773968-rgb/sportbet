package data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TestCaseDocument {

    private DocumentMeta document;
    private List<TestGroup> groups;
    private Map<String, Object> summary;

    public DocumentMeta getDocument() {
        return document;
    }

    public void setDocument(DocumentMeta document) {
        this.document = document;
    }

    public List<TestGroup> getGroups() {
        return groups;
    }

    public void setGroups(List<TestGroup> groups) {
        this.groups = groups;
    }

    public Map<String, Object> getSummary() {
        return summary;
    }

    public void setSummary(Map<String, Object> summary) {
        this.summary = summary;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DocumentMeta {
        private String title;
        private String version;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TestGroup {
        private String groupId;
        private String groupName;
        private List<TestCase> cases;

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            this.groupId = groupId;
        }

        public String getGroupName() {
            return groupName;
        }

        public void setGroupName(String groupName) {
            this.groupName = groupName;
        }

        public List<TestCase> getCases() {
            return cases;
        }

        public void setCases(List<TestCase> cases) {
            this.cases = cases;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TestCase {
        @JsonProperty("用例ID")
        private String caseId;
        @JsonProperty("模块")
        private String module;
        @JsonProperty("场景")
        private String scenario;
        @JsonProperty("前置条件")
        private String precondition;
        @JsonProperty("测试步骤")
        private String steps;
        @JsonProperty("输入数据")
        private String inputData;
        @JsonProperty("预期结果")
        private String expectedResult;
        @JsonProperty("优先级")
        private String priority;

        private String groupId;
        private String groupName;

        public String getCaseId() {
            return caseId;
        }

        public void setCaseId(String caseId) {
            this.caseId = caseId;
        }

        public String getModule() {
            return module;
        }

        public void setModule(String module) {
            this.module = module;
        }

        public String getScenario() {
            return scenario;
        }

        public void setScenario(String scenario) {
            this.scenario = scenario;
        }

        public String getPrecondition() {
            return precondition;
        }

        public void setPrecondition(String precondition) {
            this.precondition = precondition;
        }

        public String getSteps() {
            return steps;
        }

        public void setSteps(String steps) {
            this.steps = steps;
        }

        public String getInputData() {
            return inputData;
        }

        public void setInputData(String inputData) {
            this.inputData = inputData;
        }

        public String getExpectedResult() {
            return expectedResult;
        }

        public void setExpectedResult(String expectedResult) {
            this.expectedResult = expectedResult;
        }

        public String getPriority() {
            return priority;
        }

        public void setPriority(String priority) {
            this.priority = priority;
        }

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            this.groupId = groupId;
        }

        public String getGroupName() {
            return groupName;
        }

        public void setGroupName(String groupName) {
            this.groupName = groupName;
        }

        public String displayName() {
            return caseId + " [" + priority + "] " + scenario;
        }
    }
}
