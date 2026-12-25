package ai.braineous.motion.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class IngestionResult {

    private final List<IngestionOutcome> outcomes;

    public IngestionResult(List<IngestionOutcome> outcomes) {
        if (outcomes == null) {
            this.outcomes = Collections.emptyList();
        } else {
            this.outcomes = Collections.unmodifiableList(new ArrayList<IngestionOutcome>(outcomes));
        }
    }

    public List<IngestionOutcome> getOutcomes() {
        return this.outcomes;
    }
}
