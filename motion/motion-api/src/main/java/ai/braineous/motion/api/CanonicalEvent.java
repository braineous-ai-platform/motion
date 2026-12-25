package ai.braineous.motion.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class CanonicalEvent {

    private final String json;
    private final List<CanonicalFact> facts;
    private final List<CanonicalRelationship> relationships;

    CanonicalEvent(
            String json,
            List<CanonicalFact> facts,
            List<CanonicalRelationship> relationships) {
        this.json = json;
        this.facts = Collections.unmodifiableList(new ArrayList<CanonicalFact>(facts));
        this.relationships = Collections.unmodifiableList(
                new ArrayList<CanonicalRelationship>(relationships));
    }

    String getJson() {
        return this.json;
    }

    List<CanonicalFact> getFacts() {
        return this.facts;
    }

    List<CanonicalRelationship> getRelationships() {
        return this.relationships;
    }

    static final class CanonicalFact {
        private final String id;
        private final String dataJson;

        CanonicalFact(String id, String dataJson) {
            this.id = id;
            this.dataJson = dataJson;
        }

        String getId() {
            return this.id;
        }

        String getDataJson() {
            return this.dataJson;
        }
    }

    static final class CanonicalRelationship {
        private final String id;
        private final String fromFactId;
        private final String toFactId;

        CanonicalRelationship(String id, String fromFactId, String toFactId) {
            this.id = id;
            this.fromFactId = fromFactId;
            this.toFactId = toFactId;
        }

        String getId() {
            return this.id;
        }

        String getFromFactId() {
            return this.fromFactId;
        }

        String getToFactId() {
            return this.toFactId;
        }
    }
}
