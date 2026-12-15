package ai.braineous.motion.perception.cognition;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MutationObservabilityStoreTest {

    private static final String CREATED_AT = "2026-12-10T22:16:00Z";

    private static final String COGNITIVE_QUERY =
            "select from llm where factId = 'PaymentRequest:PAY-1001' "
                    + "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'\n"
                    + "select from llm where factId = 'RiskProfile:RISK-4001' "
                    + "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'";

    @Test
    public void test_1() {
        MongoCollection<Document> observations = mockCollection();
        MutationObservabilityStore store = store(observations);
        String payload = payload("mutation-obs-ut-1");

        store.insert(payload);

        verify(storeMongo(store), times(1)).getDatabase("motion");
        ArgumentCaptor<Document> inserted = ArgumentCaptor.forClass(Document.class);
        verify(observations, times(1)).insertOne(inserted.capture());

        Document observation = inserted.getValue();
        Assertions.assertEquals(Document.parse(payload), observation);
        Assertions.assertEquals(CREATED_AT, observation.getString("createdAt"));
        Assertions.assertEquals(COGNITIVE_QUERY, observation.getString("cognitiveQuery"));
        Assertions.assertNull(observation.get("_id"));
    }

    @Test
    public void test_2() {
        MongoCollection<Document> observations = mockCollection();
        MutationObservabilityStore store = store(observations);

        store.insert(payload("mutation-obs-ut-2a"));
        store.insert(payload("mutation-obs-ut-2b"));

        ArgumentCaptor<Document> inserted = ArgumentCaptor.forClass(Document.class);
        verify(observations, times(2)).insertOne(inserted.capture());
        verify(observations, never()).replaceOne(
                any(Bson.class),
                any(Document.class),
                any(ReplaceOptions.class));
        Assertions.assertEquals(
                "mutation-obs-ut-2a",
                inserted.getAllValues().get(0).getString("mutationId"));
        Assertions.assertEquals(
                "mutation-obs-ut-2b",
                inserted.getAllValues().get(1).getString("mutationId"));
        Assertions.assertEquals(
                COGNITIVE_QUERY,
                inserted.getAllValues().get(0).getString("cognitiveQuery"));
        Assertions.assertEquals(
                COGNITIVE_QUERY,
                inserted.getAllValues().get(1).getString("cognitiveQuery"));
    }

    private MutationObservabilityStore store(MongoCollection<Document> observations) {
        MongoDatabase database = mock(MongoDatabase.class);
        when(database.getCollection(anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0);
            Assertions.assertEquals("mutation_observability", name);
            return observations;
        });

        MongoClient client = mock(MongoClient.class);
        when(client.getDatabase(anyString())).thenReturn(database);

        return new MutationObservabilityStore(client, "motion", "mutation_observability");
    }

    private MongoClient storeMongo(MutationObservabilityStore store) {
        return store.mongoClient;
    }

    @SuppressWarnings("unchecked")
    private MongoCollection<Document> mockCollection() {
        return mock(MongoCollection.class);
    }

    private String payload(String mutationId) {
        Document source = new Document();
        source.append("perception", null);
        source.append("mutationId", mutationId);
        source.append("createdAt", CREATED_AT);
        source.append("cognitiveQuery", COGNITIVE_QUERY);
        source.append("cognitiveResultJson", null);
        return source.toJson();
    }
}
