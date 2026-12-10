package ai.braineous.motion.api;

import ai.braineous.motion.perception.cognition.AnalysisStore;
import ai.braineous.motion.perception.model.Observation;
import ai.braineous.motion.perception.model.SystemAnalysis;
import ai.braineous.rag.prompt.models.cgo.graph.GraphSnapshot;
import ai.braineous.rag.prompt.observe.Console;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import io.braineous.dd.llm.core.model.LLMDDBaseModel;
import io.braineous.dd.llm.core.model.Why;
import io.braineous.dd.llm.pg.model.PolicyGateResult;
import io.braineous.dd.llm.pg.model.TxStepResult;
import io.braineous.dd.llm.transaction.model.TxExecutionResult;
import io.braineous.motion.core.model.MotionBaseModel;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.bson.Document;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@QuarkusTest
public class SystemIntelligenceObservationIT {

    private static final String DB_NAME = "motion";
    private static final String COLLECTION_NAME = "analysis_store";
    private static final String OBSERVABILITY_COLLECTION_NAME = "analysis_observability";

    @Inject
    AnalysisStore analysisStore;

    @Inject
    MongoClient mongoClient;

    @ConfigProperty(name = "quarkus.mongodb.connection-string")
    String connectionString;

    private String successAnalysisId;
    private SystemAnalysis successAnalysis;
    private TxExecutionResult successResult;
    private String failureAnalysisId;
    private SystemAnalysis failureAnalysis;
    private TxExecutionResult failureResult;

    @Test
    public void test_1() {
        MongoCollection<Document> collection = mongoClient
                .getDatabase(DB_NAME)
                .getCollection(COLLECTION_NAME);
        long count = collection.countDocuments();
        Console.log("analysis_store.db", DB_NAME);
        Console.log("analysis_store.collection", COLLECTION_NAME);
        Console.log("analysis_store.count", String.valueOf(count));

        if (count == 0L) {
            Console.log("analysis_store.evidence", "none");
        } else {
            int index = 0;
            MongoCursor<Document> cursor = collection.find().iterator();
            try {
                while (cursor.hasNext()) {
                    Document document = cursor.next();
                    index = index + 1;
                    String analysisId = document.getString("analysisId");
                    Console.log("record.source", COLLECTION_NAME);
                    Console.log("record.index", String.valueOf(index));
                    Console.log("record.analysisId", text(analysisId));
                    if (analysisId == null || analysisId.trim().isEmpty()) {
                        Console.log("analysis_store.get", "skipped; analysisId missing");
                        continue;
                    }

                    SystemAnalysis stored = analysisStore.get(analysisId);
                    if (stored == null) {
                        Console.log("analysis_store.get", "null");
                        continue;
                    }

                    surface(stored);
                }
            } finally {
                cursor.close();
            }
        }

        MongoCollection<Document> observability = mongoClient
                .getDatabase(DB_NAME)
                .getCollection(OBSERVABILITY_COLLECTION_NAME);
        long observabilityCount = observability.countDocuments();
        Console.log("analysis_observability.collection", OBSERVABILITY_COLLECTION_NAME);
        Console.log("analysis_observability.count", String.valueOf(observabilityCount));
        Console.log(
                "analysis_observability.read",
                "documents inserted by AnalysisStore.put; AnalysisStore.get reads analysis_store only");
        if (observabilityCount == 0L) {
            Console.log("analysis_observability.evidence", "none");
        } else {
        int observabilityIndex = 0;
        MongoCursor<Document> observabilityCursor = observability.find().iterator();
        try {
            while (observabilityCursor.hasNext()) {
                Document document = observabilityCursor.next();
                observabilityIndex = observabilityIndex + 1;
                document.remove("_id");
                Console.log("record.source", OBSERVABILITY_COLLECTION_NAME);
                Console.log("record.index", String.valueOf(observabilityIndex));
                Console.log("record.analysisId", text(document.getString("analysisId")));
                try {
                    SystemAnalysis stored = MotionBaseModel.fromJson(
                            document.toJson(),
                            SystemAnalysis.class);
                    if (stored == null) {
                        Console.log("analysis_observability.fromJson", "null");
                        continue;
                    }
                    surface(stored);
                } catch (RuntimeException exception) {
                    Console.log(
                            "analysis_observability.fromJson",
                            exception.getClass().getName() + ": " + exception.getMessage());
                }
            }
        } finally {
            observabilityCursor.close();
        }
        }
        publishSelected();
        observeSystemIntelligence();
    }

