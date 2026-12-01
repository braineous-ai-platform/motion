package ai.braineous.motion.perception.cognition;

import ai.braineous.motion.ingestion.sinkprocessor.model.OperationalView;
import ai.braineous.motion.perception.model.Observable;
import ai.braineous.motion.perception.model.Observation;
import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemAnalysis;
import ai.braineous.rag.prompt.cgo.api.Fact;
import ai.braineous.rag.prompt.observe.Console;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;

@QuarkusTest
public class AnalysisStoreObservabilityIT {

    private static final String DB_NAME = "motion";
    private static final String COLLECTION_NAME = "analysis_store";
    private static final String OBSERVABILITY_COLLECTION_NAME = "analysis_observability";
    private static final String ANALYSIS_ID = "analysis-store-observability-it-pay-v1";
    private static final String CREATED_AT = "2026-11-29T18:15:00Z";
    private static final String CREATED_AT_REPLACEMENT = "2026-11-29T18:16:00Z";
    private static final String COGNITIVE_QUERY =
            "select from llm where factId = 'PaymentRequest:PAY-1001'";
    private static final String COGNITIVE_QUERY_REPLACEMENT =
            "select replaced from llm where factId = 'PaymentRequest:PAY-1001'";
    private static final Set<String> SYSTEM_ANALYSIS_FIELDS = new HashSet<String>(
            Arrays.asList(
                    "perception",
                    "analysisId",
                    "createdAt",
                    "cognitiveQuery",
                    "cognitiveResultJson"));

    @Inject
    AnalysisStore analysisStore;

    @Inject
    MongoClient mongoClient;

    @Test
    public void test_1() {
        MongoCollection<Document> analyses = analyses();
        MongoCollection<Document> observations = observations();
        analyses.deleteMany(eq("analysisId", ANALYSIS_ID));
        observations.deleteMany(eq("analysisId", ANALYSIS_ID));

        try {
            Console.log("analysis_observability.db", DB_NAME);
            Console.log("analysis_observability.collection", OBSERVABILITY_COLLECTION_NAME);

            analysisStore.put(newAnalysis(CREATED_AT, COGNITIVE_QUERY));
            analysisStore.put(newAnalysis(CREATED_AT_REPLACEMENT, COGNITIVE_QUERY_REPLACEMENT));

            long analysisCount = analyses.countDocuments(eq("analysisId", ANALYSIS_ID));
            List<Document> observationRows = observations
                    .find(eq("analysisId", ANALYSIS_ID))
                    .sort(ascending("_id"))
                    .into(new ArrayList<Document>());
            Console.log("analysis_store.count", String.valueOf(analysisCount));
            Console.log("analysis_observability.count", String.valueOf(observationRows.size()));
            Console.log("analysis_observability.rows", String.valueOf(observationRows));

            Assertions.assertEquals(1L, analysisCount);
            Assertions.assertEquals(2, observationRows.size());

            ObjectId firstId = observationRows.get(0).getObjectId("_id");
            ObjectId secondId = observationRows.get(1).getObjectId("_id");
            Assertions.assertNotNull(firstId);
            Assertions.assertNotNull(secondId);
            Assertions.assertNotEquals(firstId, secondId);

            assertObservationFields(observationRows.get(0), CREATED_AT, COGNITIVE_QUERY);
            assertObservationFields(
                    observationRows.get(1),
                    CREATED_AT_REPLACEMENT,
                    COGNITIVE_QUERY_REPLACEMENT);

            analysisStore.remove(ANALYSIS_ID);

            Assertions.assertNull(analysisStore.get(ANALYSIS_ID));
            Assertions.assertEquals(0L, analyses.countDocuments(eq("analysisId", ANALYSIS_ID)));
            Assertions.assertEquals(
                    2L,
                    observations.countDocuments(eq("analysisId", ANALYSIS_ID)));
            Console.log(
                    "analysis_observability.count.afterRemove",
                    String.valueOf(observations.countDocuments(eq("analysisId", ANALYSIS_ID))));
        } finally {
            analyses.deleteMany(eq("analysisId", ANALYSIS_ID));
            observations.deleteMany(eq("analysisId", ANALYSIS_ID));
        }
    }

    private SystemAnalysis newAnalysis(String createdAt, String cognitiveQuery) {
        Fact pay = new Fact(
                "PaymentRequest:PAY-1001",
                "{\"id\":\"PaymentRequest:PAY-1001\"}");
        List<Fact> facts = new ArrayList<Fact>();
        facts.add(pay);

        Observable observable = new Observable();
        observable.setObservableFactAnchor(pay);
        observable.setObservableFacts(facts);

        OperationalView operationalView = new OperationalView();
        operationalView.setViewId("ov-analysis-store-observability-it");
        operationalView.setObservedView(facts);

        Observation observation = new Observation();
        observation.setObservable(observable);
        observation.setOperationalView(operationalView);

        Perception perception = new Perception();
        perception.setObservation(observation);

        SystemAnalysis analysis = new SystemAnalysis();
        analysis.setAnalysisId(ANALYSIS_ID);
        analysis.setCreatedAt(createdAt);
        analysis.setCognitiveQuery(cognitiveQuery);
        analysis.setCognitiveResultJson(
                "{\"gateResult\":{\"ok\":true,\"why\":\"approved\",\"commitId\":null}}");
        analysis.setPerception(perception);
        return analysis;
    }

    private void assertObservationFields(
            Document observation,
            String createdAt,
            String cognitiveQuery) {
        Set<String> fields = new HashSet<String>(observation.keySet());
        fields.remove("_id");
        Assertions.assertEquals(SYSTEM_ANALYSIS_FIELDS, fields);
        Assertions.assertEquals(ANALYSIS_ID, observation.getString("analysisId"));
        Assertions.assertEquals(createdAt, observation.getString("createdAt"));
        Assertions.assertEquals(cognitiveQuery, observation.getString("cognitiveQuery"));
        Assertions.assertNotNull(observation.get("perception"));
        Assertions.assertEquals(
                "{\"gateResult\":{\"ok\":true,\"why\":\"approved\",\"commitId\":null}}",
                observation.getString("cognitiveResultJson"));
    }

    private MongoCollection<Document> analyses() {
        MongoDatabase database = mongoClient.getDatabase(DB_NAME);
        return database.getCollection(COLLECTION_NAME);
    }

    private MongoCollection<Document> observations() {
        MongoDatabase database = mongoClient.getDatabase(DB_NAME);
        return database.getCollection(OBSERVABILITY_COLLECTION_NAME);
    }
}
