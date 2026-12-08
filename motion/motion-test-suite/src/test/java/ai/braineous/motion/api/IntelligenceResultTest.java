package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class IntelligenceResultTest {

    @Test
    public void test_1() {
        IntelligenceResult intelligenceResult = new IntelligenceResult();

        Assertions.assertNull(intelligenceResult.getIntelligence());
    }

    @Test
    public void test_2() {
        IntelligenceResult intelligenceResult = new IntelligenceResult();
        List<Intelligence> intelligence = records();

        intelligenceResult.setIntelligence(intelligence);

        Assertions.assertEquals(intelligence, intelligenceResult.getIntelligence());
    }

    @Test
    public void test_3() {
        IntelligenceResult intelligenceResult = populatedIntelligenceResult();

        String representation = intelligenceResult.toString();
        Assertions.assertTrue(representation.contains("IntelligenceResult"));
        Assertions.assertTrue(representation.contains("intelligence="));
        Assertions.assertTrue(representation.contains("Intelligence"));
        Assertions.assertTrue(representation.contains("analysisId="));
        Assertions.assertTrue(representation.contains("3cfe4cc4-74cb-43da-96f4-2670f3c47310"));
        Assertions.assertTrue(representation.contains("94cce254-829e-4fbb-a76a-f01eea7428c4"));
        Assertions.assertTrue(representation.contains("createdAt="));
        Assertions.assertTrue(representation.contains("null"));
        Assertions.assertTrue(representation.contains("2026-10-12T16:15:00Z"));
        Assertions.assertTrue(representation.contains("perception="));
        Assertions.assertTrue(representation.contains("cognitiveQuery="));
        Assertions.assertTrue(representation.contains("cognitiveResult="));
        Assertions.assertTrue(representation.contains("SUCCESS"));
        Assertions.assertTrue(representation.contains("FAILURE"));
    }

    @Test
    public void test_4() {
        IntelligenceResult intelligenceResult = populatedIntelligenceResult();

        JsonObject root = JsonParser.parseString(intelligenceResult.toJson()).getAsJsonObject();
        JsonArray intelligence = root.getAsJsonArray("intelligence");

        Assertions.assertEquals(1, root.size());
        Assertions.assertEquals(Set.of("intelligence"), root.keySet());
        Assertions.assertTrue(root.get("intelligence").isJsonArray());
        Assertions.assertEquals(2, intelligence.size());
        assertRecord(
                intelligence.get(0).getAsJsonObject(),
                "3cfe4cc4-74cb-43da-96f4-2670f3c47310",
                null,
                "SUCCESS");
        assertRecord(
                intelligence.get(1).getAsJsonObject(),
                "94cce254-829e-4fbb-a76a-f01eea7428c4",
                "2026-10-12T16:15:00Z",
                "FAILURE");
    }

    @Test
    public void test_5() {
        IntelligenceResult intelligenceResult = new IntelligenceResult();

        JsonObject root = JsonParser.parseString(intelligenceResult.toJson()).getAsJsonObject();

        Assertions.assertEquals(1, root.size());
        Assertions.assertEquals(Set.of("intelligence"), root.keySet());
        Assertions.assertTrue(root.get("intelligence").isJsonNull());
    }

    @Test
    public void test_6() {
        IntelligenceResult intelligenceResult = new IntelligenceResult();
        intelligenceResult.setIntelligence(new ArrayList<Intelligence>());

        JsonObject root = JsonParser.parseString(intelligenceResult.toJson()).getAsJsonObject();
        JsonArray intelligence = root.getAsJsonArray("intelligence");

        Assertions.assertEquals(1, root.size());
        Assertions.assertEquals(Set.of("intelligence"), root.keySet());
        Assertions.assertTrue(root.get("intelligence").isJsonArray());
        Assertions.assertEquals(0, intelligence.size());
    }

    private void assertRecord(
            JsonObject record,
            String analysisId,
            String createdAt,
            String outcome) {
        Assertions.assertEquals(5, record.size());
        Assertions.assertEquals(
                Set.of("analysisId", "createdAt", "perception", "cognitiveQuery", "cognitiveResult"),
                record.keySet());
        Assertions.assertEquals(analysisId, record.get("analysisId").getAsString());
        if (createdAt == null) {
            Assertions.assertTrue(record.get("createdAt").isJsonNull());
        } else {
            Assertions.assertEquals(createdAt, record.get("createdAt").getAsString());
        }
        Assertions.assertTrue(record.get("perception").isJsonNull());
        Assertions.assertTrue(record.get("cognitiveQuery").isJsonNull());
        Assertions.assertEquals(outcome, record.getAsJsonObject("cognitiveResult").get("outcome").getAsString());
    }

    private IntelligenceResult populatedIntelligenceResult() {
        IntelligenceResult intelligenceResult = new IntelligenceResult();
        intelligenceResult.setIntelligence(records());
        return intelligenceResult;
    }

    private List<Intelligence> records() {
        Intelligence success = new Intelligence();
        success.setAnalysisId("3cfe4cc4-74cb-43da-96f4-2670f3c47310");
        success.setCreatedAt(null);
        CognitiveResult successResult = new CognitiveResult();
        successResult.setOutcome("SUCCESS");
        success.setCognitiveResult(successResult);

        Intelligence failure = new Intelligence();
        failure.setAnalysisId("94cce254-829e-4fbb-a76a-f01eea7428c4");
        failure.setCreatedAt("2026-10-12T16:15:00Z");
        CognitiveResult failureResult = new CognitiveResult();
        failureResult.setOutcome("FAILURE");
        failure.setCognitiveResult(failureResult);

        List<Intelligence> intelligence = new ArrayList<Intelligence>();
        intelligence.add(success);
        intelligence.add(failure);
        return intelligence;
    }
}