    private void observeSystemIntelligence() {
        String factId = "PaymentRequest:PAY-1001";
        List<String> relatedFactIds = new ArrayList<String>();
        relatedFactIds.add("CustomerAccount:CUST-2001");
        relatedFactIds.add("PaymentMethod:PM-3001");
        relatedFactIds.add("RiskProfile:RISK-4001");
        relatedFactIds.add("MerchantPolicy:POL-5001");
        String definition =
                "When the expression is true, the result is success. Otherwise, the result is fail.";

        Console.log("systemIntelligence.factId", factId);
        Console.log("systemIntelligence.relatedFactIds", join(relatedFactIds));
        Console.log("systemIntelligence.definition", definition);

        IntelligenceResult intelligenceResult = new SystemIntelligence(this.connectionString)
                .systemIntelligence(factId, relatedFactIds, definition);
        List<Intelligence> intelligence = intelligenceResult.getIntelligence();
        int count = 0;
        if (intelligence != null) {
            count = intelligence.size();
        }
        Console.log("systemIntelligence.count", String.valueOf(count));
        Console.log("systemIntelligence.intelligenceResult", intelligenceResult.toJson());
        if (count == 0) {
            Console.log(
                    "systemIntelligence.empty",
                    emptyReason(factId, relatedFactIds, definition));
        }
    }

    @Test
    public void test_2() {
        String factId = "PaymentRequest:PAY-1001";
        List<String> relatedFactIds = new ArrayList<String>();
        relatedFactIds.add("CustomerAccount:CUST-2001");
        relatedFactIds.add("PaymentMethod:PM-3001");
        relatedFactIds.add("RiskProfile:RISK-4001");
        relatedFactIds.add("MerchantPolicy:POL-5001");
        String definition =
                "When the expression is true, the result is success. Otherwise, the result is fail.";

        observeOutcome(factId, relatedFactIds, definition, Outcome.ALL);
        observeOutcome(factId, relatedFactIds, definition, Outcome.SUCCESS);
        observeOutcome(factId, relatedFactIds, definition, Outcome.FAIL);
    }

    private void observeOutcome(
            String factId,
            List<String> relatedFactIds,
            String definition,
            Outcome outcome) {
        Console.log("systemIntelligence.outcome", outcome.name());
        Console.log("systemIntelligence.factId", factId);
        Console.log("systemIntelligence.relatedFactIds", join(relatedFactIds));
        Console.log("systemIntelligence.definition", definition);

        IntelligenceResult intelligenceResult = new SystemIntelligence(this.connectionString)
                .systemIntelligence(factId, relatedFactIds, definition, outcome);
        List<Intelligence> intelligence = intelligenceResult.getIntelligence();
        int count = 0;
        if (intelligence != null) {
            count = intelligence.size();
        }
        Console.log("systemIntelligence.count", String.valueOf(count));
        Console.log("systemIntelligence.intelligenceResult", intelligenceResult.toJson());
    }

