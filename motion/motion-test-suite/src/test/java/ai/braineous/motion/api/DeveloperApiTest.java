package ai.braineous.motion.api;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeveloperApiTest {

    private static final String CONNECTION = "mongodb://127.0.0.1:1";
    private static final String FACT_ID = "PaymentRequest:PAY-1001";
    private static final String RELATED_ID = "CustomerAccount:CUST-2001";
    private static final String OTHER_RELATED_ID = "PaymentMethod:PM-3001";
    private static final String COGNITIVE_QUERY =
            "select from llm "
                    + "where factId = 'PaymentRequest:PAY-1001' "
                    + "and relatedFactIds = 'CustomerAccount,PaymentMethod,RiskProfile,MerchantPolicy' "
                    + "expression = '' "
                    + "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'";

    @Test
    public void test_1() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_2() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                "PaymentRequest:PAY-1002",
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_3() {
        DeveloperApi api = new DeveloperApi(CONNECTION);
        Intelligence intelligence = intelligence("SUCCESS", COGNITIVE_QUERY);
        intelligence.getPerception().getObservable().setObservableFactAnchor(null);

        Assertions.assertFalse(api.matches(
                intelligence,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_4() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related("RiskProfile:RISK-4001", OTHER_RELATED_ID),
                "result is success"));
    }

    @Test
    public void test_5() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related("RiskProfile:RISK-4001"),
                "result is success"));
    }

    @Test
    public void test_6() {
        DeveloperApi api = new DeveloperApi(CONNECTION);
        Intelligence intelligence = intelligence("SUCCESS", COGNITIVE_QUERY);

        Assertions.assertTrue(api.matches(intelligence, FACT_ID, null, "result is fail"));
        Assertions.assertTrue(api.matches(
                intelligence,
                FACT_ID,
                new ArrayList<String>(),
                "result is fail"));
    }

    @Test
    public void test_7() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "allow_capture"));
    }

    @Test
    public void test_8() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", null),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_9() {
        DeveloperApi api = new DeveloperApi(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("FAILURE", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
        Assertions.assertFalse(api.matches(
                intelligence(null, COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_10() {
        DeveloperApi api = new DeveloperApi(CONNECTION);
        Intelligence older = intelligence("SUCCESS", COGNITIVE_QUERY);
        older.setAnalysisId("older");
        older.setCreatedAt("2026-01-01T00:00:00Z");
        Intelligence newer = intelligence("SUCCESS", COGNITIVE_QUERY);
        newer.setAnalysisId("newer");
        newer.setCreatedAt("2026-06-01T00:00:00Z");
        Intelligence missing = intelligence("SUCCESS", COGNITIVE_QUERY);
        missing.setAnalysisId("missing");

        List<Intelligence> records = new ArrayList<Intelligence>();
        records.add(older);
        records.add(missing);
        records.add(newer);
        Collections.sort(records, api.newestToOldest());

        Assertions.assertEquals("newer", records.get(0).getAnalysisId());
        Assertions.assertEquals("older", records.get(1).getAnalysisId());
        Assertions.assertEquals("missing", records.get(2).getAnalysisId());
    }

    private List<String> related(String... ids) {
        List<String> relatedFactIds = new ArrayList<String>();
        int index = 0;
        while (index < ids.length) {
            relatedFactIds.add(ids[index]);
            index = index + 1;
        }
        return relatedFactIds;
    }

    private Intelligence intelligence(String outcome, String cognitiveQuery) {
        Fact anchor = new Fact();
        anchor.setId(FACT_ID);

        Fact customer = new Fact();
        customer.setId(RELATED_ID);
        Fact method = new Fact();
        method.setId(OTHER_RELATED_ID);
        List<Fact> facts = new ArrayList<Fact>();
        facts.add(customer);
        facts.add(method);

        Observable observable = new Observable();
        observable.setObservableFactAnchor(anchor);
        observable.setObservableFacts(facts);

        Perception perception = new Perception();
        perception.setObservable(observable);

        CognitiveResult cognitiveResult = null;
        if (outcome != null) {
            cognitiveResult = new CognitiveResult();
            cognitiveResult.setOutcome(outcome);
        }

        Intelligence intelligence = new Intelligence();
        intelligence.setPerception(perception);
        intelligence.setCognitiveQuery(cognitiveQuery);
        intelligence.setCognitiveResult(cognitiveResult);
        return intelligence;
    }
}
