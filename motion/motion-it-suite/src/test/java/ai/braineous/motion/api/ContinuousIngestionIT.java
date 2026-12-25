package ai.braineous.motion.api;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
public class ContinuousIngestionIT {

    private static final String CGO_DATABASE = "cgo";
    private static final String CGO_NODE_COLLECTION = "cgo_nodes";
    private static final String CGO_EDGE_COLLECTION = "cgo_edges";

    @Inject
    MongoClient mongoClient;

    private MongoCollection<Document> nodeCollection;
    private MongoCollection<Document> edgeCollection;
    private final List<String> factIds = new ArrayList<String>();
    private final List<String> edgeIds = new ArrayList<String>();

    @BeforeEach
    public void setup() {
        MongoDatabase database = this.mongoClient.getDatabase(CGO_DATABASE);
        this.nodeCollection = database.getCollection(CGO_NODE_COLLECTION);
        this.edgeCollection = database.getCollection(CGO_EDGE_COLLECTION);
        this.factIds.clear();
        this.edgeIds.clear();
    }

    @AfterEach
    public void tearDown() {
        int factIndex = 0;
        while (factIndex < this.factIds.size()) {
            this.nodeCollection.deleteMany(eq("factId", this.factIds.get(factIndex)));
            factIndex = factIndex + 1;
        }

        int edgeIndex = 0;
        while (edgeIndex < this.edgeIds.size()) {
            this.edgeCollection.deleteMany(eq("edgeId", this.edgeIds.get(edgeIndex)));
            edgeIndex = edgeIndex + 1;
        }
    }

    @Test
    public void initialFactAndRelationshipIngestion() {
        Fixture fixture = this.fixture("initial");
        IngestionResult result = new ContinuousIngestion().ingest(new String[] {
                fixture.event("created", "linked")
        });

        this.assertSuccess(result, 0);
        this.assertPersistedFact(fixture.fromId, "created");
        this.assertPersistedFact(fixture.toId, "linked");
        this.assertPersistedEdge(fixture.edgeId, fixture.fromId, fixture.toId);
        assertEquals(1L, this.nodeCollection.countDocuments(eq("factId", fixture.fromId)));
        assertEquals(1L, this.nodeCollection.countDocuments(eq("factId", fixture.toId)));
        assertEquals(1L, this.edgeCollection.countDocuments(eq("edgeId", fixture.edgeId)));
    }

    @Test
    public void sameFactIdUpdatesDomainDataWithoutDuplicateFacts() {
        Fixture fixture = this.fixture("update");
        ContinuousIngestion ingestion = new ContinuousIngestion();

        this.assertSuccess(ingestion.ingest(new String[] {
                fixture.event("created", "linked")
        }), 0);
        this.assertSuccess(ingestion.ingest(new String[] {
                fixture.event("updated", "linked")
        }), 0);

        assertEquals(1L, this.nodeCollection.countDocuments(eq("factId", fixture.fromId)));
        assertEquals(1L, this.nodeCollection.countDocuments(eq("factId", fixture.toId)));
        this.assertPersistedFact(fixture.fromId, "updated");
        this.assertPersistedFact(fixture.toId, "linked");
        this.assertPersistedEdge(fixture.edgeId, fixture.fromId, fixture.toId);
    }

    @Test
    public void repeatedCanonicalEventDoesNotDuplicateRelationships() {
        Fixture fixture = this.fixture("repeat");
        ContinuousIngestion ingestion = new ContinuousIngestion();
        String event = fixture.event("created", "linked");

        this.assertSuccess(ingestion.ingest(new String[] {event}), 0);
        this.assertSuccess(ingestion.ingest(new String[] {event}), 0);

        assertEquals(1L, this.nodeCollection.countDocuments(eq("factId", fixture.fromId)));
        assertEquals(1L, this.nodeCollection.countDocuments(eq("factId", fixture.toId)));
        assertEquals(1L, this.edgeCollection.countDocuments(eq("edgeId", fixture.edgeId)));
        this.assertPersistedEdge(fixture.edgeId, fixture.fromId, fixture.toId);
    }

