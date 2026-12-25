package ai.braineous.motion.api;

import ai.braineous.rag.prompt.cgo.api.GraphView;
import ai.braineous.rag.prompt.cgo.api.LLMContext;
import ai.braineous.rag.prompt.models.cgo.graph.GraphBuilder;
import ai.braineous.rag.prompt.models.cgo.graph.GraphSnapshot;
import ai.braineous.rag.prompt.services.cgo.causal.CausalLLMBridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ContinuousIngestion {

    private static final String CONTEXT_TYPE = "continuous_ingestion";

    private final CanonicalEventValidator validator = new CanonicalEventValidator();

    public ContinuousIngestion() {
    }

    public IngestionResult ingest(String[] events) {
        if (events == null) {
            throw new SystemException("events is required");
        }

        List<IngestionOutcome> outcomes = new ArrayList<IngestionOutcome>();
        int index = 0;
        while (index < events.length) {
            outcomes.add(this.ingestOne(index, events[index]));
            index = index + 1;
        }
        return new IngestionResult(outcomes);
    }

    private IngestionOutcome ingestOne(int index, String eventJson) {
        CanonicalEvent event;
        try {
            event = this.validator.validate(eventJson);
        } catch (CanonicalEventValidationException exception) {
            return failure(index, exception.getMessage());
        }

        try {
            this.persist(event);
            String verificationFailure = this.verifyPersisted(event);
            if (verificationFailure != null) {
                return failure(index, verificationFailure);
            }
            return new IngestionOutcome(index, true, null);
        } catch (SystemException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SystemException("ingestion system failure", exception);
        }
    }

    private void persist(CanonicalEvent event) {
        CanonicalEventTranslator translator = new CanonicalEventTranslator();
        translator.setCurrentEvent(event);

        LLMContext context = new LLMContext();
        context.build(
                CONTEXT_TYPE,
                "[" + event.getJson() + "]",
                translator.factExtractor(),
                translator.relationshipProvider(),
                null);

        GraphView graphView = new CausalLLMBridge().submit(context);
        if (graphView == null) {
            throw new SystemException("ingestion system failure");
        }
    }

    private String verifyPersisted(CanonicalEvent event) {
        GraphSnapshot snapshot = GraphBuilder.getInstance().snapshot();
        if (snapshot == null || snapshot.nodes() == null || snapshot.edges() == null) {
            throw new SystemException("ingestion system failure");
        }

        Map<String, ?> nodes = snapshot.nodes();
        int factIndex = 0;
        while (factIndex < event.getFacts().size()) {
            String factId = event.getFacts().get(factIndex).getId();
            if (!nodes.containsKey(factId)) {
                return "fact persistence failed: " + factId;
            }
            factIndex = factIndex + 1;
        }

        int relationshipIndex = 0;
        while (relationshipIndex < event.getRelationships().size()) {
            CanonicalEvent.CanonicalRelationship relationship =
                    event.getRelationships().get(relationshipIndex);
            Object edgeObject = snapshot.edges().get(relationship.getId());
            if (!(edgeObject instanceof ai.braineous.rag.prompt.cgo.api.Edge)) {
                return "relationship binding failed: " + relationship.getId();
            }

            ai.braineous.rag.prompt.cgo.api.Edge edge =
                    (ai.braineous.rag.prompt.cgo.api.Edge) edgeObject;
            if (!relationship.getFromFactId().equals(edge.getFromFactId())
                    || !relationship.getToFactId().equals(edge.getToFactId())) {
                return "relationship binding failed: " + relationship.getId();
            }
            relationshipIndex = relationshipIndex + 1;
        }

        return null;
    }

    private IngestionOutcome failure(int index, String reason) {
        return new IngestionOutcome(index, false, reason);
    }
}
