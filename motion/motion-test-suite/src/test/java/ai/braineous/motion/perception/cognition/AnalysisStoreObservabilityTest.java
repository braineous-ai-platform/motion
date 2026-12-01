package ai.braineous.motion.perception.cognition;

import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemAnalysis;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AnalysisStoreObservabilityTest {

    private static final Set<String> SYSTEM_ANALYSIS_FIELDS = new HashSet<String>(
            Arrays.asList(
                    "perception",
                    "analysisId",
                    "createdAt",
                    "cognitiveQuery",
                    "cognitiveResultJson"));

    @Test
    public void test_1() {
        MongoCollection<Document> analyses = mockCollection();
        MongoCollection<Document> observations = mockCollection();
        AnalysisStore store = store(analyses, observations);

        store.put(analysis("analysis-obs-ut-1", "2026-11-29T18:00:00Z", "select a"));
        store.put(analysis("analysis-obs-ut-1", "2026-11-29T18:01:00Z", "select b"));

        ArgumentCaptor<Document> inserted = ArgumentCaptor.forClass(Document.class);
        verify(analyses, times(2)).replaceOne(
                any(Bson.class),
                any(Document.class),
                any(ReplaceOptions.class));
        verify(observations, times(2)).insertOne(inserted.capture());

        List<Document> rows = inserted.getAllValues();
        Assertions.assertEquals(2, rows.size());
        assertSystemAnalysisFields(rows.get(0));
        assertSystemAnalysisFields(rows.get(1));
        Assertions.assertEquals("analysis-obs-ut-1", rows.get(0).getString("analysisId"));
        Assertions.assertEquals("analysis-obs-ut-1", rows.get(1).getString("analysisId"));
        Assertions.assertEquals("2026-11-29T18:00:00Z", rows.get(0).getString("createdAt"));
        Assertions.assertEquals("2026-11-29T18:01:00Z", rows.get(1).getString("createdAt"));
        Assertions.assertEquals("select a", rows.get(0).getString("cognitiveQuery"));
        Assertions.assertEquals("select b", rows.get(1).getString("cognitiveQuery"));
        Assertions.assertNotEquals(rows.get(0).toJson(), rows.get(1).toJson());
        Assertions.assertNull(rows.get(0).get("_id"));
        Assertions.assertNull(rows.get(1).get("_id"));
    }

    @Test
    public void test_2() {
        MongoCollection<Document> analyses = mockCollection();
        MongoCollection<Document> observations = mockCollection();
        doThrow(new RuntimeException("observability insert failed"))
                .when(observations)
                .insertOne(any(Document.class));

        AnalysisStore store = store(analyses, observations);

        Assertions.assertDoesNotThrow(
                () -> store.put(analysis("analysis-obs-ut-2", "2026-11-29T18:02:00Z", "select c")));

        verify(analyses, times(1)).replaceOne(
                any(Bson.class),
                any(Document.class),
                any(ReplaceOptions.class));
        verify(observations, times(1)).insertOne(any(Document.class));
    }

    @Test
    public void test_3() {
        MongoCollection<Document> analyses = mockCollection();
        MongoCollection<Document> observations = mockCollection();
        AnalysisStore store = store(analyses, observations);

        store.remove("analysis-obs-ut-3");

        verify(analyses, times(1)).deleteOne(any(Bson.class));
        verify(observations, never()).deleteOne(any(Bson.class));
        verify(observations, never()).insertOne(any(Document.class));
    }

    private AnalysisStore store(
            MongoCollection<Document> analyses,
            MongoCollection<Document> observations) {
        MongoDatabase database = mock(MongoDatabase.class);
        when(database.getCollection(anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0);
            if ("analysis_observability".equals(name)) {
                return observations;
            }
            return analyses;
        });

        MongoClient client = mock(MongoClient.class);
        when(client.getDatabase(anyString())).thenReturn(database);

        return new AnalysisStore(client, "motion", "analysis_store");
    }

    @SuppressWarnings("unchecked")
    private MongoCollection<Document> mockCollection() {
        return mock(MongoCollection.class);
    }

    private SystemAnalysis analysis(
            String analysisId,
            String createdAt,
            String cognitiveQuery) {
        SystemAnalysis analysis = new SystemAnalysis();
        analysis.setPerception(new Perception());
        analysis.setAnalysisId(analysisId);
        analysis.setCreatedAt(createdAt);
        analysis.setCognitiveQuery(cognitiveQuery);
        analysis.setCognitiveResultJson("{\"gateResult\":{\"ok\":true,\"why\":\"approved\"}}");
        return analysis;
    }

    private void assertSystemAnalysisFields(Document observation) {
        Assertions.assertEquals(SYSTEM_ANALYSIS_FIELDS, observation.keySet());
    }
}
