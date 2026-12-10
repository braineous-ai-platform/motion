package ai.braineous.motion.api;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SystemIntelligenceTest {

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
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_2() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                "PaymentRequest:PAY-1002",
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_3() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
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
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related("RiskProfile:RISK-4001", OTHER_RELATED_ID),
                "result is success"));
    }

    @Test
    public void test_5() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related("RiskProfile:RISK-4001"),
                "result is success"));
    }

    @Test
    public void test_6() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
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
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "allow_capture"));
    }

    @Test
    public void test_8() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", null),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
    }

    @Test
    public void test_9() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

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
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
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

    @Test
    public void test_11() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.ALL));
        Assertions.assertTrue(api.matches(
                intelligence("FAILURE", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.ALL));
        Assertions.assertTrue(api.matches(
                intelligence(null, COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.ALL));
    }

    @Test
    public void test_12() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS));
        Assertions.assertFalse(api.matches(
                intelligence("FAILURE", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS));
        Assertions.assertFalse(api.matches(
                intelligence(null, COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS));
    }

    @Test
    public void test_13() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("FAILURE", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.FAIL));
        Assertions.assertFalse(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.FAIL));
        Assertions.assertFalse(api.matches(
                intelligence(null, COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.FAIL));
    }

    @Test
    public void test_14() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        IntelligenceResult result = api.systemIntelligence(
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                null);

        Assertions.assertNotNull(result.getIntelligence());
        Assertions.assertEquals(0, result.getIntelligence().size());
    }

    @Test
    public void test_15() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);

        Assertions.assertTrue(api.matches(
                intelligence("SUCCESS", COGNITIVE_QUERY),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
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
    public void test_16() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Intelligence failure = intelligence("FAILURE", COGNITIVE_QUERY);

        Assertions.assertFalse(api.matches(
                failure,
                "PaymentRequest:PAY-1002",
                related(RELATED_ID),
                "when the expression is true",
                Outcome.ALL));
        Assertions.assertFalse(api.matches(
                failure,
                FACT_ID,
                related("RiskProfile:RISK-4001"),
                "when the expression is true",
                Outcome.FAIL));
        Assertions.assertFalse(api.matches(
                failure,
                FACT_ID,
                related(RELATED_ID),
                "allow_capture",
                Outcome.ALL));
        Assertions.assertFalse(api.matches(
                intelligence("FAILURE", null),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.FAIL));
        Assertions.assertTrue(api.matches(
                failure,
                FACT_ID,
                null,
                "result is fail",
                Outcome.FAIL));

        Intelligence older = intelligence("FAILURE", COGNITIVE_QUERY);
        older.setAnalysisId("older");
        older.setCreatedAt("2026-01-01T00:00:00Z");
        Intelligence newer = intelligence("SUCCESS", COGNITIVE_QUERY);
        newer.setAnalysisId("newer");
        newer.setCreatedAt("2026-06-01T00:00:00Z");
        Intelligence missing = intelligence("FAILURE", COGNITIVE_QUERY);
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

    @Test
    public void test_17() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Intelligence dated = intelligenceAt("SUCCESS", "2026-01-01T00:00:00Z");
        Intelligence undated = intelligence("SUCCESS", COGNITIVE_QUERY);

        Assertions.assertTrue(api.matches(
                dated,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                null,
                null));
        Assertions.assertTrue(api.matches(
                undated,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                null,
                null));
    }

    @Test
    public void test_18() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Instant from = Instant.parse("2026-03-01T00:00:00Z");

        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-03-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                null));
        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                null));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-01-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                null));
    }

    @Test
    public void test_19() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Instant to = Instant.parse("2026-09-01T00:00:00Z");

        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-09-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                null,
                to));
        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                null,
                to));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-12-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                null,
                to));
    }

    @Test
    public void test_20() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Instant from = Instant.parse("2026-03-01T00:00:00Z");
        Instant to = Instant.parse("2026-09-01T00:00:00Z");

        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-03-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-09-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-01-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-12-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
    }

    @Test
    public void test_21() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Instant from = Instant.parse("2026-09-01T00:00:00Z");
        Instant to = Instant.parse("2026-03-01T00:00:00Z");

        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-09-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-03-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
    }

    @Test
    public void test_22() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Intelligence success = intelligenceAt("SUCCESS", "2026-01-01T00:00:00Z");
        Intelligence failure = intelligenceAt("FAILURE", "2026-06-01T00:00:00Z");

        Assertions.assertTrue(api.matches(
                success,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
        Assertions.assertFalse(api.matches(
                failure,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
        Assertions.assertTrue(api.matches(
                success,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS));
        Assertions.assertTrue(api.matches(
                failure,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.FAIL));
        Assertions.assertFalse(api.matches(
                failure,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS));
    }

    @Test
    public void test_23() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-01T00:00:00Z");
        Intelligence inside = intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z");
        Intelligence failed = intelligenceAt("FAILURE", "2026-06-01T00:00:00Z");

        Assertions.assertFalse(api.matches(
                inside,
                "PaymentRequest:PAY-1002",
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                inside,
                FACT_ID,
                related("RiskProfile:RISK-4001"),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                inside,
                FACT_ID,
                related(RELATED_ID),
                "allow_capture",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertFalse(api.matches(
                failed,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                from,
                to));
        Assertions.assertTrue(api.matches(
                failed,
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.FAIL,
                from,
                to));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", null),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.ALL,
                from,
                to));

        Intelligence older = intelligenceAt("FAILURE", "2026-01-01T00:00:00Z");
        older.setAnalysisId("older");
        Intelligence newer = intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z");
        newer.setAnalysisId("newer");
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

    @Test
    public void test_24() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        List<Intelligence> records = chronological();

        Collections.sort(records, api.ordered(Order.NEWEST_FIRST));

        assertIds(records, "offset", "june", "january", "blank", "bad", "local", "absent");
    }

    @Test
    public void test_25() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        List<Intelligence> records = chronological();

        Collections.sort(records, api.ordered(Order.OLDEST_FIRST));

        assertIds(records, "january", "june", "offset", "blank", "bad", "local", "absent");
    }

    @Test
    public void test_26() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        List<Intelligence> newest = equalInstants();
        List<Intelligence> oldest = equalInstants();

        Collections.sort(newest, api.ordered(Order.NEWEST_FIRST));
        Collections.sort(oldest, api.ordered(Order.OLDEST_FIRST));

        assertIds(newest, "newer", "tie-zulu", "tie-offset", "tie-fraction", "older", "missing", "blank");
        assertIds(oldest, "older", "tie-zulu", "tie-offset", "tie-fraction", "newer", "missing", "blank");
    }

    @Test
    public void test_27() {
        SystemIntelligence api = new SystemIntelligence(CONNECTION);
        List<Intelligence> records = chronological();

        Collections.sort(records, api.newestToOldest());

        assertIds(records, "offset", "june", "january", "blank", "bad", "local", "absent");

        Assertions.assertEquals(0, api.systemIntelligence(
                " ",
                related(RELATED_ID),
                "when the expression is true").getIntelligence().size());
        Assertions.assertEquals(0, api.systemIntelligence(
                FACT_ID,
                related(RELATED_ID),
                " ",
                Outcome.SUCCESS).getIntelligence().size());
        Assertions.assertEquals(0, api.systemIntelligence(
                " ",
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")).getIntelligence().size());
        Assertions.assertEquals(0, api.systemIntelligence(
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z"),
                null).getIntelligence().size());

        Assertions.assertTrue(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
        Assertions.assertFalse(api.matches(
                intelligenceAt("FAILURE", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true"));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                "PaymentRequest:PAY-1002",
                related(RELATED_ID),
                "when the expression is true",
                Outcome.ALL,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related("RiskProfile:RISK-4001"),
                "when the expression is true",
                Outcome.SUCCESS,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2026-06-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "allow_capture",
                Outcome.SUCCESS,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")));
        Assertions.assertFalse(api.matches(
                intelligenceAt("SUCCESS", "2025-01-01T00:00:00Z"),
                FACT_ID,
                related(RELATED_ID),
                "when the expression is true",
                Outcome.SUCCESS,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")));
    }

    private List<Intelligence> chronological() {
        List<Intelligence> records = new ArrayList<Intelligence>();
        records.add(named("blank", "   "));
        records.add(named("january", "2026-01-01T00:00:00Z"));
        records.add(named("bad", "not-a-timestamp"));
        records.add(named("offset", "2026-06-01T23:00:00-05:00"));
        records.add(named("local", "2026-10-12T16:15:00"));
        records.add(named("absent", null));
        records.add(named("june", "2026-06-02T01:00:00Z"));
        return records;
    }

    private List<Intelligence> equalInstants() {
        List<Intelligence> records = new ArrayList<Intelligence>();
        records.add(named("tie-zulu", "2026-06-01T00:00:00Z"));
        records.add(named("newer", "2026-12-01T00:00:00Z"));
        records.add(named("tie-offset", "2026-06-01T05:00:00+05:00"));
        records.add(named("missing", null));
        records.add(named("older", "2026-01-01T00:00:00Z"));
        records.add(named("tie-fraction", "2026-06-01T00:00:00.000Z"));
        records.add(named("blank", "   "));
        return records;
    }

    private Intelligence named(String analysisId, String createdAt) {
        Intelligence intelligence = intelligence("SUCCESS", COGNITIVE_QUERY);
        intelligence.setAnalysisId(analysisId);
        intelligence.setCreatedAt(createdAt);
        return intelligence;
    }

    private void assertIds(List<Intelligence> records, String... ids) {
        Assertions.assertEquals(ids.length, records.size());
        int index = 0;
        while (index < ids.length) {
            Assertions.assertEquals(ids[index], records.get(index).getAnalysisId());
            index = index + 1;
        }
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

    private Intelligence intelligenceAt(String outcome, String createdAt) {
        Intelligence intelligence = intelligence(outcome, COGNITIVE_QUERY);
        intelligence.setCreatedAt(createdAt);
        return intelligence;
    }
}