    @Test
    public void test_3() {
        String factId = "PaymentRequest:PAY-1001";
        List<String> relatedFactIds = new ArrayList<String>();
        relatedFactIds.add("CustomerAccount:CUST-2001");
        relatedFactIds.add("PaymentMethod:PM-3001");
        relatedFactIds.add("RiskProfile:RISK-4001");
        relatedFactIds.add("MerchantPolicy:POL-5001");
        String definition =
                "When the expression is true, the result is success. Otherwise, the result is fail.";

        Instant lower = null;
        Instant upper = null;
        MongoCollection<Document> observability = this.mongoClient
                .getDatabase(DB_NAME)
                .getCollection(OBSERVABILITY_COLLECTION_NAME);
        MongoCursor<Document> cursor = observability.find().iterator();
        try {
            while (cursor.hasNext()) {
                Object value = cursor.next().get("createdAt");
                if (!(value instanceof String)) {
                    continue;
                }
                String createdAt = (String) value;
                Instant parsed;
                try {
                    parsed = Instant.parse(createdAt);
                } catch (DateTimeParseException exception) {
                    Console.log("systemIntelligence.createdAt.unparsed", createdAt);
                    continue;
                }
                if (lower == null || parsed.isBefore(lower)) {
                    lower = parsed;
                }
                if (upper == null || parsed.isAfter(upper)) {
                    upper = parsed;
                }
            }
        } finally {
            cursor.close();
        }

        Console.log("systemIntelligence.persistedFrom", text(lower));
        Console.log("systemIntelligence.persistedTo", text(upper));

        observeWindow(factId, relatedFactIds, definition, null, null);
        observeWindow(factId, relatedFactIds, definition, lower, null);
        observeWindow(factId, relatedFactIds, definition, null, upper);
        observeWindow(factId, relatedFactIds, definition, lower, upper);
    }

    private void observeWindow(
            String factId,
            List<String> relatedFactIds,
            String definition,
            Instant from,
            Instant to) {
        Console.log("systemIntelligence.outcome", Outcome.ALL.name());
        Console.log("systemIntelligence.factId", factId);
        Console.log("systemIntelligence.relatedFactIds", join(relatedFactIds));
        Console.log("systemIntelligence.definition", definition);
        Console.log("systemIntelligence.from", text(from));
        Console.log("systemIntelligence.to", text(to));

        IntelligenceResult intelligenceResult = new SystemIntelligence(this.connectionString)
                .systemIntelligence(factId, relatedFactIds, definition, Outcome.ALL, from, to);
        List<Intelligence> intelligence = intelligenceResult.getIntelligence();
        int count = 0;
        if (intelligence != null) {
            count = intelligence.size();
        }
        Console.log("systemIntelligence.count", String.valueOf(count));
        Console.log("systemIntelligence.intelligenceResult", intelligenceResult.toJson());
    }

    @Test
    public void test_4() {
        String factId = "PaymentRequest:PAY-1001";
        List<String> relatedFactIds = new ArrayList<String>();
        relatedFactIds.add("CustomerAccount:CUST-2001");
        relatedFactIds.add("PaymentMethod:PM-3001");
        relatedFactIds.add("RiskProfile:RISK-4001");
        relatedFactIds.add("MerchantPolicy:POL-5001");
        String definition = "from llm where factId = 'PaymentRequest:PAY-1001'";

        observeOrder(factId, relatedFactIds, definition, Order.NEWEST_FIRST);
        observeOrder(factId, relatedFactIds, definition, Order.OLDEST_FIRST);
    }

    private void observeOrder(
            String factId,
            List<String> relatedFactIds,
            String definition,
            Order order) {
        Console.log("systemIntelligence.order", order.name());
        Console.log("systemIntelligence.outcome", Outcome.ALL.name());
        Console.log("systemIntelligence.factId", factId);
        Console.log("systemIntelligence.relatedFactIds", join(relatedFactIds));
        Console.log("systemIntelligence.definition", definition);
        Console.log("systemIntelligence.from", "null");
        Console.log("systemIntelligence.to", "null");

        IntelligenceResult intelligenceResult = new SystemIntelligence(this.connectionString)
                .systemIntelligence(
                        factId,
                        relatedFactIds,
                        definition,
                        Outcome.ALL,
                        null,
                        null,
                        order);
        List<Intelligence> intelligence = intelligenceResult.getIntelligence();
        int count = 0;
        if (intelligence != null) {
            count = intelligence.size();
        }
        Console.log("systemIntelligence.count", String.valueOf(count));
        int index = 0;
        while (intelligence != null && index < intelligence.size()) {
            Intelligence record = intelligence.get(index);
            Console.log("systemIntelligence.ordered.index", String.valueOf(index));
            Console.log("systemIntelligence.ordered.analysisId", text(record.getAnalysisId()));
            Console.log("systemIntelligence.ordered.createdAt", text(record.getCreatedAt()));
            index = index + 1;
        }
        Console.log("systemIntelligence.intelligenceResult", intelligenceResult.toJson());
    }

