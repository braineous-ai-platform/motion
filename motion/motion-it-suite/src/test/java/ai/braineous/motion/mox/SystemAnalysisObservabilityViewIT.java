package ai.braineous.motion.mox;

import ai.braineous.motion.ingestion.sinkprocessor.model.OperationalView;
import ai.braineous.motion.perception.cognition.AnalysisStore;
import ai.braineous.motion.perception.model.Observable;
import ai.braineous.motion.perception.model.Observation;
import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemAnalysis;
import ai.braineous.rag.prompt.cgo.api.Edge;
import ai.braineous.rag.prompt.cgo.api.Fact;
import ai.braineous.rag.prompt.models.cgo.graph.GraphSnapshot;
import ai.braineous.rag.prompt.observe.Console;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;

@QuarkusTest
@TestProfile(SystemAnalysisObservabilityViewIT.Profile.class)
public class SystemAnalysisObservabilityViewIT {

    public static class Profile implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            Map<String, String> overrides = new HashMap<String, String>();
            overrides.put("mp.messaging.incoming.mutation-event-in.enabled", "false");
            return overrides;
        }
    }

    private static final Gson GSON = new Gson();
    private static final String CREATED_AT = "2026-11-29T18:15:00Z";
    private static final String COGNITIVE_QUERY =
            "select from llm where factId = 'PaymentRequest:PAY-1001'";
    private static final String COGNITIVE_RESULT_JSON =
            "{\"commitOrder\":[\"risk_v1\",\"pay_v1\"],"
                    + "\"gateResult\":{\"ok\":true,\"why\":\"approved\",\"commitId\":null},"
                    + "\"stepResults\":["
                    + "{\"id\":\"risk_v1\",\"queryResult\":{\"ok\":true,\"why\":\"approved\"}},"
                    + "{\"id\":\"pay_v1\",\"queryResult\":{\"ok\":true,\"why\":\"approved\"}}"
                    + "]}";

    @Inject
    AnalysisStore analysisStore;

    @Inject
    MongoClient mongoClient;

    private String accessToken;

    private String csrfToken;

    private String sessionCookie;

    @Test
    public void test_1() {
        String analysisId = "analysis-observability-it-" + UUID.randomUUID();
        MongoCollection<Document> observations = observations();

        try {
            Console.log("SystemAnalysisObservabilityViewIT.analysisId", analysisId);
            this.analysisStore.put(this.analysis(analysisId));
            Assertions.assertNotNull(
                    observations.find(eq("analysisId", analysisId)).first(),
                    "persisted analysis event " + analysisId);

        Console.log(
                "SystemAnalysisObservabilityViewIT.test_1.resource",
                SystemAnalysisObservabilityView.QUERYSET_RESOURCE);
        Console.log(
                "SystemAnalysisObservabilityViewIT.queryset",
                SystemAnalysisObservabilityView.queryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.metrics.queryset",
                SystemAnalysisObservabilityView.metricsQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.overview.queryset",
                SystemAnalysisObservabilityView.overviewQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.edges.queryset",
                SystemAnalysisObservabilityView.edgesQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.stepEdges.queryset",
                SystemAnalysisObservabilityView.stepEdgesQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.query.queryset",
                SystemAnalysisObservabilityView.queryQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.steps.queryset",
                SystemAnalysisObservabilityView.stepsQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.facts.queryset",
                SystemAnalysisObservabilityView.factsQueryset());
        Console.log(
                "SystemAnalysisObservabilityViewIT.view.source",
                SystemAnalysisObservabilityView.SOURCE_DATABASE
                        + "."
                        + SystemAnalysisObservabilityView.SOURCE_COLLECTION);
        Console.log("SystemAnalysisObservabilityViewIT.mongo", SystemAnalysisObservability.MONGO_URI);
        Console.log(
                "SystemAnalysisObservabilityViewIT.superset",
                SystemAnalysisObservability.SUPERSET_URL);
        Console.log(
                "SystemAnalysisObservabilityViewIT.dashboard.url",
                SystemAnalysisObservability.dashboardUrl());

        SourceRecords source = this.readSource();
        Console.log(
                "SystemAnalysisObservabilityViewIT.mongo.total",
                String.valueOf(source.total));
        Console.log(
                "SystemAnalysisObservabilityViewIT.mongo.distinct",
                String.valueOf(source.analysisIds.size()));
        Assertions.assertTrue(source.total > 0, "motion.analysis_observability has no records");

        Assertions.assertTrue(this.login(), "POST /api/v1/security/login");
        Assertions.assertTrue(this.loadCsrf(), "GET /api/v1/security/csrf_token/");

        this.verifyDatabase();
        this.verifyDataset(
                SystemAnalysisObservability.EVIDENCE_DATASET_ID,
                SystemAnalysisObservabilityView.NAME,
                SystemAnalysisObservabilityView.queryset());
        this.verifyDataset(
                SystemAnalysisObservability.METRICS_DATASET_ID,
                SystemAnalysisObservabilityView.METRICS_NAME,
                SystemAnalysisObservabilityView.metricsQueryset());
        this.verifyDataset(
                SystemAnalysisObservability.OVERVIEW_DATASET_ID,
                SystemAnalysisObservabilityView.OVERVIEW_NAME,
                SystemAnalysisObservabilityView.overviewQueryset());
        this.verifyDataset(
                SystemAnalysisObservability.EDGES_DATASET_ID,
                SystemAnalysisObservabilityView.EDGES_NAME,
                SystemAnalysisObservabilityView.edgesQueryset());
        this.verifyDataset(
                SystemAnalysisObservability.STEP_EDGES_DATASET_ID,
                SystemAnalysisObservabilityView.STEP_EDGES_NAME,
                SystemAnalysisObservabilityView.stepEdgesQueryset());
        this.verifyDataset(
                SystemAnalysisObservability.QUERY_DATASET_ID,
                SystemAnalysisObservabilityView.QUERY_NAME,
                SystemAnalysisObservabilityView.queryQueryset());
        this.verifyDataset(
                SystemAnalysisObservability.STEPS_DATASET_ID,
                SystemAnalysisObservabilityView.STEPS_NAME,
                SystemAnalysisObservabilityView.stepsQueryset());
        this.verifyDataset(
                SystemAnalysisObservability.FACTS_DATASET_ID,
                SystemAnalysisObservabilityView.FACTS_NAME,
                SystemAnalysisObservabilityView.factsQueryset());

        JsonArray data = this.executeSql(SystemAnalysisObservabilityView.queryset(), "evidence");
        Assertions.assertEquals(source.total, (long) data.size(), "evidence queryset row count");
        SourceRecords queryset = this.readEvidence(data);
        Console.log(
                "SystemAnalysisObservabilityViewIT.queryset.total",
                String.valueOf(queryset.total));
        Console.log(
                "SystemAnalysisObservabilityViewIT.queryset.distinct",
                String.valueOf(queryset.analysisIds.size()));
        Assertions.assertEquals(source.analysisIds.size(), queryset.analysisIds.size(), "distinct analysisId");
        Assertions.assertEquals(source.byId.size(), queryset.byId.size(), "evidence key cardinality");
        for (Map.Entry<String, JsonObject> entry : source.byId.entrySet()) {
            Assertions.assertEquals(
                    this.stripNulls(entry.getValue()),
                    this.stripNulls(queryset.byId.get(entry.getKey())),
                    "queryset missing or mismatched source record " + entry.getKey());
        }
        for (Map.Entry<String, JsonObject> entry : queryset.byId.entrySet()) {
            Assertions.assertTrue(
                    source.byId.containsKey(entry.getKey()),
                    "queryset extra record " + entry.getKey());
        }

        JsonArray metrics = this.executeSql(
                SystemAnalysisObservabilityView.metricsQueryset(),
                "metrics");
        Assertions.assertEquals(1, metrics.size(), "metrics queryset one row");
        JsonObject metricRow = metrics.get(0).getAsJsonObject();
        Assertions.assertEquals(
                source.total,
                metricRow.get(SystemAnalysisObservability.METRIC_OBSERVATION_COUNT).getAsLong(),
                "metrics observation_count");
        Assertions.assertEquals(
                (long) source.analysisIds.size(),
                metricRow.get(SystemAnalysisObservability.METRIC_DISTINCT_ANALYSIS_COUNT).getAsLong(),
                "metrics distinct_analysis_count");

        JsonArray overview = this.executeSql(
                SystemAnalysisObservabilityView.overviewQueryset(),
                "overview");
        Assertions.assertEquals(source.total, (long) overview.size(), "overview queryset row count");
        this.assertOverviewEquality(source, overview);

        this.verifyChart(
                SystemAnalysisObservability.PERCEPTION_GRAPH_CHART_ID,
                SystemAnalysisObservability.PERCEPTION_GRAPH_CHART_NAME,
                SystemAnalysisObservability.VIZ_GRAPH);
        this.verifyChart(
                SystemAnalysisObservability.EXECUTION_GRAPH_CHART_ID,
                SystemAnalysisObservability.EXECUTION_GRAPH_CHART_NAME,
                SystemAnalysisObservability.VIZ_GRAPH);
        this.verifyTableChart(
                SystemAnalysisObservability.COGNITIVE_QUERY_CHART_ID,
                SystemAnalysisObservability.COGNITIVE_QUERY_CHART_NAME,
                new String[] {
                    SystemAnalysisObservability.FIELD_ID,
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                    SystemAnalysisObservability.FIELD_COGNITIVE_QUERY
                },
                new String[] {SystemAnalysisObservability.FIELD_COGNITIVE_QUERY});
        this.verifyTableChart(
                SystemAnalysisObservability.STEP_RESULTS_CHART_ID,
                SystemAnalysisObservability.STEP_RESULTS_CHART_NAME,
                new String[] {
                    SystemAnalysisObservability.FIELD_ID,
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                    SystemAnalysisObservability.FIELD_STEP_ID,
                    SystemAnalysisObservability.FIELD_OK,
                    SystemAnalysisObservability.FIELD_WHY
                },
                new String[] {SystemAnalysisObservability.FIELD_WHY});
        this.verifyTableChart(
                SystemAnalysisObservability.OBSERVED_FACTS_CHART_ID,
                SystemAnalysisObservability.OBSERVED_FACTS_CHART_NAME,
                new String[] {
                    SystemAnalysisObservability.FIELD_ID,
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                    SystemAnalysisObservability.FIELD_STEP_ID,
                    SystemAnalysisObservability.FIELD_MODE,
                    SystemAnalysisObservability.FIELD_TEXT
                },
                new String[] {SystemAnalysisObservability.FIELD_TEXT});
        this.verifyTableChart(
                SystemAnalysisObservability.COMPLETE_EVIDENCE_CHART_ID,
                SystemAnalysisObservability.COMPLETE_EVIDENCE_CHART_NAME,
                new String[] {
                    SystemAnalysisObservability.FIELD_ID,
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                    SystemAnalysisObservability.FIELD_CREATED_AT,
                    SystemAnalysisObservability.FIELD_PERCEPTION,
                    SystemAnalysisObservability.FIELD_COGNITIVE_QUERY,
                    SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON
                },
                new String[] {
                    SystemAnalysisObservability.FIELD_PERCEPTION,
                    SystemAnalysisObservability.FIELD_COGNITIVE_QUERY,
                    SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON
                });

        JsonArray queryRows = this.executeChart(SystemAnalysisObservability.COGNITIVE_QUERY_CHART_ID);
        Assertions.assertEquals(source.total, (long) queryRows.size(), "cognitive query row count");
        this.assertColumnEquality(
                source,
                queryRows,
                new String[] {
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                    SystemAnalysisObservability.FIELD_COGNITIVE_QUERY
                });

        JsonArray evidenceRows = this.executeChart(
                SystemAnalysisObservability.COMPLETE_EVIDENCE_CHART_ID);
        Assertions.assertEquals(source.total, (long) evidenceRows.size(), "complete evidence row count");
        this.assertColumnEquality(
                source,
                evidenceRows,
                new String[] {
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                    SystemAnalysisObservability.FIELD_CREATED_AT,
                    SystemAnalysisObservability.FIELD_PERCEPTION,
                    SystemAnalysisObservability.FIELD_COGNITIVE_QUERY,
                    SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON
                });

        JsonArray perceptionGraph = this.executeChart(
                SystemAnalysisObservability.PERCEPTION_GRAPH_CHART_ID);
        Map<String, Integer> expectedEdges = this.perceptionEdgePairs(source);
        Console.log(
                "SystemAnalysisObservabilityViewIT.expected.perception.edges",
                String.valueOf(expectedEdges.size()));
        Console.log(
                "SystemAnalysisObservabilityViewIT.actual.perception.edges",
                String.valueOf(perceptionGraph.size()));
        Assertions.assertEquals(
                expectedEdges.size(),
                perceptionGraph.size(),
                "unfiltered perception graph overlays unique source edge pairs");
        this.assertPerceptionGraph(expectedEdges, perceptionGraph);

        JsonArray executionGraph = this.executeChart(
                SystemAnalysisObservability.EXECUTION_GRAPH_CHART_ID);
        Assertions.assertTrue(executionGraph.size() > 0, "cognitive execution graph has commitOrder pairs");

        JsonArray factRows = this.executeChart(SystemAnalysisObservability.OBSERVED_FACTS_CHART_ID);
        Assertions.assertEquals(source.total * 5, (long) factRows.size(), "observed facts 5 per observation");

        JsonArray stepRows = this.executeChart(SystemAnalysisObservability.STEP_RESULTS_CHART_ID);
        int expectedStepRows = this.expectedStepRowCount(source);
        Console.log(
                "SystemAnalysisObservabilityViewIT.expected.step.rows",
                String.valueOf(expectedStepRows));
        Console.log(
                "SystemAnalysisObservabilityViewIT.actual.step.rows",
                String.valueOf(stepRows.size()));
        Assertions.assertEquals(
                expectedStepRows,
                stepRows.size(),
                "step results preserve null observations");
        this.assertStepNulls(source, stepRows);

        String sampleId = source.byId.keySet().iterator().next();
        this.assertScopedToObservation(sampleId);

        this.verifyDashboard();
        Console.log(
                "SystemAnalysisObservabilityViewIT.browser.url",
                SystemAnalysisObservability.dashboardUrl());
        } finally {
            observations.deleteMany(eq("analysisId", analysisId));
            this.analysisStore.remove(analysisId);
        }
    }

    private SystemAnalysis analysis(String analysisId) {
        Fact pay = new Fact(
                "PaymentRequest:PAY-1001",
                "{\"id\":\"PaymentRequest:PAY-1001\"}");
        Fact customer = new Fact(
                "CustomerAccount:CUST-2001",
                "{\"id\":\"CustomerAccount:CUST-2001\"}");
        Fact method = new Fact(
                "PaymentMethod:PM-3001",
                "{\"id\":\"PaymentMethod:PM-3001\"}");
        Fact risk = new Fact(
                "RiskProfile:RISK-4001",
                "{\"id\":\"RiskProfile:RISK-4001\"}");
        Fact policy = new Fact(
                "MerchantPolicy:POL-5001",
                "{\"id\":\"MerchantPolicy:POL-5001\"}");

        List<Fact> facts = new ArrayList<Fact>();
        facts.add(pay);
        facts.add(customer);
        facts.add(method);
        facts.add(risk);
        facts.add(policy);

        Observable observable = new Observable();
        observable.setObservableFactAnchor(pay);
        observable.setObservableFacts(facts);

        OperationalView operationalView = new OperationalView();
        operationalView.setViewId("ov-analysis-observability-it");
        operationalView.setObservedView(facts);

        Map<String, Fact> nodes = new HashMap<String, Fact>();
        nodes.put(pay.getId(), pay);
        nodes.put(customer.getId(), customer);
        nodes.put(method.getId(), method);
        nodes.put(risk.getId(), risk);
        nodes.put(policy.getId(), policy);

        Map<String, Edge> edges = new HashMap<String, Edge>();
        this.putDirectedEdge(edges, pay, customer, "E:PAY-1001->CUST-2001");
        this.putDirectedEdge(edges, pay, method, "E:PAY-1001->PM-3001");
        this.putDirectedEdge(edges, pay, risk, "E:PAY-1001->RISK-4001");
        this.putDirectedEdge(edges, pay, policy, "E:PAY-1001->POL-5001");

        GraphSnapshot reasoningView = new GraphSnapshot(nodes, edges);

        Observation observation = new Observation();
        observation.setObservable(observable);
        observation.setOperationalView(operationalView);
        observation.setReasoningView(reasoningView);

        Perception perception = new Perception();
        perception.setObservation(observation);

        SystemAnalysis analysis = new SystemAnalysis();
        analysis.setAnalysisId(analysisId);
        analysis.setCreatedAt(CREATED_AT);
        analysis.setCognitiveQuery(COGNITIVE_QUERY);
        analysis.setCognitiveResultJson(COGNITIVE_RESULT_JSON);
        analysis.setPerception(perception);
        return analysis;
    }

    private void putDirectedEdge(
            Map<String, Edge> edges,
            Fact from,
            Fact to,
            String edgeId) {
        Edge edge = new Edge();
        edge.setId(edgeId);
        edge.setFromFactId(from.getId());
        edge.setToFactId(to.getId());
        edge.setMode("relational");
        edge.setScore(1.0);
        edges.put(edgeId, edge);
    }

    private MongoCollection<Document> observations() {
        return this.mongoClient
                .getDatabase(SystemAnalysisObservabilityView.SOURCE_DATABASE)
                .getCollection(SystemAnalysisObservabilityView.SOURCE_COLLECTION);
    }

    private SourceRecords readSource() {
        SourceRecords records = new SourceRecords();
        MongoClient client = MongoClients.create(SystemAnalysisObservability.MONGO_URI);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(SystemAnalysisObservabilityView.SOURCE_DATABASE)
                    .getCollection(SystemAnalysisObservabilityView.SOURCE_COLLECTION);
            MongoCursor<Document> cursor = collection.find().iterator();
            while (cursor.hasNext()) {
                Document document = cursor.next();
                this.addRecord(
                        records,
                        this.mongoId(document.get(SystemAnalysisObservability.FIELD_ID)),
                        document.get(SystemAnalysisObservability.FIELD_PERCEPTION),
                        document.get(SystemAnalysisObservability.FIELD_ANALYSIS_ID),
                        document.get(SystemAnalysisObservability.FIELD_CREATED_AT),
                        document.get(SystemAnalysisObservability.FIELD_COGNITIVE_QUERY),
                        document.get(SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON));
            }
            return records;
        } finally {
            client.close();
        }
    }

    private JsonArray executeSql(String sql, String label) {
        HttpResponse response = this.request(
                "POST",
                "/api/v1/sqllab/execute/",
                this.sqlLabBody(sql).toString(),
                true);
        this.logResponse("sqllab." + label, response.status);
        Assertions.assertEquals(200, response.status, "SQL Lab " + label);
        JsonObject json = this.parseObject(response.body);
        Assertions.assertNotNull(json, "SQL Lab " + label + " body");
        Assertions.assertEquals("success", this.readString(json, "status"), "SQL Lab " + label + " status");
        JsonArray data = json.getAsJsonArray("data");
        Assertions.assertNotNull(data, "SQL Lab " + label + " data");
        Console.log(
                "SystemAnalysisObservabilityViewIT.sqllab." + label + ".rows",
                String.valueOf(data.size()));
        return data;
    }

    private SourceRecords readEvidence(JsonArray data) {
        SourceRecords records = new SourceRecords();
        int i = 0;
        while (i < data.size()) {
            JsonObject row = data.get(i).getAsJsonObject();
            Assertions.assertTrue(row.has(SystemAnalysisObservability.FIELD_ID), SystemAnalysisObservability.FIELD_ID);
            Assertions.assertTrue(
                    row.has(SystemAnalysisObservability.FIELD_PERCEPTION),
                    SystemAnalysisObservability.FIELD_PERCEPTION);
            Assertions.assertTrue(
                    row.has(SystemAnalysisObservability.FIELD_ANALYSIS_ID),
                    SystemAnalysisObservability.FIELD_ANALYSIS_ID);
            Assertions.assertTrue(
                    row.has(SystemAnalysisObservability.FIELD_CREATED_AT),
                    SystemAnalysisObservability.FIELD_CREATED_AT);
            Assertions.assertTrue(
                    row.has(SystemAnalysisObservability.FIELD_COGNITIVE_QUERY),
                    SystemAnalysisObservability.FIELD_COGNITIVE_QUERY);
            Assertions.assertTrue(
                    row.has(SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON),
                    SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON);
            this.addRecord(
                    records,
                    this.readId(row.get(SystemAnalysisObservability.FIELD_ID)),
                    this.nested(row.get(SystemAnalysisObservability.FIELD_PERCEPTION)),
                    this.scalar(row.get(SystemAnalysisObservability.FIELD_ANALYSIS_ID)),
                    this.scalar(row.get(SystemAnalysisObservability.FIELD_CREATED_AT)),
                    this.scalar(row.get(SystemAnalysisObservability.FIELD_COGNITIVE_QUERY)),
                    this.nested(row.get(SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON)));
            i = i + 1;
        }
        return records;
    }

    private void addRecord(
            SourceRecords records,
            String id,
            Object perception,
            Object analysisId,
            Object createdAt,
            Object cognitiveQuery,
            Object cognitiveResultJson) {
        Assertions.assertNotNull(id, SystemAnalysisObservability.FIELD_ID);
        Assertions.assertFalse(id.isEmpty(), "_id empty");
        Assertions.assertNotNull(analysisId, SystemAnalysisObservability.FIELD_ANALYSIS_ID);

        records.total = records.total + 1;
        records.analysisIds.add(String.valueOf(analysisId));

        JsonObject snapshot = new JsonObject();
        snapshot.add(SystemAnalysisObservability.FIELD_PERCEPTION, this.toJson(perception));
        snapshot.add(
                SystemAnalysisObservability.FIELD_ANALYSIS_ID,
                this.toJson(analysisId));
        snapshot.add(SystemAnalysisObservability.FIELD_CREATED_AT, this.toJson(createdAt));
        snapshot.add(
                SystemAnalysisObservability.FIELD_COGNITIVE_QUERY,
                this.toJson(cognitiveQuery));
        snapshot.add(
                SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON,
                this.toJson(cognitiveResultJson));
        snapshot.add(
                SystemAnalysisObservability.FIELD_OBSERVABLE_FACT_ANCHOR,
                this.factAnchor(snapshot.get(SystemAnalysisObservability.FIELD_PERCEPTION)));
        records.byId.put(id, snapshot);
    }

    private void verifyDatabase() {
        HttpResponse response = this.request(
                "GET",
                "/api/v1/database/" + SystemAnalysisObservability.DATABASE_ID,
                null,
                true);
        this.logResponse("database.get", response.status);
        Assertions.assertEquals(200, response.status, "GET /api/v1/database/4");
        JsonObject result = this.parseObject(response.body).getAsJsonObject("result");
        Assertions.assertEquals(
                SystemAnalysisObservability.DATABASE_NAME,
                this.readString(result, "database_name"),
                "database 4 name");
        Assertions.assertEquals("mongodb", this.readString(result, "backend"), "database 4 backend");
    }

    private void verifyDataset(int datasetId, String tableName, String sql) {
        HttpResponse response = this.request(
                "GET",
                "/api/v1/dataset/" + datasetId,
                null,
                true);
        this.logResponse("dataset.get." + datasetId, response.status);
        Assertions.assertEquals(200, response.status, "GET /api/v1/dataset/" + datasetId);
        JsonObject result = this.parseObject(response.body).getAsJsonObject("result");
        Assertions.assertEquals(tableName, this.readString(result, "table_name"), "dataset table_name");
        String stored = result.get("sql") == null || result.get("sql").isJsonNull()
                ? ""
                : result.get("sql").getAsString().trim();
        Console.log("SystemAnalysisObservabilityViewIT.dataset." + datasetId + ".sql", stored);
        Assertions.assertEquals(sql, stored, "dataset " + datasetId + " queryset");
    }

    private void verifyChart(int chartId, String name, String viz) {
        HttpResponse response = this.request(
                "GET",
                "/api/v1/chart/" + chartId,
                null,
                true);
        this.logResponse("chart.get." + chartId, response.status);
        Assertions.assertEquals(200, response.status, "GET /api/v1/chart/" + chartId);
        JsonObject result = this.parseObject(response.body).getAsJsonObject("result");
        Assertions.assertEquals(name, this.readString(result, "slice_name"), "chart name");
        Assertions.assertEquals(viz, this.readString(result, "viz_type"), "chart viz");
    }

    private void verifyTableChart(int chartId, String name, String[] columns, String[] truncated) {
        HttpResponse response = this.request("GET", "/api/v1/chart/" + chartId, null, true);
        this.logResponse("chart.get." + chartId, response.status);
        Assertions.assertEquals(200, response.status, "GET table " + name);
        JsonObject result = this.parseObject(response.body).getAsJsonObject("result");
        Assertions.assertEquals(name, this.readString(result, "slice_name"), "table name " + name);
        Assertions.assertEquals(
                SystemAnalysisObservability.VIZ_TABLE,
                this.readString(result, "viz_type"),
                "table viz " + name);
        String params = this.readString(result, "params");
        Assertions.assertTrue(
                params.indexOf("\"query_mode\":\"raw\"") >= 0
                        || params.indexOf("\"query_mode\": \"raw\"") >= 0,
                "raw query mode " + name);
        Assertions.assertTrue(
                params.indexOf("\"page_length\": 10") >= 0
                        || params.indexOf("\"page_length\":10") >= 0,
                "page_length 10 " + name);
        Assertions.assertTrue(
                params.indexOf("\"include_search\": true") >= 0
                        || params.indexOf("\"include_search\":true") >= 0,
                "include_search " + name);
        int i = 0;
        while (i < columns.length) {
            Assertions.assertTrue(
                    params.indexOf("\"" + columns[i] + "\"") >= 0,
                    "column " + columns[i] + " on " + name);
            i = i + 1;
        }
        Assertions.assertTrue(
                params.indexOf("\"truncateLongCells\":true") >= 0
                        || params.indexOf("\"truncateLongCells\": true") >= 0,
                "native truncateLongCells " + name);
        i = 0;
        while (i < truncated.length) {
            Assertions.assertTrue(
                    params.indexOf("\"" + truncated[i] + "\"") >= 0,
                    "truncated column " + truncated[i] + " on " + name);
            i = i + 1;
        }
        Assertions.assertTrue(
                params.indexOf("\"customColumnName\"") >= 0,
                "display headings " + name);
    }

    private long readBigNumber(int chartId, String field) {
        JsonArray data = this.executeChart(chartId);
        Assertions.assertEquals(1, data.size(), "big number one row");
        JsonObject row = data.get(0).getAsJsonObject();
        Assertions.assertTrue(row.has(field), field);
        return row.get(field).getAsLong();
    }

    private void assertOverviewEquality(SourceRecords source, JsonArray rows) {
        int i = 0;
        Set<String> seen = new HashSet<String>();
        while (i < rows.size()) {
            JsonObject row = rows.get(i).getAsJsonObject();
            String id = this.readId(row.get(SystemAnalysisObservability.FIELD_ID));
            Assertions.assertTrue(source.byId.containsKey(id), "overview extra record " + id);
            seen.add(id);
            JsonObject expected = source.byId.get(id);
            Assertions.assertEquals(
                    this.stripNulls(expected.get(SystemAnalysisObservability.FIELD_ANALYSIS_ID)),
                    this.stripNulls(this.nested(row.get(SystemAnalysisObservability.FIELD_ANALYSIS_ID))),
                    "overview analysisId " + id);
            Assertions.assertEquals(
                    this.stripNulls(expected.get(SystemAnalysisObservability.FIELD_CREATED_AT)),
                    this.stripNulls(this.nested(row.get(SystemAnalysisObservability.FIELD_CREATED_AT))),
                    "overview createdAt " + id);
            Assertions.assertEquals(
                    this.stripNulls(
                            expected.get(SystemAnalysisObservability.FIELD_OBSERVABLE_FACT_ANCHOR)),
                    this.stripNulls(
                            this.nested(
                                    row.get(SystemAnalysisObservability.FIELD_OBSERVABLE_FACT_ANCHOR))),
                    "overview observableFactAnchor " + id);
            i = i + 1;
        }
        Assertions.assertEquals(source.byId.size(), seen.size(), "overview key cardinality");
    }

    private void assertColumnEquality(SourceRecords source, JsonArray rows, String[] fields) {
        int i = 0;
        Set<String> seen = new HashSet<String>();
        while (i < rows.size()) {
            JsonObject row = rows.get(i).getAsJsonObject();
            String id = this.readId(row.get(SystemAnalysisObservability.FIELD_ID));
            Assertions.assertTrue(source.byId.containsKey(id), "table extra record " + id);
            seen.add(id);
            JsonObject expected = source.byId.get(id);
            int f = 0;
            while (f < fields.length) {
                Assertions.assertEquals(
                        this.stripNulls(expected.get(fields[f])),
                        this.stripNulls(this.nested(row.get(fields[f]))),
                        "table " + fields[f] + " " + id);
                f = f + 1;
            }
            i = i + 1;
        }
        Assertions.assertEquals(source.byId.size(), seen.size(), "table key cardinality");
    }

    private JsonElement factAnchor(JsonElement perception) {
        if (perception == null || !perception.isJsonObject()) {
            return JsonNull.INSTANCE;
        }
        JsonElement observation = perception.getAsJsonObject().get("observation");
        if (observation == null || !observation.isJsonObject()) {
            return JsonNull.INSTANCE;
        }
        JsonElement observable = observation.getAsJsonObject().get("observable");
        if (observable == null || !observable.isJsonObject()) {
            return JsonNull.INSTANCE;
        }
        JsonElement anchor = observable.getAsJsonObject().get(
                SystemAnalysisObservability.FIELD_OBSERVABLE_FACT_ANCHOR);
        if (anchor == null) {
            return JsonNull.INSTANCE;
        }
        return anchor;
    }

    private JsonArray executeChart(int chartId) {
        HttpResponse chart = this.request("GET", "/api/v1/chart/" + chartId, null, true);
        JsonObject chartJson = this.parseObject(chart.body).getAsJsonObject("result");
        String queryContext = this.readString(chartJson, "query_context");
        Assertions.assertTrue(queryContext.length() > 0, "chart " + chartId + " query_context");
        HttpResponse response = this.request(
                "POST",
                "/api/v1/chart/data?slice_id=" + chartId,
                queryContext,
                true);
        this.logResponse("chart.data." + chartId, response.status);
        Assertions.assertEquals(200, response.status, "POST /api/v1/chart/data " + chartId);
        JsonObject json = this.parseObject(response.body);
        JsonArray result = json.getAsJsonArray("result");
        Assertions.assertTrue(result.size() > 0, "chart " + chartId + " result");
        JsonObject first = result.get(0).getAsJsonObject();
        Console.log(
                "SystemAnalysisObservabilityViewIT.chart." + chartId + ".sql",
                this.readString(first, "query"));
        JsonArray data = first.getAsJsonArray("data");
        Assertions.assertNotNull(data, "chart " + chartId + " data");
        return data;
    }

    private void verifyDashboard() {
        HttpResponse response = this.request(
                "GET",
                "/api/v1/dashboard/" + SystemAnalysisObservability.DASHBOARD_ID,
                null,
                true);
        this.logResponse("dashboard.get", response.status);
        Assertions.assertEquals(200, response.status, "GET /api/v1/dashboard/7");
        JsonObject result = this.parseObject(response.body).getAsJsonObject("result");
        Assertions.assertEquals(
                SystemAnalysisObservability.DASHBOARD_TITLE,
                this.readString(result, "dashboard_title"),
                "dashboard 7 title");
        Assertions.assertTrue(
                result.get("published") != null && result.get("published").getAsBoolean(),
                "dashboard 7 published");
        String position = this.readString(result, "position_json");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 19") >= 0 || position.indexOf("\"chartId\":19") >= 0,
                "dashboard hosts Perception graph");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 20") >= 0 || position.indexOf("\"chartId\":20") >= 0,
                "dashboard hosts Cognitive Commit Order graph");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 21") >= 0 || position.indexOf("\"chartId\":21") >= 0,
                "dashboard hosts Cognitive query");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 22") >= 0 || position.indexOf("\"chartId\":22") >= 0,
                "dashboard hosts Actual Step Results");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 23") >= 0 || position.indexOf("\"chartId\":23") >= 0,
                "dashboard hosts Observed facts");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 24") >= 0 || position.indexOf("\"chartId\":24") >= 0,
                "dashboard hosts Complete evidence");
        Assertions.assertTrue(
                position.indexOf("\"chartId\": 14") < 0 && position.indexOf("\"chartId\":14") < 0,
                "count tiles removed");
        String css = this.readString(result, "css");
        Assertions.assertTrue(
                css.indexOf(".dashboard-header .header-controls") >= 0,
                "dashboard header controls hidden");
        Assertions.assertTrue(
                css.indexOf("#slice_21-controls") < 0
                        && css.indexOf("#slice_22-controls") < 0
                        && css.indexOf("#slice_23-controls") < 0
                        && css.indexOf("#slice_24-controls") < 0,
                "table export controls visible");
        String metadata = this.readString(result, "json_metadata");
        Assertions.assertTrue(
                metadata.indexOf("\"cross_filters_enabled\": true") >= 0
                        || metadata.indexOf("\"cross_filters_enabled\":true") >= 0,
                "cross filters enabled");
        Assertions.assertTrue(
                metadata.indexOf(SystemAnalysisObservability.NATIVE_FILTER_ID) >= 0,
                "native Perception filter");
        Assertions.assertTrue(
                metadata.indexOf("\"filterType\": \"filter_select\"") >= 0
                        || metadata.indexOf("\"filterType\":\"filter_select\"") >= 0,
                "filter_select on _id");
        Assertions.assertTrue(
                metadata.indexOf("\"multiSelect\": false") >= 0
                        || metadata.indexOf("\"multiSelect\":false") >= 0,
                "single-selection Perception filter");
        Console.log(
                "SystemAnalysisObservabilityViewIT.dashboard.api.url",
                this.readString(result, "url"));
    }

    private Map<String, Integer> perceptionEdgePairs(SourceRecords source) {
        Map<String, Integer> pairs = new HashMap<String, Integer>();
        for (Map.Entry<String, JsonObject> entry : source.byId.entrySet()) {
            JsonElement edges = this.reasoningViewEdges(
                    entry.getValue().get(SystemAnalysisObservability.FIELD_PERCEPTION));
            if (edges == null || edges.isJsonNull() || !edges.isJsonObject()) {
                continue;
            }
            for (Map.Entry<String, JsonElement> edgeEntry : edges.getAsJsonObject().entrySet()) {
                JsonElement value = edgeEntry.getValue();
                if (value == null || !value.isJsonObject()) {
                    continue;
                }
                JsonObject edge = value.getAsJsonObject();
                String from = this.readId(edge.get(SystemAnalysisObservability.FIELD_FROM_FACT_ID));
                String to = this.readId(edge.get(SystemAnalysisObservability.FIELD_TO_FACT_ID));
                String key = this.edgePairKey(from, to);
                Integer count = pairs.get(key);
                if (count == null) {
                    pairs.put(key, Integer.valueOf(1));
                } else {
                    pairs.put(key, Integer.valueOf(count.intValue() + 1));
                }
            }
        }
        return pairs;
    }

    private JsonElement reasoningViewEdges(JsonElement perception) {
        JsonElement parsed = this.nested(perception);
        if (parsed == null || parsed.isJsonNull() || !parsed.isJsonObject()) {
            return JsonNull.INSTANCE;
        }
        JsonElement observation = parsed.getAsJsonObject().get("observation");
        if (observation == null || !observation.isJsonObject()) {
            return JsonNull.INSTANCE;
        }
        JsonElement reasoningView = observation.getAsJsonObject().get("reasoningView");
        if (reasoningView == null || !reasoningView.isJsonObject()) {
            return JsonNull.INSTANCE;
        }
        JsonElement edges = reasoningView.getAsJsonObject().get("edges");
        if (edges == null) {
            return JsonNull.INSTANCE;
        }
        return this.nested(edges);
    }

    private String edgePairKey(String fromFactId, String toFactId) {
        return fromFactId + "\t" + toFactId;
    }

    private void assertPerceptionGraph(Map<String, Integer> expected, JsonArray rows) {
        Set<String> seen = new HashSet<String>();
        int i = 0;
        while (i < rows.size()) {
            JsonObject row = rows.get(i).getAsJsonObject();
            String from = this.readId(row.get(SystemAnalysisObservability.FIELD_FROM_FACT_ID));
            String to = this.readId(row.get(SystemAnalysisObservability.FIELD_TO_FACT_ID));
            String key = this.edgePairKey(from, to);
            Assertions.assertTrue(
                    expected.containsKey(key),
                    "chart extra edge pair " + from + " -> " + to);
            seen.add(key);
            JsonElement countElement = row.get("count");
            Assertions.assertNotNull(countElement, "chart count " + from + " -> " + to);
            Assertions.assertEquals(
                    expected.get(key).intValue(),
                    countElement.getAsInt(),
                    "instance count " + from + " -> " + to);
            i = i + 1;
        }
        for (Map.Entry<String, Integer> entry : expected.entrySet()) {
            Assertions.assertTrue(
                    seen.contains(entry.getKey()),
                    "chart missing source edge pair " + entry.getKey().replace("\t", " -> "));
        }
        Assertions.assertEquals(
                expected.size(),
                seen.size(),
                "unfiltered perception graph edge-pair identities");
    }

    private int expectedStepRowCount(SourceRecords source) {
        int total = 0;
        for (Map.Entry<String, JsonObject> entry : source.byId.entrySet()) {
            total = total + this.stepRowCount(entry.getValue());
        }
        return total;
    }

    private int stepRowCount(JsonObject snapshot) {
        JsonElement parsed = this.nested(
                snapshot.get(SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON));
        if (parsed == null || parsed.isJsonNull() || !parsed.isJsonObject()) {
            return 1;
        }
        JsonElement steps = parsed.getAsJsonObject().get("stepResults");
        if (steps == null || steps.isJsonNull() || !steps.isJsonArray()) {
            return 1;
        }
        int n = steps.getAsJsonArray().size();
        if (n == 0) {
            return 1;
        }
        return n;
    }

    private void assertStepNulls(SourceRecords source, JsonArray rows) {
        int i = 0;
        Set<String> seen = new HashSet<String>();
        while (i < rows.size()) {
            JsonObject row = rows.get(i).getAsJsonObject();
            String id = this.readId(row.get(SystemAnalysisObservability.FIELD_ID));
            Assertions.assertTrue(source.byId.containsKey(id), "step extra record " + id);
            seen.add(id);
            JsonElement result = source.byId.get(id).get(
                    SystemAnalysisObservability.FIELD_COGNITIVE_RESULT_JSON);
            boolean hasResult = result != null && !result.isJsonNull()
                    && !(result.isJsonPrimitive() && result.getAsString().trim().isEmpty());
            if (!hasResult) {
                Assertions.assertTrue(
                        this.isNullish(row.get(SystemAnalysisObservability.FIELD_OK)),
                        "null observation keeps null ok " + id);
                Assertions.assertTrue(
                        this.isNullish(row.get(SystemAnalysisObservability.FIELD_STEP_ID)),
                        "null observation keeps null step id " + id);
            }
            i = i + 1;
        }
        Assertions.assertEquals(source.byId.size(), seen.size(), "step results cover every observation");
    }

    private boolean isNullish(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return true;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String text = element.getAsString();
            return "null".equals(text) || "None".equals(text) || text.trim().isEmpty();
        }
        return false;
    }

    private void assertScopedToObservation(String observationId) {
        JsonObject filter = new JsonObject();
        filter.addProperty("col", SystemAnalysisObservability.FIELD_ID);
        filter.addProperty("op", "IN");
        JsonArray val = new JsonArray();
        val.add(observationId);
        filter.add("val", val);
        int[] tableCharts = new int[] {
            SystemAnalysisObservability.COGNITIVE_QUERY_CHART_ID,
            SystemAnalysisObservability.STEP_RESULTS_CHART_ID,
            SystemAnalysisObservability.OBSERVED_FACTS_CHART_ID,
            SystemAnalysisObservability.COMPLETE_EVIDENCE_CHART_ID
        };
        int t = 0;
        while (t < tableCharts.length) {
            JsonArray rows = this.executeChartFiltered(tableCharts[t], filter);
            Assertions.assertTrue(rows.size() > 0, "filtered chart " + tableCharts[t] + " has rows");
            int i = 0;
            while (i < rows.size()) {
                JsonObject row = rows.get(i).getAsJsonObject();
                Assertions.assertEquals(
                        observationId,
                        this.readId(row.get(SystemAnalysisObservability.FIELD_ID)),
                        "chart " + tableCharts[t] + " scoped to " + observationId);
                i = i + 1;
            }
            t = t + 1;
        }
        this.executeChartFiltered(SystemAnalysisObservability.PERCEPTION_GRAPH_CHART_ID, filter);
        this.executeChartFiltered(SystemAnalysisObservability.EXECUTION_GRAPH_CHART_ID, filter);
    }

    private JsonArray executeChartFiltered(int chartId, JsonObject filter) {
        HttpResponse chart = this.request("GET", "/api/v1/chart/" + chartId, null, true);
        JsonObject chartJson = this.parseObject(chart.body).getAsJsonObject("result");
        JsonObject queryContext = this.parseObject(this.readString(chartJson, "query_context"));
        JsonArray queries = queryContext.getAsJsonArray("queries");
        JsonObject firstQuery = queries.get(0).getAsJsonObject();
        JsonArray filters = new JsonArray();
        filters.add(filter);
        firstQuery.add("filters", filters);
        queryContext.addProperty("force", Boolean.TRUE);
        HttpResponse response = this.request(
                "POST",
                "/api/v1/chart/data?slice_id=" + chartId,
                queryContext.toString(),
                true);
        this.logResponse("chart.data.filtered." + chartId, response.status);
        Assertions.assertEquals(200, response.status, "filtered chart " + chartId);
        JsonObject json = this.parseObject(response.body);
        JsonArray result = json.getAsJsonArray("result");
        JsonObject first = result.get(0).getAsJsonObject();
        Assertions.assertEquals("success", this.readString(first, "status"), "filtered status " + chartId);
        JsonArray applied = first.getAsJsonArray("applied_filters");
        Assertions.assertNotNull(applied, "applied_filters " + chartId);
        Assertions.assertTrue(applied.size() > 0, "native _id filter applied to " + chartId);
        JsonArray rejected = first.getAsJsonArray("rejected_filters");
        Assertions.assertTrue(
                rejected == null || rejected.size() == 0,
                "no rejected _id filter on " + chartId);
        return first.getAsJsonArray("data");
    }

    private JsonElement stripNulls(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return JsonNull.INSTANCE;
        }
        if (element.isJsonObject()) {
            JsonObject stripped = new JsonObject();
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                JsonElement value = this.stripNulls(entry.getValue());
                if (!value.isJsonNull()) {
                    stripped.add(entry.getKey(), value);
                }
            }
            return stripped;
        }
        if (element.isJsonArray()) {
            JsonArray stripped = new JsonArray();
            JsonArray array = element.getAsJsonArray();
            int i = 0;
            while (i < array.size()) {
                stripped.add(this.stripNulls(array.get(i)));
                i = i + 1;
            }
            return stripped;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String text = element.getAsString();
            if ("None".equals(text) || "null".equals(text)) {
                return JsonNull.INSTANCE;
            }
        }
        return element;
    }

    private JsonElement toJson(Object value) {
        if (value == null) {
            return JsonNull.INSTANCE;
        }
        if (value instanceof JsonElement) {
            return this.nested((JsonElement) value);
        }
        if (value instanceof String) {
            return this.parseFlexible((String) value);
        }
        if (value instanceof Document) {
            return JsonParser.parseString(((Document) value).toJson());
        }
        return JsonParser.parseString(GSON.toJson(value));
    }

    private JsonElement nested(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return JsonNull.INSTANCE;
        }
        if (element.isJsonObject() || element.isJsonArray()) {
            return element;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String text = element.getAsString();
            if ("None".equals(text) || "null".equals(text)) {
                return JsonNull.INSTANCE;
            }
            return this.parseFlexible(text);
        }
        return element;
    }

    private Object scalar(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element.isJsonPrimitive()) {
            if (element.getAsJsonPrimitive().isString()) {
                String text = element.getAsString();
                if ("null".equals(text) || "None".equals(text)) {
                    return null;
                }
                return text;
            }
            return element.toString();
        }
        return element.toString();
    }

    private JsonElement parseFlexible(String text) {
        if (text == null) {
            return JsonNull.INSTANCE;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty() || "null".equals(trimmed) || "None".equals(trimmed)) {
            return JsonNull.INSTANCE;
        }
        try {
            return JsonParser.parseString(trimmed);
        } catch (RuntimeException ignored) {
            // SQL Lab may serialize nested Mongo documents as Python dict repr
        }
        try {
            return JsonParser.parseString(this.pythonReprToJson(trimmed));
        } catch (RuntimeException ignored) {
            return new JsonPrimitive(trimmed);
        }
    }

    private String pythonReprToJson(String text) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char current = text.charAt(i);
            if (current == '\'') {
                int j = i + 1;
                StringBuilder inner = new StringBuilder();
                while (j < text.length() && text.charAt(j) != '\'') {
                    inner.append(text.charAt(j));
                    j = j + 1;
                }
                out.append(GSON.toJson(inner.toString()));
                if (j < text.length()) {
                    i = j + 1;
                } else {
                    i = text.length();
                }
                continue;
            }
            if (this.matchToken(text, i, "None")) {
                out.append("null");
                i = i + 4;
                continue;
            }
            if (this.matchToken(text, i, "True")) {
                out.append("true");
                i = i + 4;
                continue;
            }
            if (this.matchToken(text, i, "False")) {
                out.append("false");
                i = i + 5;
                continue;
            }
            out.append(current);
            i = i + 1;
        }
        return out.toString();
    }

    private boolean matchToken(String text, int index, String token) {
        if (index + token.length() > text.length()) {
            return false;
        }
        if (!text.regionMatches(index, token, 0, token.length())) {
            return false;
        }
        int after = index + token.length();
        if (after < text.length()) {
            char next = text.charAt(after);
            if (Character.isLetterOrDigit(next) || next == '_') {
                return false;
            }
        }
        return true;
    }

    private String mongoId(Object id) {
        if (id instanceof ObjectId) {
            return ((ObjectId) id).toHexString();
        }
        return String.valueOf(id);
    }

    private String readId(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return "";
        }
        if (element.isJsonPrimitive()) {
            return element.getAsString();
        }
        return element.toString();
    }

    private JsonObject sqlLabBody(String sql) {
        JsonObject body = new JsonObject();
        body.addProperty("database_id", Integer.valueOf(SystemAnalysisObservability.DATABASE_ID));
        body.addProperty("schema", "");
        body.addProperty("sql", sql);
        body.addProperty("runAsync", Boolean.FALSE);
        return body;
    }

    private boolean login() {
        JsonObject body = new JsonObject();
        body.addProperty("username", "admin");
        body.addProperty("password", "admin");
        body.addProperty("provider", "db");
        body.addProperty("refresh", Boolean.TRUE);
        HttpResponse response = this.request(
                "POST",
                "/api/v1/security/login",
                body.toString(),
                false);
        this.logResponse("security.login", response.status);
        if (response.status != 200) {
            return false;
        }
        JsonObject json = this.parseObject(response.body);
        if (json == null || json.get("access_token") == null || json.get("access_token").isJsonNull()) {
            return false;
        }
        this.accessToken = json.get("access_token").getAsString();
        return true;
    }

    private boolean loadCsrf() {
        HttpResponse response = this.request("GET", "/api/v1/security/csrf_token/", null, true);
        this.logResponse("security.csrf_token", response.status);
        if (response.status != 200) {
            return false;
        }
        JsonObject json = this.parseObject(response.body);
        if (json == null || json.get("result") == null || json.get("result").isJsonNull()) {
            return false;
        }
        this.csrfToken = json.get("result").getAsString();
        return true;
    }

    private String readString(JsonObject object, String field) {
        if (object.get(field) == null || object.get(field).isJsonNull()) {
            return "";
        }
        if (object.get(field).isJsonPrimitive()) {
            return object.get(field).getAsString();
        }
        return object.get(field).toString();
    }

    private JsonObject parseObject(String body) {
        if (body == null) {
            return null;
        }
        JsonElement element = JsonParser.parseString(body);
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        return element.getAsJsonObject();
    }

    private void logResponse(String label, int status) {
        Console.log("SystemAnalysisObservabilityViewIT." + label + ".status", String.valueOf(status));
    }

    private HttpResponse request(String method, String path, String jsonBody, boolean authed) {
        HttpResponse result = new HttpResponse();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(SystemAnalysisObservability.SUPERSET_URL + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(120000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Referer", SystemAnalysisObservability.SUPERSET_URL + "/");
            if (authed && this.accessToken != null) {
                connection.setRequestProperty("Authorization", "Bearer " + this.accessToken);
            }
            if (authed && this.csrfToken != null) {
                connection.setRequestProperty("X-CSRFToken", this.csrfToken);
            }
            if (this.sessionCookie != null) {
                connection.setRequestProperty("Cookie", this.sessionCookie);
            }
            if (jsonBody != null) {
                byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Content-Length", String.valueOf(bytes.length));
                OutputStream output = connection.getOutputStream();
                output.write(bytes);
                output.flush();
                output.close();
            }
            result.status = connection.getResponseCode();
            String setCookie = connection.getHeaderField("Set-Cookie");
            if (setCookie != null) {
                int cut = setCookie.indexOf(';');
                if (cut > 0) {
                    this.sessionCookie = setCookie.substring(0, cut);
                } else {
                    this.sessionCookie = setCookie;
                }
            }
            InputStream stream;
            if (result.status >= 400) {
                stream = connection.getErrorStream();
            } else {
                stream = connection.getInputStream();
            }
            result.body = this.readStream(stream);
        } catch (Exception exception) {
            result.status = -1;
            result.body = String.valueOf(exception);
            Console.log(
                    "SystemAnalysisObservabilityViewIT.request.exception",
                    String.valueOf(exception));
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return result;
    }

    private String readStream(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int n = stream.read(chunk);
        while (n >= 0) {
            buffer.write(chunk, 0, n);
            n = stream.read(chunk);
        }
        stream.close();
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private static class SourceRecords {
        private long total;
        private Set<String> analysisIds = new HashSet<String>();
        private Map<String, JsonObject> byId = new HashMap<String, JsonObject>();
    }

    private static class HttpResponse {
        private int status;
        private String body;
    }
}
