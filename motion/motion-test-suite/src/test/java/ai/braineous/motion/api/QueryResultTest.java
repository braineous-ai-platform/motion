package ai.braineous.motion.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Set;

public class QueryResultTest {

    @Test
    public void test_1() {
        QueryResult queryResult = new QueryResult();

        Assertions.assertNull(queryResult.getStepId());
        Assertions.assertNull(queryResult.getResponse());
        Assertions.assertFalse(queryResult.isOk());
        Assertions.assertNull(queryResult.getFailureReason());
        Assertions.assertNull(queryResult.getFailureDetails());
    }

    @Test
    public void test_2() {
        QueryResult queryResult = new QueryResult();

        queryResult.setStepId("ao_it_q1_fetch_options");

        Assertions.assertEquals("ao_it_q1_fetch_options", queryResult.getStepId());
    }

    @Test
    public void test_3() {
        QueryResult queryResult = new QueryResult();

        queryResult.setResponse("success");

        Assertions.assertEquals("success", queryResult.getResponse());
    }

    @Test
    public void test_4() {
        QueryResult queryResult = new QueryResult();

        queryResult.setOk(true);

        Assertions.assertTrue(queryResult.isOk());
    }

    @Test
    public void test_5() {
        QueryResult queryResult = new QueryResult();

        queryResult.setFailureReason("DD-LLM-QUERYORCH-FAIL-result_not_success");

        Assertions.assertEquals(
                "DD-LLM-QUERYORCH-FAIL-result_not_success",
                queryResult.getFailureReason());
    }

    @Test
    public void test_6() {
        QueryResult queryResult = new QueryResult();

        queryResult.setFailureDetails("result is not success");

        Assertions.assertEquals("result is not success", queryResult.getFailureDetails());
    }

    @Test
    public void test_7() {
        QueryResult queryResult = failedQueryResult();

        String representation = queryResult.toString();
        Assertions.assertTrue(representation.contains("QueryResult"));
        Assertions.assertTrue(representation.contains("stepId="));
        Assertions.assertTrue(representation.contains("ao_it_q1_fetch_options"));
        Assertions.assertTrue(representation.contains("response="));
        Assertions.assertTrue(representation.contains("success."));
        Assertions.assertTrue(representation.contains("ok="));
        Assertions.assertTrue(representation.contains("false"));
        Assertions.assertTrue(representation.contains("failureReason="));
        Assertions.assertTrue(representation.contains("DD-LLM-QUERYORCH-FAIL-result_not_success"));
        Assertions.assertTrue(representation.contains("failureDetails="));
        Assertions.assertTrue(representation.contains("result is not success"));
    }

    @Test
    public void test_8() {
        QueryResult queryResult = failedQueryResult();

        JsonObject root = JsonParser.parseString(queryResult.toJson()).getAsJsonObject();

        Assertions.assertEquals(5, root.size());
        Assertions.assertEquals(
                Set.of("stepId", "response", "ok", "failureReason", "failureDetails"),
                root.keySet());
        Assertions.assertTrue(root.get("stepId").isJsonPrimitive());
        Assertions.assertTrue(root.get("response").isJsonPrimitive());
        Assertions.assertTrue(root.get("ok").isJsonPrimitive());
        Assertions.assertTrue(root.get("failureReason").isJsonPrimitive());
        Assertions.assertTrue(root.get("failureDetails").isJsonPrimitive());
        Assertions.assertEquals("ao_it_q1_fetch_options", root.get("stepId").getAsString());
        Assertions.assertEquals("success.", root.get("response").getAsString());
        Assertions.assertFalse(root.get("ok").getAsBoolean());
        Assertions.assertEquals(
                "DD-LLM-QUERYORCH-FAIL-result_not_success",
                root.get("failureReason").getAsString());
        Assertions.assertEquals("result is not success", root.get("failureDetails").getAsString());
    }

    @Test
    public void test_9() {
        QueryResult queryResult = new QueryResult();

        JsonObject root = JsonParser.parseString(queryResult.toJson()).getAsJsonObject();

        Assertions.assertEquals(5, root.size());
        Assertions.assertEquals(
                Set.of("stepId", "response", "ok", "failureReason", "failureDetails"),
                root.keySet());
        Assertions.assertTrue(root.get("stepId").isJsonNull());
        Assertions.assertTrue(root.get("response").isJsonNull());
        Assertions.assertFalse(root.get("ok").getAsBoolean());
        Assertions.assertTrue(root.get("failureReason").isJsonNull());
        Assertions.assertTrue(root.get("failureDetails").isJsonNull());
    }

    private QueryResult failedQueryResult() {
        QueryResult queryResult = new QueryResult();
        queryResult.setStepId("ao_it_q1_fetch_options");
        queryResult.setResponse("success.");
        queryResult.setOk(false);
        queryResult.setFailureReason("DD-LLM-QUERYORCH-FAIL-result_not_success");
        queryResult.setFailureDetails("result is not success");
        return queryResult;
    }
}
