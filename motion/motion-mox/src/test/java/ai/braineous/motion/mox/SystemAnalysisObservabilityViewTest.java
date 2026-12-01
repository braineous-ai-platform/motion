package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SystemAnalysisObservabilityViewTest {

    private static final String APPROVED_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"perception\":1,\"analysisId\":1,"
                    + "\"createdAt\":1,\"cognitiveQuery\":1,\"cognitiveResultJson\":1}},"
                    + "{\"$sort\":{\"_id\":1}}]','{}')";

    private static final String APPROVED_METRICS_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$group\":{\"_id\":null,\"observation_count\":{\"$sum\":1},"
                    + "\"analysis_ids\":{\"$addToSet\":\"$analysisId\"}}},"
                    + "{\"$project\":{\"_id\":0,\"observation_count\":1,"
                    + "\"distinct_analysis_count\":{\"$size\":\"$analysis_ids\"}}}]','{}')";

    private static final String APPROVED_OVERVIEW_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"analysisId\":1,\"createdAt\":1,"
                    + "\"observableFactAnchor\":\"$perception.observation.observable.observableFactAnchor\"}},"
                    + "{\"$sort\":{\"_id\":1}}]','{}')";

    private static final String APPROVED_EDGES_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"analysisId\":1,"
                    + "\"edges\":{\"$objectToArray\":\"$perception.observation.reasoningView.edges\"}}},"
                    + "{\"$unwind\":{\"path\":\"$edges\",\"preserveNullAndEmptyArrays\":true}},"
                    + "{\"$project\":{\"_id\":1,\"analysisId\":1,"
                    + "\"fromFactId\":\"$edges.v.fromFactId\",\"toFactId\":\"$edges.v.toFactId\","
                    + "\"id\":\"$edges.v.id\",\"score\":\"$edges.v.score\",\"mode\":\"$edges.v.mode\"}}]','{}')";

    private static final String APPROVED_STEP_EDGES_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"analysisId\":1,\"parsed\":{\"$function\":{"
                    + "\"body\":\"function(s){if(s==null)return null;if(typeof s===\\\"object\\\")return s;"
                    + "try{return JSON.parse(s);}catch(e){return null;}}\","
                    + "\"args\":[\"$cognitiveResultJson\"],\"lang\":\"js\"}}}},"
                    + "{\"$project\":{\"_id\":1,\"analysisId\":1,\"pairs\":{\"$cond\":["
                    + "{\"$gt\":[{\"$size\":{\"$ifNull\":[\"$parsed.commitOrder\",[]]}},1]},"
                    + "{\"$zip\":{\"inputs\":["
                    + "{\"$slice\":[\"$parsed.commitOrder\",{\"$subtract\":[{\"$size\":\"$parsed.commitOrder\"},1]}]},"
                    + "{\"$slice\":[\"$parsed.commitOrder\",1,{\"$size\":\"$parsed.commitOrder\"}]}]}},[]]}}},"
                    + "{\"$unwind\":{\"path\":\"$pairs\",\"preserveNullAndEmptyArrays\":true}},"
                    + "{\"$project\":{\"_id\":1,\"analysisId\":1,"
                    + "\"fromStep\":{\"$arrayElemAt\":[\"$pairs\",0]},"
                    + "\"toStep\":{\"$arrayElemAt\":[\"$pairs\",1]}}},"
                    + "{\"$match\":{\"fromStep\":{\"$ne\":null},\"toStep\":{\"$ne\":null}}}]','{}')";

    private static final String APPROVED_QUERY_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"analysisId\":1,\"cognitiveQuery\":1}},"
                    + "{\"$sort\":{\"_id\":1}}]','{}')";

    private static final String APPROVED_STEPS_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"analysisId\":1,\"parsed\":{\"$function\":{"
                    + "\"body\":\"function(s){if(s==null)return null;if(typeof s===\\\"object\\\")return s;"
                    + "try{return JSON.parse(s);}catch(e){return null;}}\","
                    + "\"args\":[\"$cognitiveResultJson\"],\"lang\":\"js\"}}}},"
                    + "{\"$unwind\":{\"path\":\"$parsed.stepResults\",\"preserveNullAndEmptyArrays\":true}},"
                    + "{\"$project\":{\"_id\":1,\"analysisId\":1,"
                    + "\"id\":\"$parsed.stepResults.id\","
                    + "\"ok\":\"$parsed.stepResults.queryResult.ok\","
                    + "\"why\":\"$parsed.stepResults.queryResult.why\"}}]','{}')";

    private static final String APPROVED_FACTS_SQL =
            "SELECT * FROM analysis_observability.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"analysisId\":1,"
                    + "\"facts\":\"$perception.observation.observable.observableFacts\"}},"
                    + "{\"$unwind\":{\"path\":\"$facts\",\"preserveNullAndEmptyArrays\":true}},"
                    + "{\"$project\":{\"_id\":1,\"analysisId\":1,"
                    + "\"id\":\"$facts.id\",\"mode\":\"$facts.mode\",\"text\":\"$facts.text\"}}]','{}')";

    @Test
    public void test_1() {
        Console.log(
                "SystemAnalysisObservabilityViewTest.test_1",
                SystemAnalysisObservabilityView.QUERYSET_RESOURCE);

        String sql = SystemAnalysisObservabilityView.queryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_1.queryset", sql);
        Assertions.assertNotNull(sql);
        Assertions.assertFalse(sql.isEmpty());
    }

    @Test
    public void test_2() {
        Console.log("SystemAnalysisObservabilityViewTest.test_2", "approved evidence SQL match");

        String sql = SystemAnalysisObservabilityView.queryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_2.queryset", sql);
        Assertions.assertEquals(APPROVED_SQL, sql);
    }

    @Test
    public void test_3() {
        Console.log("SystemAnalysisObservabilityViewTest.test_3", "approved metrics SQL match");

        String sql = SystemAnalysisObservabilityView.metricsQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_3.queryset", sql);
        Assertions.assertEquals(APPROVED_METRICS_SQL, sql);
    }

    @Test
    public void test_4() {
        Console.log("SystemAnalysisObservabilityViewTest.test_4", "approved overview SQL match");

        String sql = SystemAnalysisObservabilityView.overviewQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_4.queryset", sql);
        Assertions.assertEquals(APPROVED_OVERVIEW_SQL, sql);
    }

    @Test
    public void test_5() {
        Console.log("SystemAnalysisObservabilityViewTest.test_5", "approved perception edges SQL match");

        String sql = SystemAnalysisObservabilityView.edgesQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_5.queryset", sql);
        Assertions.assertEquals(APPROVED_EDGES_SQL, sql);
        Assertions.assertTrue(sql.indexOf("reasoningView.edges") >= 0);
        Assertions.assertTrue(sql.indexOf("fromFactId") >= 0);
        Assertions.assertTrue(sql.indexOf("toFactId") >= 0);
    }

    @Test
    public void test_6() {
        Console.log("SystemAnalysisObservabilityViewTest.test_6", "approved commitOrder pairs SQL match");

        String sql = SystemAnalysisObservabilityView.stepEdgesQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_6.queryset", sql);
        Assertions.assertEquals(APPROVED_STEP_EDGES_SQL, sql);
        Assertions.assertTrue(sql.indexOf("commitOrder") >= 0);
        Assertions.assertTrue(sql.indexOf("fromStep") >= 0);
        Assertions.assertTrue(sql.indexOf("toStep") >= 0);
    }

    @Test
    public void test_7() {
        Console.log("SystemAnalysisObservabilityViewTest.test_7", "approved cognitive query SQL match");

        String sql = SystemAnalysisObservabilityView.queryQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_7.queryset", sql);
        Assertions.assertEquals(APPROVED_QUERY_SQL, sql);
    }

    @Test
    public void test_8() {
        Console.log("SystemAnalysisObservabilityViewTest.test_8", "approved step results SQL match");

        String sql = SystemAnalysisObservabilityView.stepsQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_8.queryset", sql);
        Assertions.assertEquals(APPROVED_STEPS_SQL, sql);
        Assertions.assertTrue(sql.indexOf("stepResults") >= 0);
        Assertions.assertTrue(sql.indexOf("queryResult.ok") >= 0);
        Assertions.assertTrue(sql.indexOf("preserveNullAndEmptyArrays") >= 0);
    }

    @Test
    public void test_9() {
        Console.log("SystemAnalysisObservabilityViewTest.test_9", "approved observed facts SQL match");

        String sql = SystemAnalysisObservabilityView.factsQueryset();

        Console.log("SystemAnalysisObservabilityViewTest.test_9.queryset", sql);
        Assertions.assertEquals(APPROVED_FACTS_SQL, sql);
        Assertions.assertTrue(sql.indexOf("observableFacts") >= 0);
    }
}