    @Test
    public void factOnlyUpdateLeavesExistingRelationshipsIntact() {
        Fixture fixture = this.fixture("fact-only");
        ContinuousIngestion ingestion = new ContinuousIngestion();

        this.assertSuccess(ingestion.ingest(new String[] {
                fixture.event("created", "linked")
        }), 0);
        this.assertSuccess(ingestion.ingest(new String[] {
                fixture.factOnlyEvent("revised", "linked")
        }), 0);

        this.assertPersistedFact(fixture.fromId, "revised");
        this.assertPersistedFact(fixture.toId, "linked");
        assertEquals(1L, this.edgeCollection.countDocuments(eq("edgeId", fixture.edgeId)));
        this.assertPersistedEdge(fixture.edgeId, fixture.fromId, fixture.toId);
    }

    @Test
    public void mixedValidAndInvalidEventsContinueIngestion() {
        Fixture fixture = this.fixture("mixed");
        IngestionResult result = new ContinuousIngestion().ingest(new String[] {
                "{not-json",
                fixture.event("created", "linked"),
                "{\"facts\":[]}"
        });

        assertEquals(3, result.getOutcomes().size());

        IngestionOutcome invalidJson = result.getOutcomes().get(0);
        assertEquals(0, invalidJson.getIndex());
        assertFalse(invalidJson.isSuccess());
        assertNotNull(invalidJson.getFailureReason());

        this.assertSuccess(result, 1);

        IngestionOutcome emptyFacts = result.getOutcomes().get(2);
        assertEquals(2, emptyFacts.getIndex());
        assertFalse(emptyFacts.isSuccess());
        assertEquals("facts must be a non-empty array", emptyFacts.getFailureReason());

        this.assertPersistedFact(fixture.fromId, "created");
        this.assertPersistedFact(fixture.toId, "linked");
        this.assertPersistedEdge(fixture.edgeId, fixture.fromId, fixture.toId);
    }

    private void assertSuccess(IngestionResult result, int index) {
        IngestionOutcome outcome = result.getOutcomes().get(index);
        assertEquals(index, outcome.getIndex());
        assertTrue(outcome.isSuccess());
        assertNull(outcome.getFailureReason());
    }

    private void assertPersistedFact(String factId, String status) {
        Document document = this.nodeCollection.find(eq("factId", factId)).first();
        assertNotNull(document);
        assertEquals(factId, document.getString("id"));
        assertEquals("atomic", document.getString("mode"));
        assertNotNull(document.getString("text"));
        assertTrue(document.getString("text").contains("\"status\":\"" + status + "\""));
    }

    private void assertPersistedEdge(String edgeId, String fromFactId, String toFactId) {
        Document document = this.edgeCollection.find(eq("edgeId", edgeId)).first();
        assertNotNull(document);
        assertEquals(edgeId, document.getString("id"));
        assertEquals("relational", document.getString("mode"));
        assertEquals(fromFactId, document.getString("fromFactId"));
        assertEquals(toFactId, document.getString("toFactId"));
    }

    private Fixture fixture(String name) {
        String suffix = name + "-" + UUID.randomUUID();
        Fixture fixture = new Fixture(
                this.trackFact("Fact:from:" + suffix),
                this.trackFact("Fact:to:" + suffix),
                this.trackEdge("Edge:from-to:" + suffix));
        return fixture;
    }

    private String trackFact(String factId) {
        this.factIds.add(factId);
        return factId;
    }

    private String trackEdge(String edgeId) {
        this.edgeIds.add(edgeId);
        return edgeId;
    }

    private static final class Fixture {
        private final String fromId;
        private final String toId;
        private final String edgeId;

        private Fixture(String fromId, String toId, String edgeId) {
            this.fromId = fromId;
            this.toId = toId;
            this.edgeId = edgeId;
        }

        private String event(String fromStatus, String toStatus) {
            return "{"
                    + "\"facts\":["
                    + factJson(this.fromId, fromStatus) + ","
                    + factJson(this.toId, toStatus)
                    + "],"
                    + "\"relationships\":[{"
                    + "\"id\":\"" + this.edgeId + "\","
                    + "\"fromFactId\":\"" + this.fromId + "\","
                    + "\"toFactId\":\"" + this.toId + "\""
                    + "}]"
                    + "}";
        }

        private String factOnlyEvent(String fromStatus, String toStatus) {
            return "{"
                    + "\"facts\":["
                    + factJson(this.fromId, fromStatus) + ","
                    + factJson(this.toId, toStatus)
                    + "]"
                    + "}";
        }

        private static String factJson(String factId, String status) {
            return "{\"id\":\"" + factId + "\",\"data\":{\"status\":\"" + status + "\"}}";
        }
    }
}
