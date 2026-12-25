package ai.braineous.motion.api;

import io.braineous.motion.core.model.MotionEvent;

import java.util.ArrayList;
import java.util.List;

public class ContinuousIntelligence {

    private final OperationalEventValidator validator = new OperationalEventValidator();
    private final OperationalEventNormalizer normalizer = new OperationalEventNormalizer();
    private final MotionEventPublisher publisher;

    public ContinuousIntelligence() {
        this.publisher = null;
    }

    ContinuousIntelligence(MotionEventPublisher publisher) {
        this.publisher = publisher;
    }

    public IngestionResult ingest(String[] events) {
        if (events == null) {
            throw new SystemException("events is required");
        }

        MotionEventPublisher activePublisher = this.publisher;
        boolean createdPublisher = false;

        try {
            List<IngestionOutcome> outcomes = new ArrayList<IngestionOutcome>();
            int index = 0;
            while (index < events.length) {
                OperationalEvent event;
                try {
                    event = this.validator.validate(events[index]);
                } catch (OperationalEventValidationException exception) {
                    outcomes.add(failure(index, exception.getMessage()));
                    index = index + 1;
                    continue;
                }

                if (activePublisher == null) {
                    activePublisher = new KafkaMotionEventPublisher();
                    createdPublisher = true;
                }

                outcomes.add(this.publishOne(index, event, activePublisher));
                index = index + 1;
            }
            return new IngestionResult(outcomes);
        } finally {
            if (createdPublisher && activePublisher != null) {
                activePublisher.close();
            }
        }
    }

    private IngestionOutcome publishOne(
            int index,
            OperationalEvent event,
            MotionEventPublisher activePublisher) {
        try {
            MotionEvent motionEvent = this.normalizer.normalize(event);
            activePublisher.publish(motionEvent.getEventId(), motionEvent.toJson());
            return new IngestionOutcome(index, true, null);
        } catch (SystemException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SystemException("ingestion system failure", exception);
        }
    }

    private IngestionOutcome failure(int index, String reason) {
        return new IngestionOutcome(index, false, reason);
    }
}
