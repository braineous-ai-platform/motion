package ai.braineous.motion.api;

import io.braineous.motion.core.model.MotionEvent;
import io.braineous.motion.core.model.MotionReplaySignal;

import java.time.Instant;

final class OperationalEventNormalizer {

    MotionEvent normalize(OperationalEvent event) {
        String receivedAt = Instant.now().toString();

        MotionEvent motionEvent = new MotionEvent();
        motionEvent.setEventId(event.getEventId());
        motionEvent.setEventType(event.getEventType());
        motionEvent.setReceivedAt(receivedAt);
        motionEvent.setSubjectId(event.getSubjectId());
        motionEvent.setSubjectType(event.getSubjectType());
        motionEvent.setOperation(event.getEventType());
        motionEvent.setPayloadJson(event.getDataJson());
        motionEvent.setOriginTime(event.getOriginTime());
        applyOriginTimeFallback(motionEvent);

        MotionReplaySignal replaySignal = evaluateReplay(motionEvent);
        motionEvent.setReplaySignal(replaySignal);
        return motionEvent;
    }

    private void applyOriginTimeFallback(MotionEvent motionEvent) {
        String originTime = motionEvent.getOriginTime();

        if (originTime == null) {
            motionEvent.setOriginTime(motionEvent.getReceivedAt());
            return;
        }

        if (originTime.trim().isEmpty()) {
            motionEvent.setOriginTime(motionEvent.getReceivedAt());
        }
    }

    private MotionReplaySignal evaluateReplay(MotionEvent motionEvent) {
        MotionReplaySignal replaySignal = new MotionReplaySignal();

        replaySignal.setReplayLevel("FAILURE_RECOVERY");
        replaySignal.setReasonCode("REPLAY_NOT_REQUIRED");
        replaySignal.setMessage("Replay is not required for accepted Motion event");

        if (motionEvent != null) {
            replaySignal.setMotionEventId(motionEvent.getEventId());
            replaySignal.setEventType(motionEvent.getEventType());
            replaySignal.setReplayFromTime(motionEvent.getOriginTime());
            replaySignal.setReplayToTime(motionEvent.getOriginTime());
            replaySignal.setAsOfTime(motionEvent.getOriginTime());
            replaySignal.setMotionEventJson(motionEvent.toJson());
            replaySignal.setMetadataJson(motionEvent.getMetadataJson());
        }

        return replaySignal;
    }
}
