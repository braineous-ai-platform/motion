package ai.braineous.motion.api;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.in;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ContinuousIntelligenceIT {

    private static final String MONGO_URI = "mongodb://localhost:27018";
    private static final String SUBJECT_TYPE = "ORDER";
    private static final Duration POLL_TIMEOUT = Duration.ofSeconds(20);

    private MongoClient mongoClient;
    private MongoCollection<Document> happeningCollection;
    private MongoCollection<Document> operationalViewCollection;
    private MongoCollection<Document> nodeCollection;
    private MongoCollection<Document> edgeCollection;

    private final List<String> subjectIds = new ArrayList<String>();
    private final List<String> eventIds = new ArrayList<String>();
    private final List<String> frameIds = new ArrayList<String>();

    @BeforeEach
    public void setup() {
        this.mongoClient = MongoClients.create(MONGO_URI);
        MongoDatabase motionDatabase = this.mongoClient.getDatabase("motion");
        this.happeningCollection = motionDatabase.getCollection("motion_happening_store");
        this.operationalViewCollection = motionDatabase.getCollection("operational_view");

        MongoDatabase cgoDatabase = this.mongoClient.getDatabase("cgo");
        this.nodeCollection = cgoDatabase.getCollection("cgo_nodes");
        this.edgeCollection = cgoDatabase.getCollection("cgo_edges");

        this.subjectIds.clear();
        this.eventIds.clear();
        this.frameIds.clear();
    }

    @AfterEach
    public void tearDown() {
        try {
            this.cleanupTestOwnedData();
        } finally {
            if (this.mongoClient != null) {
                this.mongoClient.close();
            }
        }
    }

    @Test
    public void validCanonicalEventReceivesKafkaAckAndIsProcessedDownstream() {
        Fixture fixture = this.fixture("ack");
        IngestionResult result = new ContinuousIntelligence().ingest(new String[] {
                fixture.event(fixture.eventId, "2026-09-07T16:30:00Z", "SHIPPED")
        });

        this.assertSuccess(result, 0);
        this.awaitProcessed(fixture.subjectId, fixture.eventId, "2026-09-07T16:30:00Z");
        this.assertHappeningContains(fixture.subjectId, fixture.eventId, "2026-09-07T16:30:00Z");
        this.assertOperationalViewContains(fixture.frameId, fixture.eventId);
        this.assertCgoContains(fixture.frameId, fixture.eventId);
    }

    @Test
    public void multipleEventsForSameSubjectReuseMotionFrame() {
        Fixture fixture = this.fixture("frame");
        String secondEventId = this.trackEvent("CI-EVT-frame-2-" + fixture.suffix);
        ContinuousIntelligence intelligence = new ContinuousIntelligence();

        this.assertSuccess(intelligence.ingest(new String[] {
                fixture.event(fixture.eventId, "2026-09-07T16:30:00Z", "CREATED")
        }), 0);
        this.awaitProcessed(fixture.subjectId, fixture.eventId, "2026-09-07T16:30:00Z");

        this.assertSuccess(intelligence.ingest(new String[] {
                fixture.event(secondEventId, "2026-09-07T16:31:00Z", "UPDATED")
        }), 0);
        this.awaitFrameEvents(fixture.subjectId, fixture.eventId, secondEventId);

        Document happening = this.findHappeningWithEvents(
                fixture.subjectId,
                fixture.eventId,
                secondEventId);
        assertNotNull(happening);
        assertEquals(fixture.frameId, happening.getString("frameId"));

        Document operationalView = this.findOperationalViewWithEvents(
                fixture.frameId,
                fixture.eventId,
                secondEventId);
        assertNotNull(operationalView);
        this.assertCgoContains(fixture.frameId, fixture.eventId);
        this.assertCgoContains(fixture.frameId, secondEventId);
    }

    @Test
    public void mixedValidAndInvalidEventsContinueProcessing() {
        Fixture fixture = this.fixture("mixed");
        IngestionResult result = new ContinuousIntelligence().ingest(new String[] {
                "{not-json",
                fixture.event(fixture.eventId, "2026-09-07T18:00:00Z", "DELIVERED"),
                "{\"eventId\":\"missing-fields\"}"
        });

        assertEquals(3, result.getOutcomes().size());

        IngestionOutcome invalidJson = result.getOutcomes().get(0);
        assertEquals(0, invalidJson.getIndex());
        assertFalse(invalidJson.isSuccess());
        assertEquals("event must be canonical JSON", invalidJson.getFailureReason());

        this.assertSuccess(result, 1);

        IngestionOutcome missingFields = result.getOutcomes().get(2);
        assertEquals(2, missingFields.getIndex());
        assertFalse(missingFields.isSuccess());
        assertEquals("subjectId is required", missingFields.getFailureReason());

        this.awaitProcessed(fixture.subjectId, fixture.eventId, "2026-09-07T18:00:00Z");
        this.assertHappeningContains(fixture.subjectId, fixture.eventId, "2026-09-07T18:00:00Z");
        this.assertOperationalViewContains(fixture.frameId, fixture.eventId);
        this.assertCgoContains(fixture.frameId, fixture.eventId);
    }

    @Test
    public void missingOriginTimeUsesReceivedAtFallback() {
        Fixture fixture = this.fixture("fallback");
        String event = "{"
                + "\"eventId\":\"" + fixture.eventId + "\","
                + "\"subjectId\":\"" + fixture.subjectId + "\","
                + "\"subjectType\":\"" + SUBJECT_TYPE + "\","
                + "\"eventType\":\"ORDER_CREATED\","
                + "\"data\":{\"status\":\"CREATED\"}"
                + "}";

        IngestionResult result = new ContinuousIntelligence().ingest(new String[] {event});
        this.assertSuccess(result, 0);

        Document motionEvent = this.awaitMotionEvent(fixture.subjectId, fixture.eventId);
        assertNotNull(motionEvent.getString("receivedAt"));
        assertEquals(motionEvent.getString("receivedAt"), motionEvent.getString("originTime"));
        this.awaitOperationalView(fixture.frameId, fixture.eventId);
        this.awaitCgo(fixture.frameId, fixture.eventId);
        this.assertOperationalViewContains(fixture.frameId, fixture.eventId);
        this.assertCgoContains(fixture.frameId, fixture.eventId);
    }

    private void assertSuccess(IngestionResult result, int index) {
        IngestionOutcome outcome = result.getOutcomes().get(index);
        assertEquals(index, outcome.getIndex());
        assertTrue(outcome.isSuccess());
        assertNull(outcome.getFailureReason());
    }

    private void awaitProcessed(String subjectId, String eventId, String originTime) {
        Document motionEvent = this.awaitMotionEvent(subjectId, eventId);
        assertEquals(originTime, motionEvent.getString("originTime"));
        this.awaitOperationalView(this.frameId(subjectId), eventId);
        this.awaitCgo(this.frameId(subjectId), eventId);
    }

    private Document awaitMotionEvent(String subjectId, String eventId) {
        long deadline = System.nanoTime() + POLL_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            Document motionEvent = this.findMotionEvent(subjectId, eventId);
            if (motionEvent != null) {
                return motionEvent;
            }
            this.sleepBriefly();
        }
        throw new AssertionError("timed out waiting for happening event " + eventId);
    }

    private void awaitFrameEvents(String subjectId, String firstEventId, String secondEventId) {
        long deadline = System.nanoTime() + POLL_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            Document happening = this.findHappeningWithEvents(subjectId, firstEventId, secondEventId);
            if (happening != null) {
                this.awaitOperationalView(this.frameId(subjectId), secondEventId);
                this.awaitCgo(this.frameId(subjectId), secondEventId);
                return;
            }
            this.sleepBriefly();
        }
        throw new AssertionError(
                "timed out waiting for MotionFrame events " + firstEventId + "," + secondEventId);
    }

    private void awaitOperationalView(String frameId, String eventId) {
        long deadline = System.nanoTime() + POLL_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            if (this.findOperationalViewWithEvents(frameId, eventId) != null) {
                return;
            }
            this.sleepBriefly();
        }
        throw new AssertionError("timed out waiting for operational view event " + eventId);
    }

    private void awaitCgo(String frameId, String eventId) {
        long deadline = System.nanoTime() + POLL_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            Document frameNode = this.nodeCollection.find(eq("factId", "MotionFrame:" + frameId)).first();
            Document eventNode = this.nodeCollection.find(eq("factId", "MotionEvent:" + eventId)).first();
            Document edge = this.edgeCollection.find(
                    eq("edgeId", "Edge:MotionFrame:" + frameId + "->MotionEvent:" + eventId)).first();
            if (frameNode != null && eventNode != null && edge != null) {
                return;
            }
            this.sleepBriefly();
        }
        throw new AssertionError("timed out waiting for CGO event " + eventId);
    }

    private void assertHappeningContains(String subjectId, String eventId, String originTime) {
        Document motionEvent = this.findMotionEvent(subjectId, eventId);
        assertNotNull(motionEvent);
        assertEquals(eventId, motionEvent.getString("eventId"));
        assertEquals(subjectId, motionEvent.getString("subjectId"));
        assertEquals(SUBJECT_TYPE, motionEvent.getString("subjectType"));
        assertEquals(originTime, motionEvent.getString("originTime"));
        assertNotNull(motionEvent.get("replaySignal"));
    }

    private void assertOperationalViewContains(String frameId, String eventId) {
        Document operationalView = this.findOperationalViewWithEvents(frameId, eventId);
        assertNotNull(operationalView);
        assertEquals(frameId, operationalView.getString("viewId"));
    }

    private void assertCgoContains(String frameId, String eventId) {
        Document frameNode = this.nodeCollection.find(eq("factId", "MotionFrame:" + frameId)).first();
        Document eventNode = this.nodeCollection.find(eq("factId", "MotionEvent:" + eventId)).first();
        Document edge = this.edgeCollection.find(
                eq("edgeId", "Edge:MotionFrame:" + frameId + "->MotionEvent:" + eventId)).first();

        assertNotNull(frameNode);
        assertEquals("atomic", frameNode.getString("mode"));
        assertNotNull(eventNode);
        assertEquals("atomic", eventNode.getString("mode"));
        assertNotNull(edge);
        assertEquals("relational", edge.getString("mode"));
        assertEquals("MotionFrame:" + frameId, edge.getString("fromFactId"));
        assertEquals("MotionEvent:" + eventId, edge.getString("toFactId"));
    }

    private Document findMotionEvent(String subjectId, String eventId) {
        for (Document happening : this.happeningCollection.find(
                and(eq("subjectId", subjectId), eq("subjectType", SUBJECT_TYPE)))) {
            Document record = happening.get("record", Document.class);
            if (record == null) {
                continue;
            }
            Document motionFrame = record.get("motionFrame", Document.class);
            if (motionFrame == null) {
                continue;
            }
            List<Document> motionEvents = motionFrame.getList("motionEvents", Document.class);
            if (motionEvents == null) {
                continue;
            }
            int eventIndex = 0;
            while (eventIndex < motionEvents.size()) {
                Document motionEvent = motionEvents.get(eventIndex);
                if (motionEvent != null && eventId.equals(motionEvent.getString("eventId"))) {
                    return motionEvent;
                }
                eventIndex = eventIndex + 1;
            }
        }
        return null;
    }

    private Document findHappeningWithEvents(
            String subjectId,
            String firstEventId,
            String secondEventId) {
        for (Document happening : this.happeningCollection.find(
                and(eq("subjectId", subjectId), eq("subjectType", SUBJECT_TYPE)))) {
            Document record = happening.get("record", Document.class);
            if (record == null) {
                continue;
            }
            Document motionFrame = record.get("motionFrame", Document.class);
            if (motionFrame == null) {
                continue;
            }
            List<Document> motionEvents = motionFrame.getList("motionEvents", Document.class);
            if (this.containsEvent(motionEvents, firstEventId)
                    && this.containsEvent(motionEvents, secondEventId)) {
                return happening;
            }
        }
        return null;
    }

    private Document findOperationalViewWithEvents(String frameId, String eventId) {
        return this.findOperationalViewWithEvents(frameId, eventId, null);
    }

    private Document findOperationalViewWithEvents(
            String frameId,
            String firstEventId,
            String secondEventId) {
        for (Document operationalView : this.operationalViewCollection.find(eq("viewId", frameId))) {
            List<String> sourceEventIds = operationalView.getList("sourceEventIds", String.class);
            if (sourceEventIds == null) {
                continue;
            }
            if (!sourceEventIds.contains(firstEventId)) {
                continue;
            }
            if (secondEventId != null && !sourceEventIds.contains(secondEventId)) {
                continue;
            }
            return operationalView;
        }
        return null;
    }

    private boolean containsEvent(List<Document> motionEvents, String eventId) {
        if (motionEvents == null) {
            return false;
        }
        int eventIndex = 0;
        while (eventIndex < motionEvents.size()) {
            Document motionEvent = motionEvents.get(eventIndex);
            if (motionEvent != null && eventId.equals(motionEvent.getString("eventId"))) {
                return true;
            }
            eventIndex = eventIndex + 1;
        }
        return false;
    }

    private void cleanupTestOwnedData() {
        if (!this.subjectIds.isEmpty()) {
            this.happeningCollection.deleteMany(in("subjectId", this.subjectIds));
        }
        if (!this.frameIds.isEmpty()) {
            this.operationalViewCollection.deleteMany(in("viewId", this.frameIds));
        }

        List<String> factIds = new ArrayList<String>();
        int frameIndex = 0;
        while (frameIndex < this.frameIds.size()) {
            factIds.add("MotionFrame:" + this.frameIds.get(frameIndex));
            frameIndex = frameIndex + 1;
        }
        int eventIndex = 0;
        while (eventIndex < this.eventIds.size()) {
            factIds.add("MotionEvent:" + this.eventIds.get(eventIndex));
            eventIndex = eventIndex + 1;
        }
        if (!factIds.isEmpty()) {
            this.nodeCollection.deleteMany(in("factId", factIds));
        }

        List<String> edgeIds = new ArrayList<String>();
        frameIndex = 0;
        while (frameIndex < this.frameIds.size()) {
            String frameId = this.frameIds.get(frameIndex);
            eventIndex = 0;
            while (eventIndex < this.eventIds.size()) {
                edgeIds.add("Edge:MotionFrame:" + frameId + "->MotionEvent:" + this.eventIds.get(eventIndex));
                eventIndex = eventIndex + 1;
            }
            frameIndex = frameIndex + 1;
        }
        if (!edgeIds.isEmpty()) {
            this.edgeCollection.deleteMany(in("edgeId", edgeIds));
        }
    }

    private void sleepBriefly() {
        try {
            Thread.sleep(250L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted while polling", exception);
        }
    }

    private Fixture fixture(String name) {
        String suffix = name + "-" + UUID.randomUUID();
        String subjectId = this.trackSubject("CI-SUBJ-" + suffix);
        String eventId = this.trackEvent("CI-EVT-" + suffix);
        String frameId = this.trackFrame(this.frameId(subjectId));
        return new Fixture(suffix, subjectId, eventId, frameId);
    }

    private String frameId(String subjectId) {
        return subjectId + ":" + SUBJECT_TYPE + ":" + SUBJECT_TYPE + "_OPERATION_FRAME:frame";
    }

    private String trackSubject(String subjectId) {
        this.subjectIds.add(subjectId);
        return subjectId;
    }

    private String trackEvent(String eventId) {
        this.eventIds.add(eventId);
        return eventId;
    }

    private String trackFrame(String frameId) {
        this.frameIds.add(frameId);
        return frameId;
    }

    private static final class Fixture {
        private final String suffix;
        private final String subjectId;
        private final String eventId;
        private final String frameId;

        private Fixture(String suffix, String subjectId, String eventId, String frameId) {
            this.suffix = suffix;
            this.subjectId = subjectId;
            this.eventId = eventId;
            this.frameId = frameId;
        }

        private String event(String eventId, String originTime, String status) {
            return "{"
                    + "\"eventId\":\"" + eventId + "\","
                    + "\"subjectId\":\"" + this.subjectId + "\","
                    + "\"subjectType\":\"" + SUBJECT_TYPE + "\","
                    + "\"eventType\":\"ORDER_UPDATED\","
                    + "\"originTime\":\"" + originTime + "\","
                    + "\"data\":{\"status\":\"" + status + "\"}"
                    + "}";
        }
    }
}
