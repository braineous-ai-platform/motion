package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class IntelligenceTest {

    @Test
    public void test_1() {
        Intelligence intelligence = new Intelligence();

        Assertions.assertNull(intelligence.getAnalysisId());
        Assertions.assertNull(intelligence.getCreatedAt());
        Assertions.assertNull(intelligence.getPerception());
        Assertions.assertNull(intelligence.getCognitiveQuery());
        Assertions.assertNull(intelligence.getCognitiveResult());
    }

    @Test
    public void test_2() {
        Intelligence intelligence = new Intelligence();

        intelligence.setAnalysisId("3cfe4cc4-74cb-43da-96f4-2670f3c47310");

        Assertions.assertEquals("3cfe4cc4-74cb-43da-96f4-2670f3c47310", intelligence.getAnalysisId());
    }

    @Test
    public void test_3() {
        Intelligence intelligence = new Intelligence();

        intelligence.setCreatedAt("2026-10-12T16:15:00Z");

        Assertions.assertEquals("2026-10-12T16:15:00Z", intelligence.getCreatedAt());
    }

    @Test
    public void test_4() {
        Intelligence intelligence = new Intelligence();
        Perception perception = perception();

        intelligence.setPerception(perception);

        Assertions.assertEquals(perception, intelligence.getPerception());
    }

    @Test
    public void test_5() {
        Intelligence intelligence = new Intelligence();

        intelligence.setCognitiveQuery(COGNITIVE_QUERY);

        Assertions.assertEquals(COGNITIVE_QUERY, intelligence.getCognitiveQuery());
    }

    @Test
    public void test_6() {
        Intelligence intelligence = new Intelligence();
        CognitiveResult cognitiveResult = cognitiveResult();

        intelligence.setCognitiveResult(cognitiveResult);

        Assertions.assertEquals(cognitiveResult, intelligence.getCognitiveResult());
    }

    @Test
    public void test_7() {
        Intelligence intelligence = populatedIntelligence();

        String representation = intelligence.toString();
        Assertions.assertTrue(representation.contains("Intelligence"));
        Assertions.assertTrue(representation.contains("analysisId="));
        Assertions.assertTrue(representation.contains("3cfe4cc4-74cb-43da-96f4-2670f3c47310"));
        Assertions.assertTrue(representation.contains("createdAt="));
        Assertions.assertTrue(representation.contains("2026-10-12T16:15:00Z"));
        Assertions.assertTrue(representation.contains("perception="));
        Assertions.assertTrue(representation.contains("Perception"));
        Assertions.assertTrue(representation.contains("observable="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("cognitiveQuery="));
        Assertions.assertTrue(representation.contains("select from llm"));
        Assertions.assertTrue(representation.contains("factId = 'PaymentRequest:PAY-1001'"));
        Assertions.assertTrue(representation.contains("relatedFactIds = 'CustomerAccount:CUST-2001'"));
        Assertions.assertTrue(representation.contains("definition = 'When the expression is true, the result is success.'"));
        Assertions.assertTrue(representation.contains("expression = 'CustomerAccount.status is equal to ACTIVE'"));
        Assertions.assertTrue(representation.contains("cognitiveResult="));
        Assertions.assertTrue(representation.contains("CognitiveResult"));
        Assertions.assertTrue(representation.contains("outcome="));
        Assertions.assertTrue(representation.contains("SUCCESS"));
        Assertions.assertTrue(representation.contains("queryResults="));
        Assertions.assertTrue(representation.contains("ao_it_q1_fetch_options"));
        Assertions.assertTrue(representation.contains("response="));
        Assertions.assertTrue(representation.contains("success"));
    }

    @Test
    public void test_8() {
        Intelligence intelligence = populatedIntelligence();

        JsonObject root = JsonParser.parseString(intelligence.toJson()).getAsJsonObject();
        JsonObject perception = root.getAsJsonObject("perception");
        JsonObject cognitiveResult = root.getAsJsonObject("cognitiveResult");
        JsonArray queryResults = cognitiveResult.getAsJsonArray("queryResults");
        JsonObject queryResult = queryResults.get(0).getAsJsonObject();

        Assertions.assertEquals(5, root.size());
        Assertions.assertEquals(
                Set.of("analysisId", "createdAt", "perception", "cognitiveQuery", "cognitiveResult"),
                root.keySet());
        Assertions.assertEquals("3cfe4cc4-74cb-43da-96f4-2670f3c47310", root.get("analysisId").getAsString());
        Assertions.assertEquals("2026-10-12T16:15:00Z", root.get("createdAt").getAsString());
        Assertions.assertEquals(Set.of("observable", "reasoningView"), perception.keySet());
        Assertions.assertEquals("PaymentRequest:PAY-1001", perception
                .getAsJsonObject("observable")
                .getAsJsonObject("observableFactAnchor")
                .get("id")
                .getAsString());
        Assertions.assertTrue(root.get("cognitiveQuery").isJsonPrimitive());
        Assertions.assertEquals(COGNITIVE_QUERY, root.get("cognitiveQuery").getAsString());
        Assertions.assertEquals(
                Set.of("outcome", "failureReason", "queryResults"),
                cognitiveResult.keySet());
        Assertions.assertEquals("SUCCESS", cognitiveResult.get("outcome").getAsString());
        Assertions.assertTrue(cognitiveResult.get("failureReason").isJsonNull());
        Assertions.assertEquals(1, queryResults.size());
        Assertions.assertEquals(
                Set.of("stepId", "response", "ok", "failureReason", "failureDetails"),
                queryResult.keySet());
        Assertions.assertEquals("ao_it_q1_fetch_options", queryResult.get("stepId").getAsString());
        Assertions.assertEquals("success", queryResult.get("response").getAsString());
        Assertions.assertTrue(queryResult.get("ok").getAsBoolean());
        Assertions.assertTrue(queryResult.get("failureReason").isJsonNull());
        Assertions.assertTrue(queryResult.get("failureDetails").isJsonNull());
    }

    @Test
    public void test_9() {
        Intelligence intelligence = new Intelligence();

        JsonObject root = JsonParser.parseString(intelligence.toJson()).getAsJsonObject();

        Assertions.assertEquals(5, root.size());
        Assertions.assertEquals(
                Set.of("analysisId", "createdAt", "perception", "cognitiveQuery", "cognitiveResult"),
                root.keySet());
        Assertions.assertTrue(root.get("analysisId").isJsonNull());
        Assertions.assertTrue(root.get("createdAt").isJsonNull());
        Assertions.assertTrue(root.get("perception").isJsonNull());
        Assertions.assertTrue(root.get("cognitiveQuery").isJsonNull());
        Assertions.assertTrue(root.get("cognitiveResult").isJsonNull());
    }

    private Intelligence populatedIntelligence() {
        Intelligence intelligence = new Intelligence();
        intelligence.setAnalysisId("3cfe4cc4-74cb-43da-96f4-2670f3c47310");
        intelligence.setCreatedAt("2026-10-12T16:15:00Z");
        intelligence.setPerception(perception());
        intelligence.setCognitiveQuery(COGNITIVE_QUERY);
        intelligence.setCognitiveResult(cognitiveResult());
        return intelligence;
    }

    private Perception perception() {
        Fact anchor = new Fact();
        anchor.setId("PaymentRequest:PAY-1001");
        anchor.setText("payment request");

        Observable observable = new Observable();
        observable.setObservableFactAnchor(anchor);

        Perception perception = new Perception();
        perception.setObservable(observable);
        perception.setReasoningView(new ReasoningView());
        return perception;
    }

    private static final String COGNITIVE_QUERY =
            "select from llm "
                    + "where factId = 'PaymentRequest:PAY-1001' "
                    + "and relatedFactIds = 'CustomerAccount:CUST-2001' "
                    + "expression = 'CustomerAccount.status is equal to ACTIVE' "
                    + "definition = 'When the expression is true, the result is success.'";

    private CognitiveResult cognitiveResult() {
        QueryResult queryResult = new QueryResult();
        queryResult.setStepId("ao_it_q1_fetch_options");
        queryResult.setResponse("success");
        queryResult.setOk(true);

        List<QueryResult> queryResults = new ArrayList<QueryResult>();
        queryResults.add(queryResult);

        CognitiveResult cognitiveResult = new CognitiveResult();
        cognitiveResult.setOutcome("SUCCESS");
        cognitiveResult.setQueryResults(queryResults);
        return cognitiveResult;
    }
}
