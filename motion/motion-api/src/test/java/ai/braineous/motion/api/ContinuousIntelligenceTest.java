package ai.braineous.motion.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.braineous.motion.core.model.MotionEvent;
import io.braineous.motion.core.model.MotionReplaySignal;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ContinuousIntelligenceTest {

    @Test
    public void noArgConstructor() {
        ContinuousIntelligence intelligence = new ContinuousIntelligence();
        assertNotNull(intelligence);
    }

    @Test
    public void ingestNullEventsThrowsSystemException() {
        ContinuousIntelligence intelligence = new ContinuousIntelligence();
        assertThrows(SystemException.class, () -> intelligence.ingest(null));
    }

    @Test
    public void ingestEmptyArrayReturnsEmptyOutcomes() {
        IngestionResult result = new ContinuousIntelligence().ingest(new String[0]);
        assertNotNull(result);
        assertNotNull(result.getOutcomes());
        assertEquals(0, result.getOutcomes().size());
    }

    @Test
    public void ingestValidEventPublishesNormalizedMotionEvent() {
        RecordingPublisher publisher = new RecordingPublisher();
        String event = "{"
                + "\"eventId\":\"event-1\","
                + "\"subjectId\":\"ORDER-1001\","
                + "\"subjectType\":\"ORDER\","
                + "\"eventType\":\"ORDER_UPDATED\","
                + "\"originTime\":\"2026-09-07T16:30:00Z\","
                + "\"data\":{\"status\":\"SHIPPED\"}"
                + "}";

        IngestionResult result = new ContinuousIntelligence(publisher)
                .ingest(new String[] {event});
        IngestionOutcome outcome = result.getOutcomes().get(0);

        assertEquals(1, result.getOutcomes().size());
        assertEquals(0, outcome.getIndex());
        assertTrue(outcome.isSuccess());
        assertNull(outcome.getFailureReason());
        assertEquals(1, publisher.payloads.size());
        assertEquals("event-1", publisher.eventIds.get(0));

        MotionEvent motionEvent = MotionEvent.fromJson(publisher.payloads.get(0), MotionEvent.class);
        assertEquals("event-1", motionEvent.getEventId());
        assertEquals("ORDER_UPDATED", motionEvent.getEventType());
        assertEquals("ORDER_UPDATED", motionEvent.getOperation());
        assertEquals("ORDER-1001", motionEvent.getSubjectId());
        assertEquals("ORDER", motionEvent.getSubjectType());
        assertEquals("2026-09-07T16:30:00Z", motionEvent.getOriginTime());
        assertNotNull(motionEvent.getReceivedAt());
        assertEquals("{\"status\":\"SHIPPED\"}", motionEvent.getPayloadJson());
        assertReplay(motionEvent);
    }

    @Test
    public void ingestMissingOriginTimeFallsBackToReceivedAt() {
        RecordingPublisher publisher = new RecordingPublisher();
        String event = "{"
                + "\"eventId\":\"event-2\","
                + "\"subjectId\":\"ORDER-1002\","
                + "\"subjectType\":\"ORDER\","
                + "\"eventType\":\"ORDER_CREATED\","
                + "\"data\":{\"status\":\"CREATED\"}"
                + "}";

        IngestionOutcome outcome = new ContinuousIntelligence(publisher)
                .ingest(new String[] {event})
                .getOutcomes()
                .get(0);

        assertTrue(outcome.isSuccess());
        MotionEvent motionEvent = MotionEvent.fromJson(publisher.payloads.get(0), MotionEvent.class);
        assertEquals(motionEvent.getReceivedAt(), motionEvent.getOriginTime());
        assertReplay(motionEvent);
    }

    @Test
    public void ingestInvalidJsonFailsAndContinues() {
        RecordingPublisher publisher = new RecordingPublisher();
        String valid = "{"
                + "\"eventId\":\"event-3\","
                + "\"subjectId\":\"ORDER-1003\","
                + "\"subjectType\":\"ORDER\","
                + "\"eventType\":\"ORDER_UPDATED\","
                + "\"originTime\":\"2026-09-07T18:00:00Z\","
                + "\"data\":{\"status\":\"DELIVERED\"}"
                + "}";

        IngestionResult result = new ContinuousIntelligence(publisher).ingest(new String[] {
                "{not-json",
                valid
        });

        assertEquals(2, result.getOutcomes().size());
        assertEquals(0, result.getOutcomes().get(0).getIndex());
        assertFalse(result.getOutcomes().get(0).isSuccess());
        assertEquals("event must be canonical JSON", result.getOutcomes().get(0).getFailureReason());
        assertEquals(1, result.getOutcomes().get(1).getIndex());
        assertTrue(result.getOutcomes().get(1).isSuccess());
        assertEquals(1, publisher.payloads.size());
    }

    @Test
    public void ingestMissingEventIdFails() {
        RecordingPublisher publisher = new RecordingPublisher();
        IngestionOutcome outcome = new ContinuousIntelligence(publisher)
                .ingest(new String[] {
                        "{\"subjectId\":\"ORDER-1001\",\"subjectType\":\"ORDER\",\"eventType\":\"ORDER_UPDATED\",\"data\":{}}"
                })
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("eventId is required", outcome.getFailureReason());
        assertEquals(0, publisher.payloads.size());
    }

    @Test
    public void ingestMissingDataFails() {
        RecordingPublisher publisher = new RecordingPublisher();
        IngestionOutcome outcome = new ContinuousIntelligence(publisher)
                .ingest(new String[] {
                        "{\"eventId\":\"event-4\",\"subjectId\":\"ORDER-1001\",\"subjectType\":\"ORDER\",\"eventType\":\"ORDER_UPDATED\"}"
                })
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("data is required", outcome.getFailureReason());
        assertEquals(0, publisher.payloads.size());
    }

    @Test
    public void ingestDataMustBeObject() {
        RecordingPublisher publisher = new RecordingPublisher();
        IngestionOutcome outcome = new ContinuousIntelligence(publisher)
                .ingest(new String[] {
                        "{\"eventId\":\"event-5\",\"subjectId\":\"ORDER-1001\",\"subjectType\":\"ORDER\",\"eventType\":\"ORDER_UPDATED\",\"data\":\"SHIPPED\"}"
                })
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("data must be a JSON object", outcome.getFailureReason());
        assertEquals(0, publisher.payloads.size());
    }

    @Test
    public void ingestNullEventFails() {
        RecordingPublisher publisher = new RecordingPublisher();
        IngestionOutcome outcome = new ContinuousIntelligence(publisher)
                .ingest(new String[] {null})
                .getOutcomes()
                .get(0);

        assertFalse(outcome.isSuccess());
        assertEquals("event is required", outcome.getFailureReason());
        assertEquals(0, publisher.payloads.size());
    }

    @Test
    public void ingestPublisherFailureThrowsSystemException() {
        MotionEventPublisher publisher = new MotionEventPublisher() {
            @Override
            public void publish(String eventId, String motionEventJson) {
                throw new SystemException("ingestion system failure");
            }

            @Override
            public void close() {
            }
        };

        String event = "{"
                + "\"eventId\":\"event-6\","
                + "\"subjectId\":\"ORDER-1001\","
                + "\"subjectType\":\"ORDER\","
                + "\"eventType\":\"ORDER_UPDATED\","
                + "\"data\":{\"status\":\"SHIPPED\"}"
                + "}";

        assertThrows(
                SystemException.class,
                () -> new ContinuousIntelligence(publisher).ingest(new String[] {event}));
    }

    @Test
    public void publishedReplaySnapshotOmitsAttachedReplaySignal() {
        RecordingPublisher publisher = new RecordingPublisher();
        String event = "{"
                + "\"eventId\":\"event-7\","
                + "\"subjectId\":\"ORDER-1001\","
                + "\"subjectType\":\"ORDER\","
                + "\"eventType\":\"ORDER_UPDATED\","
                + "\"originTime\":\"2026-09-07T16:30:00Z\","
                + "\"data\":{\"status\":\"SHIPPED\"}"
                + "}";

        new ContinuousIntelligence(publisher).ingest(new String[] {event});

        MotionEvent published = MotionEvent.fromJson(publisher.payloads.get(0), MotionEvent.class);
        JsonObject snapshot = JsonParser.parseString(
                published.getReplaySignal().getMotionEventJson()).getAsJsonObject();
        assertTrue(snapshot.get("replaySignal").isJsonNull());
        assertEquals("event-7", snapshot.get("eventId").getAsString());
    }

    private void assertReplay(MotionEvent motionEvent) {
        MotionReplaySignal replaySignal = motionEvent.getReplaySignal();
        assertNotNull(replaySignal);
        assertEquals("FAILURE_RECOVERY", replaySignal.getReplayLevel());
        assertEquals("REPLAY_NOT_REQUIRED", replaySignal.getReasonCode());
        assertEquals(
                "Replay is not required for accepted Motion event",
                replaySignal.getMessage());
        assertEquals(motionEvent.getEventId(), replaySignal.getMotionEventId());
        assertEquals(motionEvent.getEventType(), replaySignal.getEventType());
        assertEquals(motionEvent.getOriginTime(), replaySignal.getReplayFromTime());
        assertEquals(motionEvent.getOriginTime(), replaySignal.getReplayToTime());
        assertEquals(motionEvent.getOriginTime(), replaySignal.getAsOfTime());
        assertNotNull(replaySignal.getMotionEventJson());
    }

    private static final class RecordingPublisher implements MotionEventPublisher {

        private final List<String> eventIds = new ArrayList<String>();
        private final List<String> payloads = new ArrayList<String>();

        @Override
        public void publish(String eventId, String motionEventJson) {
            this.eventIds.add(eventId);
            this.payloads.add(motionEventJson);
        }

        @Override
        public void close() {
        }
    }
}