    private String emptyReason(
            String factId,
            List<String> relatedFactIds,
            String definition) {
        int examined = 0;
        int anchor = 0;
        int anchorRelated = 0;
        int anchorRelatedSuccess = 0;
        int anchorRelatedSuccessNullQuery = 0;
        int anchorRelatedSuccessDefinitionMiss = 0;
        int definitionPresentNotSuccess = 0;

        MongoCollection<Document> observability = this.mongoClient
                .getDatabase(DB_NAME)
                .getCollection(OBSERVABILITY_COLLECTION_NAME);
        MongoCursor<Document> cursor = observability.find().iterator();
        try {
            while (cursor.hasNext()) {
                Document document = cursor.next();
                document.remove("_id");
                SystemAnalysis stored;
                try {
                    stored = MotionBaseModel.fromJson(document.toJson(), SystemAnalysis.class);
                } catch (RuntimeException exception) {
                    continue;
                }
                if (stored == null) {
                    continue;
                }
                examined = examined + 1;
                boolean anchorMatch = factId.equals(anchorId(stored));
                boolean relatedMatch = containsRelated(stored, relatedFactIds);
                boolean success = approved(stored);
                boolean definitionMatch = containsDefinition(stored.getCognitiveQuery(), definition);
                if (anchorMatch) {
                    anchor = anchor + 1;
                }
                if (anchorMatch && relatedMatch) {
                    anchorRelated = anchorRelated + 1;
                }
                if (anchorMatch && relatedMatch && success) {
                    anchorRelatedSuccess = anchorRelatedSuccess + 1;
                    if (stored.getCognitiveQuery() == null) {
                        anchorRelatedSuccessNullQuery = anchorRelatedSuccessNullQuery + 1;
                    } else if (!definitionMatch) {
                        anchorRelatedSuccessDefinitionMiss = anchorRelatedSuccessDefinitionMiss + 1;
                    }
                }
                if (definitionMatch && !success) {
                    definitionPresentNotSuccess = definitionPresentNotSuccess + 1;
                }
            }
        } finally {
            cursor.close();
        }

        return "examined=" + examined
                + " anchor=" + anchor
                + " anchorAndRelated=" + anchorRelated
                + " anchorRelatedSuccess=" + anchorRelatedSuccess
                + " anchorRelatedSuccessNullQuery=" + anchorRelatedSuccessNullQuery
                + " anchorRelatedSuccessDefinitionMiss=" + anchorRelatedSuccessDefinitionMiss
                + " definitionPresentNotSuccess=" + definitionPresentNotSuccess;
    }

    private String anchorId(SystemAnalysis stored) {
        if (stored.getPerception() == null
                || stored.getPerception().getObservation() == null
                || stored.getPerception().getObservation().getObservable() == null
                || stored.getPerception().getObservation().getObservable().getObservableFactAnchor() == null) {
            return null;
        }
        return stored.getPerception().getObservation().getObservable().getObservableFactAnchor().getId();
    }

    private boolean containsRelated(SystemAnalysis stored, List<String> relatedFactIds) {
        if (relatedFactIds == null || relatedFactIds.isEmpty()) {
            return true;
        }
        if (stored.getPerception() == null
                || stored.getPerception().getObservation() == null
                || stored.getPerception().getObservation().getObservable() == null
                || stored.getPerception().getObservation().getObservable().getObservableFacts() == null) {
            return false;
        }
        List<ai.braineous.rag.prompt.cgo.api.Fact> facts =
                stored.getPerception().getObservation().getObservable().getObservableFacts();
        int index = 0;
        while (index < relatedFactIds.size()) {
            String requestedId = relatedFactIds.get(index);
            int factIndex = 0;
            while (factIndex < facts.size()) {
                ai.braineous.rag.prompt.cgo.api.Fact fact = facts.get(factIndex);
                if (requestedId != null && fact != null && requestedId.equals(fact.getId())) {
                    return true;
                }
                factIndex = factIndex + 1;
            }
            index = index + 1;
        }
        return false;
    }

