package ai.braineous.motion.api;

import ai.braineous.rag.prompt.cgo.api.Edge;
import ai.braineous.rag.prompt.cgo.api.Fact;
import ai.braineous.rag.prompt.cgo.api.FactExtractor;
import ai.braineous.rag.prompt.cgo.api.Relationship;
import ai.braineous.rag.prompt.cgo.api.RelationshipProvider;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CanonicalEventTranslator {

    private CanonicalEvent currentEvent;

    void setCurrentEvent(CanonicalEvent currentEvent) {
        this.currentEvent = currentEvent;
    }

    FactExtractor factExtractor() {
        return new FactExtractor() {
            @Override
            public List<Fact> extract(String jsonArray) {
                JsonArray elements = JsonParser.parseString(jsonArray).getAsJsonArray();
                if (elements.isEmpty()) {
                    return new ArrayList<Fact>();
                }

                CanonicalEvent event = currentEvent;
                if (event == null) {
                    throw new IllegalStateException("canonical event is required");
                }

                List<Fact> facts = new ArrayList<Fact>();
                int factIndex = 0;
                while (factIndex < event.getFacts().size()) {
                    CanonicalEvent.CanonicalFact canonicalFact = event.getFacts().get(factIndex);
                    Fact fact = new Fact(canonicalFact.getId(), canonicalFact.getDataJson());
                    fact.setMode("atomic");
                    facts.add(fact);
                    factIndex = factIndex + 1;
                }
                return facts;
            }
        };
    }

    RelationshipProvider relationshipProvider() {
        return new RelationshipProvider() {
            @Override
            public List<Relationship> provideRelationships(List<Fact> facts) {
                List<Relationship> relationships = new ArrayList<Relationship>();
                CanonicalEvent event = currentEvent;
                if (event == null || facts == null) {
                    return relationships;
                }

                Map<String, Fact> factsById = new HashMap<String, Fact>();
                int factIndex = 0;
                while (factIndex < facts.size()) {
                    Fact fact = facts.get(factIndex);
                    if (fact != null && fact.getId() != null) {
                        factsById.put(fact.getId(), fact);
                    }
                    factIndex = factIndex + 1;
                }

                int relationshipIndex = 0;
                while (relationshipIndex < event.getRelationships().size()) {
                    CanonicalEvent.CanonicalRelationship canonicalRelationship =
                            event.getRelationships().get(relationshipIndex);
                    Fact from = factsById.get(canonicalRelationship.getFromFactId());
                    Fact to = factsById.get(canonicalRelationship.getToFactId());
                    if (from == null || to == null) {
                        relationshipIndex = relationshipIndex + 1;
                        continue;
                    }

                    Edge edge = new Edge();
                    edge.setId(canonicalRelationship.getId());
                    edge.setFromFactId(canonicalRelationship.getFromFactId());
                    edge.setToFactId(canonicalRelationship.getToFactId());
                    edge.setMode("relational");

                    Fact fromRef = new Fact(from.getId(), from.getText());
                    fromRef.setMode("atomic");
                    Fact toRef = new Fact(to.getId(), to.getText());
                    toRef.setMode("atomic");

                    relationships.add(new Relationship(fromRef, toRef, edge));
                    relationshipIndex = relationshipIndex + 1;
                }

                return relationships;
            }
        };
    }
}
