package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CognitiveResultTest {

    @Test
    public void test_1() {
        CognitiveResult cognitiveResult = new CognitiveResult();

        Assertions.assertNull(cognitiveResult.getOutcome());
        Assertions.assertNull(cognitiveResult.getFailureReason());
        Assertions.assertNull(cognitiveResult.getQueryResults());
    }

    @Test
    public void test_2() {
        CognitiveResult cognitiveResult = new CognitiveResult();

        cognitiveResult.setOutcome("SUCCESS");

        Assertions.assertEquals("SUCCESS", cognitiveResult.getOutcome());
    }

    @Test
    public void test_3() {
        CognitiveResult cognitiveResult = new CognitiveResult();

        cognitiveResult.setFailureReason("transaction step failed");

        Assertions.assertEquals("transaction step failed", cognitiveResult.getFailureReason());
    }

    @Test
    public void test_4() {
        CognitiveResult cognitiveResult = new CognitiveResult();
        List<QueryResult> queryResults = queryResults();

        cognitiveResult.setQueryResults(queryResults);

        Assertions.assertEquals(queryResults, cognitiveResult.getQueryResults());
    }

    @Test
    public void test_5() {
        CognitiveResult cognitiveResult = populatedCognitiveResult();

        String representation = cognitiveResult.toString();
        Assertions.assertTrue(representation.contains("CognitiveResult"));
        Assertions.assertTrue(representation.contains("outcome="));
        Assertions.assertTrue(representation.contains("SUCCESS"));
        Assertions.assertTrue(representation.contains("failureReason="));
        Assertions.assertTrue(representation.contains("queryResults="));
        Assertions.assertTrue(representation.contains("QueryResult"));
        Assertions.assertTrue(representation.contains("stepId="));
        Assertions.assertTrue(representation.contains("ao_it_q1_fetch_options"));
        Assertions.assertTrue(representation.contains("ao_it_q2_rank_and_pick"));
        Assertions.assertTrue(representation.contains("response="));
        Assertions.assertTrue(representation.contains("success"));
        Assertions.assertTrue(representation.contains("ok="));
        Assertions.assertTrue(representation.contains("true"));
        Assertions.assertTrue(representation.contains("false"));
        Assertions.assertTrue(representation.contains("failureDetails="));
        Assertions.assertTrue(representation.contains("DD-LLM-QUERYORCH-FAIL-result_not_success"));
        Assertions.assertTrue(representation.contains("result is not success"));
    }

    @Test
    public void test_6() {
        CognitiveResult cognitiveResult = populatedCognitiveResult();

        JsonObject root = JsonParser.parseString(cognitiveResult.toJson()).getAsJsonObject();
        JsonArray queryResults = root.getAsJsonArray("queryResults");

        Assertions.assertEquals(3, root.size());
        Assertions.assertEquals(Set.of("outcome", "failureReason", "queryResults"), root.keySet());
        Assertions.assertTrue(root.get("outcome").isJsonPrimitive());
        Assertions.assertTrue(root.get("failureReason").isJsonNull());
        Assertions.assertTrue(root.get("queryResults").isJsonArray());
        Assertions.assertEquals("SUCCESS", root.get("outcome").getAsString());
        Assertions.assertEquals(2, queryResults.size());
        assertQueryResult(
                queryResults.get(0).getAsJsonObject(),
                "ao_it_q1_fetch_options",
                "success",
                true,
                null,
                null);
        assertQueryResult(
                queryResults.get(1).getAsJsonObject(),
                "ao_it_q2_rank_and_pick",
                "success.",
                false,
                "DD-LLM-QUERYORCH-FAIL-result_not_success",
                "result is not success");
    }

    @Test
    public void test_7() {
        CognitiveResult cognitiveResult = new CognitiveResult();

        JsonObject root = JsonParser.parseString(cognitiveResult.toJson()).getAsJsonObject();

        Assertions.assertEquals(3, root.size());
        Assertions.assertEquals(Set.of("outcome", "failureReason", "queryResults"), root.keySet());
        Assertions.assertTrue(root.get("outcome").isJsonNull());
        Assertions.assertTrue(root.get("failureReason").isJsonNull());
        Assertions.assertTrue(root.get("queryResults").isJsonNull());
    }

    @Test
    public void test_8() {
        CognitiveResult cognitiveResult = new CognitiveResult();
        cognitiveResult.setQueryResults(new ArrayList<QueryResult>());

        JsonObject root = JsonParser.parseString(cognitiveResult.toJson()).getAsJsonObject();
        JsonArray queryResults = root.getAsJsonArray("queryResults");

        Assertions.assertEquals(3, root.size());
        Assertions.assertEquals(Set.of("outcome", "failureReason", "queryResults"), root.keySet());
        Assertions.assertTrue(root.get("queryResults").isJsonArray());
        Assertions.assertEquals(0, queryResults.size());
    }

    private void assertQueryResult(
            JsonObject queryResult,
            String stepId,
            String response,
            boolean ok,
            String failureReason,
            String failureDetails) {
        Assertions.assertEquals(5, queryResult.size());
        Assertions.assertEquals(
                Set.of("stepId", "response", "ok", "failureReason", "failureDetails"),
                queryResult.keySet());
        Assertions.assertEquals(stepId, queryResult.get("stepId").getAsString());
        Assertions.assertEquals(response, queryResult.get("response").getAsString());
        Assertions.assertEquals(ok, queryResult.get("ok").getAsBoolean());
        if (failureReason == null) {
            Assertions.assertTrue(queryResult.get("failureReason").isJsonNull());
        } else {
            Assertions.assertEquals(failureReason, queryResult.get("failureReason").getAsString());
        }
        if (failureDetails == null) {
            Assertions.assertTrue(queryResult.get("failureDetails").isJsonNull());
        } else {
            Assertions.assertEquals(failureDetails, queryResult.get("failureDetails").getAsString());
        }
    }

    private CognitiveResult populatedCognitiveResult() {
        CognitiveResult cognitiveResult = new CognitiveResult();
        cognitiveResult.setOutcome("SUCCESS");
        cognitiveResult.setFailureReason(null);
        cognitiveResult.setQueryResults(queryResults());
        return cognitiveResult;
    }

    private List<QueryResult> queryResults() {
        QueryResult succeeded = new QueryResult();
        succeeded.setStepId("ao_it_q1_fetch_options");
        succeeded.setResponse("success");
        succeeded.setOk(true);

        QueryResult failed = new QueryResult();
        failed.setStepId("ao_it_q2_rank_and_pick");
        failed.setResponse("success.");
        failed.setOk(false);
        failed.setFailureReason("DD-LLM-QUERYORCH-FAIL-result_not_success");
        failed.setFailureDetails("result is not success");

        List<QueryResult> queryResults = new ArrayList<QueryResult>();
        queryResults.add(succeeded);
        queryResults.add(failed);
        return queryResults;
    }
}