    private boolean approved(SystemAnalysis stored) {
        String json = stored.getCognitiveResultJson();
        if (json == null || json.trim().isEmpty()) {
            return false;
        }
        try {
            TxExecutionResult result = LLMDDBaseModel.fromJson(json, TxExecutionResult.class);
            return result != null && result.isApproved();
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private boolean containsDefinition(String cognitiveQuery, String definition) {
        if (cognitiveQuery == null || definition == null) {
            return false;
        }
        return cognitiveQuery.toLowerCase(Locale.ROOT).contains(definition.toLowerCase(Locale.ROOT));
    }

    private String join(List<String> values) {
        StringBuilder builder = new StringBuilder();
        int index = 0;
        while (index < values.size()) {
            if (index > 0) {
                builder.append(',');
            }
            builder.append(values.get(index));
            index = index + 1;
        }
        return builder.toString();
    }

    private void surface(SystemAnalysis stored) {
        Console.log("record.createdAt", text(stored.getCreatedAt()));
        observeCognitiveResult(stored);
        Perception perception = synthesize(stored);
        Console.log("perception", perception.toJson());
        Console.log(
                "perception.nullFields",
                nullFields(
                        "observable",
                        perception.getObservable(),
                        "reasoningView",
                        perception.getReasoningView()));
        if (perception.getObservable() != null) {
            Console.log(
                    "observable.nullFields",
                    nullFields(
                            "observableFactAnchor",
                            perception.getObservable().getObservableFactAnchor(),
                            "observableFacts",
                            perception.getObservable().getObservableFacts()));
        }
        if (perception.getReasoningView() != null) {
            Console.log(
                    "reasoningView.nullFields",
                    nullFields(
                            "nodes",
                            perception.getReasoningView().getNodes(),
                            "edges",
                            perception.getReasoningView().getEdges()));
        }
    }

    private void observeCognitiveResult(SystemAnalysis stored) {
        String json = stored.getCognitiveResultJson();
        if (json == null || json.trim().isEmpty()) {
            return;
        }

        TxExecutionResult result;
        try {
            result = LLMDDBaseModel.fromJson(json, TxExecutionResult.class);
        } catch (RuntimeException exception) {
            Console.log(
                    "cognitiveResult.parse",
                    text(stored.getAnalysisId())
                            + " "
                            + exception.getClass().getName()
                            + ": "
                            + exception.getMessage());
            return;
        }
        if (result == null) {
            Console.log("cognitiveResult.parse", text(stored.getAnalysisId()) + " null");
            return;
        }
        if (result.isApproved()) {
            if (this.successResult == null) {
                this.successAnalysisId = stored.getAnalysisId();
                this.successAnalysis = stored;
                this.successResult = result;
            }
            return;
        }
        if (this.failureResult == null) {
            this.failureAnalysisId = stored.getAnalysisId();
            this.failureAnalysis = stored;
            this.failureResult = result;
        }
    }

    private void publishSelected() {
        List<Intelligence> intelligence = new ArrayList<Intelligence>();

        Console.log("cognitiveResult.success.analysisId", text(this.successAnalysisId));
        if (this.successResult == null) {
            Console.log("cognitiveResult.success", "none");
            Console.log("intelligence.success", "none");
        } else {
            publishResult(this.successResult);
            intelligence.add(publishIntelligence(this.successAnalysis, this.successResult));
        }

        Console.log("cognitiveResult.failure.analysisId", text(this.failureAnalysisId));
        if (this.failureResult == null) {
            Console.log("cognitiveResult.failure", "none");
            Console.log("intelligence.failure", "none");
        } else {
            publishResult(this.failureResult);
            intelligence.add(publishIntelligence(this.failureAnalysis, this.failureResult));
        }

        IntelligenceResult intelligenceResult = new IntelligenceResult();
        intelligenceResult.setIntelligence(intelligence);
        Console.log("intelligenceResult", intelligenceResult.toJson());
        Console.log(
                "intelligenceResult.nullFields",
                nullFields("intelligence", intelligenceResult.getIntelligence()));
    }

    private Intelligence publishIntelligence(SystemAnalysis stored, TxExecutionResult result) {
        Intelligence intelligence = synthesizeIntelligence(stored, result);
        Console.log("intelligence", intelligence.toJson());
        Console.log(
                "intelligence.nullFields",
                nullFields(
                        "analysisId",
                        intelligence.getAnalysisId(),
                        "createdAt",
                        intelligence.getCreatedAt(),
                        "perception",
                        intelligence.getPerception(),
                        "cognitiveQuery",
                        intelligence.getCognitiveQuery(),
                        "cognitiveResult",
                        intelligence.getCognitiveResult()));
        return intelligence;
    }

    private Intelligence synthesizeIntelligence(SystemAnalysis stored, TxExecutionResult result) {
        Intelligence intelligence = new Intelligence();
        intelligence.setAnalysisId(stored.getAnalysisId());
        intelligence.setCreatedAt(stored.getCreatedAt());
        intelligence.setPerception(synthesize(stored));
        intelligence.setCognitiveQuery(stored.getCognitiveQuery());
        if (result != null) {
            intelligence.setCognitiveResult(synthesizeCognitiveResult(result));
        }
        return intelligence;
    }

    private void publishResult(TxExecutionResult result) {
        CognitiveResult cognitiveResult = synthesizeCognitiveResult(result);
        Console.log("cognitiveResult", cognitiveResult.toJson());
        Console.log(
                "cognitiveResult.nullFields",
                nullFields(
                        "outcome",
                        cognitiveResult.getOutcome(),
                        "failureReason",
                        cognitiveResult.getFailureReason(),
                        "queryResults",
                        cognitiveResult.getQueryResults()));
    }

    private CognitiveResult synthesizeCognitiveResult(TxExecutionResult result) {
        CognitiveResult cognitiveResult = new CognitiveResult();
        if (result.isApproved()) {
            cognitiveResult.setOutcome("SUCCESS");
        } else {
            cognitiveResult.setOutcome("FAILURE");
        }
        cognitiveResult.setFailureReason(transactionFailureReason(result.getGateResult()));
        cognitiveResult.setQueryResults(copyQueryResults(result.getStepResults()));
        return cognitiveResult;
    }

    private String transactionFailureReason(PolicyGateResult gate) {
        if (gate == null || gate.isOk()) {
            return null;
        }
        return gate.getWhy();
    }

    private List<QueryResult> copyQueryResults(List<TxStepResult> steps) {
        if (steps == null) {
            return null;
        }

        List<QueryResult> queryResults = new ArrayList<QueryResult>();
        int index = 0;
        while (index < steps.size()) {
            TxStepResult step = steps.get(index);
            if (step != null && step.getQueryResult() != null) {
                queryResults.add(copyQueryResult(step));
            }
            index = index + 1;
        }
        return queryResults;
    }

    private QueryResult copyQueryResult(TxStepResult step) {
        io.braineous.dd.llm.query.client.QueryResult source = step.getQueryResult();
        QueryResult queryResult = new QueryResult();
        queryResult.setStepId(step.getId());
        queryResult.setResponse(rawResponse(source.getQueryExecutionJson()));
        queryResult.setOk(source.isOk());
        Why why = source.getWhy();
        if (why != null) {
            queryResult.setFailureReason(why.reason());
            queryResult.setFailureDetails(why.getDetails());
        }
        return queryResult;
    }

    private String rawResponse(JsonObject queryExecutionJson) {
        if (queryExecutionJson == null || !queryExecutionJson.has("rawResponse")) {
            return null;
        }
        JsonElement rawResponse = queryExecutionJson.get("rawResponse");
        if (rawResponse == null || rawResponse.isJsonNull() || !rawResponse.isJsonPrimitive()) {
            return null;
        }
        return rawResponse.getAsString();
    }

    private Perception synthesize(SystemAnalysis stored) {
        Perception perception = new Perception();
        ai.braineous.motion.perception.model.Perception source = stored.getPerception();
        if (source == null) {
            Console.log("record.perception", "null");
            return perception;
        }

        Observation observation = source.getObservation();
        if (observation == null) {
            Console.log("record.observation", "null");
            return perception;
        }

        perception.setObservable(copyObservable(observation.getObservable()));
        perception.setReasoningView(copyReasoningView(observation.getReasoningView()));
        return perception;
    }

    private ReasoningView copyReasoningView(GraphSnapshot source) {
        if (source == null) {
            Console.log("record.reasoningView", "null");
            return null;
        }

        ReasoningView reasoningView = new ReasoningView();
        reasoningView.setNodes(copyNodes(source.nodes()));
        reasoningView.setEdges(copyEdges(source.edges()));
        return reasoningView;
    }

    private Map<String, Fact> copyNodes(
            Map<String, ai.braineous.rag.prompt.cgo.api.Fact> source) {
        if (source == null) {
            return null;
        }

        Map<String, Fact> nodes = new HashMap<String, Fact>();
        for (Map.Entry<String, ai.braineous.rag.prompt.cgo.api.Fact> entry : source.entrySet()) {
            nodes.put(entry.getKey(), copyFact(entry.getValue()));
        }
        return nodes;
    }

    private Map<String, Edge> copyEdges(
            Map<String, ai.braineous.rag.prompt.cgo.api.Edge> source) {
        if (source == null) {
            return null;
        }

        Map<String, Edge> edges = new HashMap<String, Edge>();
        for (Map.Entry<String, ai.braineous.rag.prompt.cgo.api.Edge> entry : source.entrySet()) {
            edges.put(entry.getKey(), copyEdge(entry.getValue()));
        }
        return edges;
    }

    private Edge copyEdge(ai.braineous.rag.prompt.cgo.api.Edge source) {
        if (source == null) {
            return null;
        }

        Edge edge = new Edge();
        edge.setId(source.getId());
        edge.setText(source.getText());
        edge.setAttributes(copyAttributes(source.getAttributes()));
        edge.setMode(source.getMode());
        edge.setFromFactId(source.getFromFactId());
        edge.setToFactId(source.getToFactId());
        edge.setScore(source.getScore());
        if (source.getValidationRule() != null) {
            Console.log(
                    "stored.validationRule",
                    "present on " + text(source.getId()) + "; excluded from public Edge");
        }
        return edge;
    }

    private Observable copyObservable(
            ai.braineous.motion.perception.model.Observable source) {
        if (source == null) {
            Console.log("record.observable", "null");
            return null;
        }

        Observable observable = new Observable();
        observable.setObservableFactAnchor(copyFact(source.getObservableFactAnchor()));
        observable.setObservableFacts(copyFacts(source.getObservableFacts()));
        return observable;
    }

    private List<Fact> copyFacts(List<ai.braineous.rag.prompt.cgo.api.Fact> source) {
        if (source == null) {
            return null;
        }

        List<Fact> facts = new ArrayList<Fact>();
        int index = 0;
        while (index < source.size()) {
            facts.add(copyFact(source.get(index)));
            index = index + 1;
        }
        return facts;
    }

    private Fact copyFact(ai.braineous.rag.prompt.cgo.api.Fact source) {
        if (source == null) {
            return null;
        }

        Fact fact = new Fact();
        fact.setId(source.getId());
        fact.setText(source.getText());
        fact.setAttributes(copyAttributes(source.getAttributes()));
        fact.setMode(source.getMode());
        if (source.getValidationRule() != null) {
            Console.log(
                    "stored.validationRule",
                    "present on " + text(source.getId()) + "; excluded from public Fact");
        }
        return fact;
    }

    private Set<String> copyAttributes(Set<String> source) {
        if (source == null) {
            return null;
        }

        return new HashSet<String>(source);
    }

    private String nullFields(Object... namesAndValues) {
        String missing = "";
        int index = 0;
        while (index < namesAndValues.length) {
            String name = (String) namesAndValues[index];
            Object value = namesAndValues[index + 1];
            if (value == null) {
                if (!missing.isEmpty()) {
                    missing = missing + ",";
                }
                missing = missing + name;
            }
            index = index + 2;
        }
        if (missing.isEmpty()) {
            return "none";
        }
        return missing;
    }

    private String text(Object value) {
        if (value == null) {
            return "null";
        }
        return String.valueOf(value);
    }
}
