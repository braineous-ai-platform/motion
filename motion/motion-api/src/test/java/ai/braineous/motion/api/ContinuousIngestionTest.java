package ai.braineous.motion.api;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.model.Filters;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ContinuousIngestionTest {

    private final List<String> factIds = new ArrayList<String>();
    private final List<String> edgeIds = new ArrayList<String>();

    @AfterEach
    public void tearDown() {
        MongoClient mongoClient = MongoClients.create("mongodb://localhost:27017");
        try {
            int factIndex = 0;
            while (factIndex < this.factIds.size()) {
                mongoClient.getDatabase("cgo")
                        .getCollection("cgo_nodes")
                        .deleteMany(Filters.eq("factId", this.factIds.get(factIndex)));
                factIndex = factIndex + 1;
            }

            int edgeIndex = 0;
            while (edgeIndex < this.edgeIds.size()) {
                mongoClient.getDatabase("cgo")
                        .getCollection("cgo_edges")
                        .deleteMany(Filters.eq("edgeId", this.edgeIds.get(edgeIndex)));
                edgeIndex = edgeIndex + 1;
            }
        } finally {
            mongoClient.close();
        }
    }

    @Test
    public void noArgConstructor() {
        ContinuousIngestion ingestion = new ContinuousIngestion();
        assertNotNull(ingestion);
    }

    @Test
    public void ingestNullEventsThrowsSystemException() {
        ContinuousIngestion ingestion = new ContinuousIngestion();
        assertThrows(SystemException.class, () -> ingestion.ingest(null));
    }

    @Test
    public void ingestEmptyArrayReturnsEmptyOutcomes() {
        IngestionResult result = new ContinuousIngestion().ingest(new String[0]);
        assertNotNull(result);
        assertNotNull(result.getOutcomes());
        assertEquals(0, result.getOutcomes().size());
    }

    @Test
    public void ingestValidFactsAndRelationshipSucceeds() {
        String suffix = UUID.randomUUID().toString();
        String fromId = this.trackFact("Fact:from:" + suffix);
        String toId = this.trackFact("Fact:to:" + suffix);
        String edgeId = this.trackEdge("Edge:from-to:" + suffix);

        String event = "{"
                + "\"facts\":["
                + "{\"id\":\"" + fromId + "\",\"data\":{\"kind\":\"from\"}},"
                + "{\"id\":\"" + toId + "\",\"data\":{\"kind\":\"to\"}}"
                + "],"
                + "\"relationships\":["
                + "{\"id\":\"" + edgeId + "\",\"fromFactId\":\"" + fromId + "\",\"toFactId\":\"" + toId + "\"}"
                + "]"
                + "}";

        IngestionResult result = new ContinuousIngestion().ingest(new String[] {event});
        IngestionOutcome outcome = result.getOutcomes().get(0);

        assertEquals(1, result.getOutcomes().size());
        assertEquals(0, outcome.getIndex());
        assertTrue(outcome.isSuccess());
        assertNull(outcome.getFailureReason());
    }

    @Test
    public void ingestFactsOnlySucceeds() {
        String suffix = UUID.randomUUID().toString();
        String factId = this.trackFact("Fact:only:" + suffix);
        String event = "{\"facts\":[{\"id\":\"" + factId + "\",\"data\":{\"value\":1}}]}";

        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {event})
                .getOutcomes()
                .get(0);

        assertTrue(outcome.isSuccess());
        assertNull(outcome.getFailureReason());
    }

    @Test
    public void ingestInvalidJsonFailsAndContinues() {
        String suffix = UUID.randomUUID().toString();
        String factId = this.trackFact("Fact:after-invalid:" + suffix);
        String valid = "{\"facts\":[{\"id\":\"" + factId + "\",\"data\":{\"ok\":true}}]}";

        IngestionResult result = new ContinuousIngestion().ingest(new String[] {
                "{not-json",
                valid
        });

        assertEquals(2, result.getOutcomes().size());
        assertEquals(0, result.getOutcomes().get(0).getIndex());
        assertFalse(result.getOutcomes().get(0).isSuccess());
        assertNotNull(result.getOutcomes().get(0).getFailureReason());
        assertEquals(1, result.getOutcomes().get(1).getIndex());
        assertTrue(result.getOutcomes().get(1).isSuccess());
    }

    @Test
    public void ingestMissingFactsFails() {
        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {"{\"relationships\":[]}"})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("facts is mandatory", outcome.getFailureReason());
    }

    @Test
    public void ingestEmptyFactsFails() {
        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {"{\"facts\":[]}"})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("facts must be a non-empty array", outcome.getFailureReason());
    }

    @Test
    public void ingestFactMissingDataFails() {
        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {"{\"facts\":[{\"id\":\"Fact:missing-data\"}]}"})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("facts[0].data is required", outcome.getFailureReason());
    }

    @Test
    public void ingestRelationshipEndpointOutsideEventFails() {
        String event = "{"
                + "\"facts\":[{\"id\":\"Fact:only-one\",\"data\":{}}],"
                + "\"relationships\":[{"
                + "\"id\":\"Edge:missing-endpoint\","
                + "\"fromFactId\":\"Fact:only-one\","
                + "\"toFactId\":\"Fact:absent\""
                + "}]"
                + "}";

        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {event})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals(
                "relationship endpoints must exist within the same event facts array",
                outcome.getFailureReason());
    }

    @Test
    public void ingestSelfEdgeDoesNotReportSuccessWhenBindingFails() {
        String suffix = UUID.randomUUID().toString();
        String factId = this.trackFact("Fact:self:" + suffix);
        String edgeId = this.trackEdge("Edge:self:" + suffix);
        String event = "{"
                + "\"facts\":[{\"id\":\"" + factId + "\",\"data\":{\"kind\":\"self\"}}],"
                + "\"relationships\":[{"
                + "\"id\":\"" + edgeId + "\","
                + "\"fromFactId\":\"" + factId + "\","
                + "\"toFactId\":\"" + factId + "\""
                + "}]"
                + "}";

        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {event})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("relationship binding failed: " + edgeId, outcome.getFailureReason());
    }

    @Test
    public void ingestNullEventFails() {
        IngestionOutcome outcome = new ContinuousIngestion()
                .ingest(new String[] {null})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("event is required", outcome.getFailureReason());
    }

    private String trackFact(String factId) {
        this.factIds.add(factId);
        return factId;
    }

    private String trackEdge(String edgeId) {
        this.edgeIds.add(edgeId);
        return edgeId;
    }
}
