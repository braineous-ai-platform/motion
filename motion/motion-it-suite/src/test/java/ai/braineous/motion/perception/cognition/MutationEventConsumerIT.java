package ai.braineous.motion.perception.cognition;

import ai.braineous.motion.perception.model.Observable;
import ai.braineous.motion.perception.model.Observation;
import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemMutation;
import ai.braineous.rag.prompt.cgo.api.Fact;
import ai.braineous.rag.prompt.observe.Console;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.bson.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;

@QuarkusTest
public class MutationEventConsumerIT {

    private static final String DB_NAME = "motion";
    private static final String COLLECTION_NAME = "mutation_observability";
    private static final String CREATED_AT = "2026-12-10T22:16:00Z";
    private static final String DEFINITION =
            "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'";
    private static final String COGNITIVE_QUERY =
            "select from llm where factId = 'PaymentRequest:PAY-1001' "
                    + DEFINITION
                    + "\n"
                    + "select from llm where factId = 'RiskProfile:RISK-4001' "
                    + DEFINITION;

    @Inject
    MutationPublisher mutationPublisher;

    @Inject
    MongoClient mongoClient;

    @Test
    public void test_1() {
        String mutationId = "mutation-observability-it-" + UUID.randomUUID();
        String anchorId = "PaymentRequest:PAY-OBS-" + UUID.randomUUID();

        SystemMutation mutation = new SystemMutation();
        mutation.setPerception(perception(anchorId));
        mutation.setMutationId(mutationId);
        mutation.setCreatedAt(CREATED_AT);
        mutation.setCognitiveQuery(COGNITIVE_QUERY);
        mutation.setCognitiveResultJson(
                "{\"gateResult\":{\"ok\":true,\"why\":\"approved\"}}");

        String emitted = mutation.toJson();
        MongoCollection<Document> observations = observations();

        try {
            Console.log("mutation_observability.db", DB_NAME);
            Console.log("mutation_observability.collection", COLLECTION_NAME);
            Console.log("MutationEventConsumerIT.mutationId", mutationId);

            this.mutationPublisher.publish(mutation);

            Document stored = await(observations, mutationId);

            Assertions.assertNotNull(stored);
            Assertions.assertNotNull(stored.get("_id"));
            stored.remove("_id");

            Assertions.assertEquals(Document.parse(emitted), stored);
            Assertions.assertEquals(mutationId, stored.getString("mutationId"));
            Assertions.assertEquals(CREATED_AT, stored.getString("createdAt"));
            Assertions.assertEquals(COGNITIVE_QUERY, stored.getString("cognitiveQuery"));
            Assertions.assertTrue(stored.getString("cognitiveQuery").contains(DEFINITION));
            Assertions.assertEquals(
                    anchorId,
                    stored.get("perception", Document.class)
                            .get("observation", Document.class)
                            .get("observable", Document.class)
                            .get("observableFactAnchor", Document.class)
                            .getString("id"));
        } finally {
            observations.deleteMany(eq("mutationId", mutationId));
        }
    }

    private Document await(MongoCollection<Document> observations, String mutationId) {
        Document stored = null;
        long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
        while (stored == null && System.nanoTime() < deadline) {
            stored = observations.find(eq("mutationId", mutationId)).first();
            if (stored == null) {
                try {
                    Thread.sleep(200L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return stored;
    }

    private MongoCollection<Document> observations() {
        return this.mongoClient.getDatabase(DB_NAME).getCollection(COLLECTION_NAME);
    }

    private Perception perception(String anchorId) {
        Fact anchor = new Fact(anchorId, "{\"id\":\"" + anchorId + "\"}");

        Observable observable = new Observable();
        observable.setObservableFactAnchor(anchor);

        Observation observation = new Observation();
        observation.setObservable(observable);

        Perception perception = new Perception();
        perception.setObservation(observation);
        return perception;
    }
}
