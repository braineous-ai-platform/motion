package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DeveloperApi {

    private static final String DATABASE_NAME = "motion";
    private static final String COLLECTION_NAME = "analysis_observability";

    private final String connectionString;

    public DeveloperApi(String connectionString) {
        if (connectionString == null || connectionString.trim().isEmpty()) {
            throw new IllegalArgumentException("connectionString is required");
        }
        this.connectionString = connectionString;
    }

    public IntelligenceResult systemIntelligence(
            String factId,
            List<String> relatedFactIds,
            String definition) {
        IntelligenceResult intelligenceResult = new IntelligenceResult();
        if (factId == null || factId.trim().isEmpty() || definition == null || definition.trim().isEmpty()) {
            intelligenceResult.setIntelligence(new ArrayList<Intelligence>());
            return intelligenceResult;
        }

        List<Intelligence> matched = new ArrayList<Intelligence>();
        MongoClient client = MongoClients.create(this.connectionString);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(DATABASE_NAME)
                    .getCollection(COLLECTION_NAME);
            MongoCursor<Document> cursor = collection.find().iterator();
            try {
                while (cursor.hasNext()) {
                    Intelligence intelligence = synthesize(cursor.next());
                    if (matches(intelligence, factId, relatedFactIds, definition)) {
                        matched.add(intelligence);
                    }
                }
            } finally {
                cursor.close();
            }
        } finally {
            client.close();
        }

        Collections.sort(matched, newestToOldest());
        intelligenceResult.setIntelligence(matched);
        return intelligenceResult;
    }

    private Intelligence synthesize(Document document) {
        JsonObject root = JsonParser.parseString(document.toJson()).getAsJsonObject();
        Intelligence intelligence = new Intelligence();
        intelligence.setAnalysisId(text(root, "analysisId"));
        intelligence.setCreatedAt(text(root, "createdAt"));
        intelligence.setPerception(synthesizePerception(object(root, "perception")));
        intelligence.setCognitiveQuery(text(root, "cognitiveQuery"));
        intelligence.setCognitiveResult(synthesizeCognitiveResult(root.get("cognitiveResultJson")));
        return intelligence;
    }

    private Perception synthesizePerception(JsonObject perception) {
        Perception synthesized = new Perception();
        if (perception == null) {
            return synthesized;
        }
        JsonObject observation = object(perception, "observation");
        if (observation == null) {
            return synthesized;
        }
        synthesized.setObservable(synthesizeObservable(object(observation, "observable")));
        synthesized.setReasoningView(synthesizeReasoningView(object(observation, "reasoningView")));
        return synthesized;
    }

    private Observable synthesizeObservable(JsonObject source) {
        if (source == null) {
            return null;
        }
        Observable observable = new Observable();
        observable.setObservableFactAnchor(synthesizeFact(object(source, "observableFactAnchor")));
        observable.setObservableFacts(synthesizeFacts(array(source, "observableFacts")));
        return observable;
    }

    private ReasoningView synthesizeReasoningView(JsonObject source) {
        if (source == null) {
            return null;
        }
        ReasoningView reasoningView = new ReasoningView();
        reasoningView.setNodes(synthesizeNodes(object(source, "nodes")));
        reasoningView.setEdges(synthesizeEdges(object(source, "edges")));
        return reasoningView;
    }

    private Map<String, Fact> synthesizeNodes(JsonObject source) {
        if (source == null) {
            return null;
        }
        Map<String, Fact> nodes = new HashMap<String, Fact>();
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            JsonElement value = entry.getValue();
            if (value == null || value.isJsonNull()) {
                nodes.put(entry.getKey(), null);
            } else if (value.isJsonObject()) {
                nodes.put(entry.getKey(), synthesizeFact(value.getAsJsonObject()));
            }
        }
        return nodes;
    }

    private Map<String, Edge> synthesizeEdges(JsonObject source) {
        if (source == null) {
            return null;
        }
        Map<String, Edge> edges = new HashMap<String, Edge>();
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            JsonElement value = entry.getValue();
            if (value == null || value.isJsonNull()) {
                edges.put(entry.getKey(), null);
            } else if (value.isJsonObject()) {
                edges.put(entry.getKey(), synthesizeEdge(value.getAsJsonObject()));
            }
        }
        return edges;
    }

    private List<Fact> synthesizeFacts(JsonArray source) {
        if (source == null) {
            return null;
        }
        List<Fact> facts = new ArrayList<Fact>();
        int index = 0;
        while (index < source.size()) {
            JsonElement element = source.get(index);
            if (element == null || element.isJsonNull()) {
                facts.add(null);
            } else if (element.isJsonObject()) {
                facts.add(synthesizeFact(element.getAsJsonObject()));
            }
            index = index + 1;
        }
        return facts;
    }

    private Fact synthesizeFact(JsonObject source) {
        if (source == null) {
            return null;
        }
        Fact fact = new Fact();
        fact.setId(text(source, "id"));
        fact.setText(text(source, "text"));
        fact.setAttributes(synthesizeAttributes(source.get("attributes")));
        fact.setMode(text(source, "mode"));
        return fact;
    }

    private Edge synthesizeEdge(JsonObject source) {
        if (source == null) {
            return null;
        }
        Edge edge = new Edge();
        edge.setId(text(source, "id"));
        edge.setText(text(source, "text"));
        edge.setAttributes(synthesizeAttributes(source.get("attributes")));
        edge.setMode(text(source, "mode"));
        edge.setFromFactId(text(source, "fromFactId"));
        edge.setToFactId(text(source, "toFactId"));
        edge.setScore(score(source.get("score")));
        return edge;
    }

    private Set<String> synthesizeAttributes(JsonElement source) {
        if (source == null || source.isJsonNull() || !source.isJsonArray()) {
            return null;
        }
        Set<String> attributes = new HashSet<String>();
        JsonArray values = source.getAsJsonArray();
        int index = 0;
        while (index < values.size()) {
            JsonElement value = values.get(index);
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                attributes.add(value.getAsString());
            }
            index = index + 1;
        }
        return attributes;
    }

    private CognitiveResult synthesizeCognitiveResult(JsonElement source) {
        if (source == null || source.isJsonNull() || !source.isJsonPrimitive()) {
            return null;
        }
        String json = source.getAsString();
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(json);
        } catch (JsonSyntaxException exception) {
            return null;
        }
        if (!parsed.isJsonObject()) {
            return null;
        }
        JsonObject result = parsed.getAsJsonObject();
        JsonObject gate = object(result, "gateResult");
        boolean approved = approved(gate);
        CognitiveResult cognitiveResult = new CognitiveResult();
        if (approved) {
            cognitiveResult.setOutcome("SUCCESS");
        } else {
            cognitiveResult.setOutcome("FAILURE");
        }
        if (gate == null || approved) {
            cognitiveResult.setFailureReason(null);
        } else {
            cognitiveResult.setFailureReason(text(gate, "why"));
        }
        cognitiveResult.setQueryResults(synthesizeQueryResults(array(result, "stepResults")));
        return cognitiveResult;
    }

    private List<QueryResult> synthesizeQueryResults(JsonArray steps) {
        if (steps == null) {
            return null;
        }
        List<QueryResult> queryResults = new ArrayList<QueryResult>();
        int index = 0;
        while (index < steps.size()) {
            JsonElement element = steps.get(index);
            if (element != null && element.isJsonObject()) {
                JsonObject step = element.getAsJsonObject();
                JsonObject queryResult = object(step, "queryResult");
                if (queryResult != null) {
                    queryResults.add(synthesizeQueryResult(step, queryResult));
                }
            }
            index = index + 1;
        }
        return queryResults;
    }

    private QueryResult synthesizeQueryResult(JsonObject step, JsonObject source) {
        QueryResult queryResult = new QueryResult();
        queryResult.setStepId(text(step, "id"));
        queryResult.setResponse(rawResponse(object(source, "queryExecutionJson")));
        queryResult.setOk(bool(source.get("ok")));
        JsonObject why = object(source, "why");
        if (why != null) {
            queryResult.setFailureReason(text(why, "reason"));
            queryResult.setFailureDetails(text(why, "details"));
        }
        return queryResult;
    }

    private String rawResponse(JsonObject queryExecutionJson) {
        if (queryExecutionJson == null) {
            return null;
        }
        return text(queryExecutionJson, "rawResponse");
    }

    boolean matches(
            Intelligence intelligence,
            String factId,
            List<String> relatedFactIds,
            String definition) {
        if (intelligence.getCognitiveResult() == null
                || !"SUCCESS".equals(intelligence.getCognitiveResult().getOutcome())) {
            return false;
        }
        String anchorId = anchorId(intelligence);
        if (anchorId == null || !anchorId.equals(factId)) {
            return false;
        }
        if (!matchesRelated(observableFactIds(intelligence), relatedFactIds)) {
            return false;
        }
        String cognitiveQuery = intelligence.getCognitiveQuery();
        if (cognitiveQuery == null || definition == null) {
            return false;
        }
        return cognitiveQuery.toLowerCase(Locale.ROOT).contains(definition.toLowerCase(Locale.ROOT));
    }

    private String anchorId(Intelligence intelligence) {
        if (intelligence.getPerception() == null
                || intelligence.getPerception().getObservable() == null
                || intelligence.getPerception().getObservable().getObservableFactAnchor() == null) {
            return null;
        }
        return intelligence.getPerception().getObservable().getObservableFactAnchor().getId();
    }

    private List<String> observableFactIds(Intelligence intelligence) {
        if (intelligence.getPerception() == null
                || intelligence.getPerception().getObservable() == null) {
            return null;
        }
        List<Fact> facts = intelligence.getPerception().getObservable().getObservableFacts();
        if (facts == null) {
            return null;
        }
        List<String> ids = new ArrayList<String>();
        int index = 0;
        while (index < facts.size()) {
            Fact fact = facts.get(index);
            if (fact != null && fact.getId() != null) {
                ids.add(fact.getId());
            }
            index = index + 1;
        }
        return ids;
    }

    private boolean matchesRelated(List<String> stored, List<String> requested) {
        if (requested == null || requested.isEmpty()) {
            return true;
        }
        if (stored == null || stored.isEmpty()) {
            return false;
        }
        int index = 0;
        while (index < requested.size()) {
            String requestedId = requested.get(index);
            if (requestedId != null && stored.contains(requestedId)) {
                return true;
            }
            index = index + 1;
        }
        return false;
    }

    Comparator<Intelligence> newestToOldest() {
        return new Comparator<Intelligence>() {
            @Override
            public int compare(Intelligence left, Intelligence right) {
                String leftCreatedAt = left.getCreatedAt();
                String rightCreatedAt = right.getCreatedAt();
                if (leftCreatedAt == null && rightCreatedAt == null) {
                    return 0;
                }
                if (leftCreatedAt == null) {
                    return 1;
                }
                if (rightCreatedAt == null) {
                    return -1;
                }
                return rightCreatedAt.compareTo(leftCreatedAt);
            }
        };
    }

    private boolean approved(JsonObject gate) {
        if (gate == null || !gate.has("ok") || gate.get("ok").isJsonNull()) {
            return false;
        }
        return bool(gate.get("ok"));
    }

    private boolean bool(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return false;
        }
        if (!element.getAsJsonPrimitive().isBoolean()) {
            return false;
        }
        return element.getAsBoolean();
    }

    private double score(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return 0.0d;
        }
        if (!element.getAsJsonPrimitive().isNumber()) {
            return 0.0d;
        }
        return element.getAsDouble();
    }

    private JsonObject object(JsonObject parent, String name) {
        if (parent == null || !parent.has(name) || parent.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = parent.get(name);
        if (!element.isJsonObject()) {
            return null;
        }
        return element.getAsJsonObject();
    }

    private JsonArray array(JsonObject parent, String name) {
        if (parent == null || !parent.has(name) || parent.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = parent.get(name);
        if (!element.isJsonArray()) {
            return null;
        }
        return element.getAsJsonArray();
    }

    private String text(JsonObject parent, String name) {
        if (parent == null || !parent.has(name) || parent.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = parent.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        return element.getAsString();
    }
}
