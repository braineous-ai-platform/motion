package ai.braineous.motion.mox;

import ai.braineous.motion.perception.cognition.MutationPublisher;
import ai.braineous.motion.perception.model.Observable;
import ai.braineous.motion.perception.model.Observation;
import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemMutation;
import ai.braineous.rag.prompt.cgo.api.Fact;
import ai.braineous.rag.prompt.observe.Console;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.bson.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;

@QuarkusTest
@TestProfile(SystemMutationObservabilityViewIT.Profile.class)
public class SystemMutationObservabilityViewIT {

    public static class Profile implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            Map<String, String> overrides = new HashMap<String, String>();
            overrides.put("mp.messaging.incoming.mutation-event-in.enabled", "false");
            return overrides;
        }
    }

    private static final String CREATED_AT = "2026-12-10T22:16:00Z";
    private static final String DEFINITION =
            "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'";
    private static final String COGNITIVE_QUERY =
            "select from llm where factId = 'PaymentRequest:PAY-1001' "
                    + DEFINITION
                    + "\n"
                    + "select from llm where factId = 'RiskProfile:RISK-4001' "
                    + DEFINITION;

    @Inject
    MutationPublisher mutationPublisher;

    @Inject
    MongoClient mongoClient;

    private String accessToken;

    private String csrfToken;

    private String sessionCookie;

    @Test
    public void test_1() {
        String mutationId = "mutation-observability-it-" + UUID.randomUUID();
        String anchorId = "PaymentRequest:PAY-OBS-" + UUID.randomUUID();

        SystemMutation mutation = new SystemMutation();
        mutation.setPerception(perception(anchorId));
        mutation.setMutationId(mutationId);
        mutation.setCreatedAt(CREATED_AT);
        mutation.setCognitiveQuery(COGNITIVE_QUERY);
        mutation.setCognitiveResultJson(
                "{\"gateResult\":{\"ok\":true,\"why\":\"approved\"}}");

        MongoCollection<Document> observations = observations();

        try {
            Console.log(
                    "SystemMutationObservabilityViewIT.test_1",
                    "live Real-time Mutations against motion.mutation_observability");
            Console.log("SystemMutationObservabilityViewIT.mutationId", mutationId);

            this.mutationPublisher.publish(mutation);
            Document stored = await(observations, mutationId);
            Assertions.assertNotNull(stored, "persisted mutation event " + mutationId);

            Assertions.assertTrue(this.login(), "Superset login");
            Assertions.assertTrue(this.loadCsrf(), "Superset csrf");

            List<PersistedMutation> persisted = this.readPersisted();
            Console.log(
                    "SystemMutationObservabilityViewIT.persisted.count",
                    String.valueOf(persisted.size()));
            Assertions.assertTrue(persisted.size() > 0, "persisted mutation events");

            HttpResponse dataset = this.request(
                    "GET",
                    "/api/v1/dataset/" + SystemMutationObservability.DATASET_ID,
                    null,
                    true);
            this.logResponse("dataset.get", dataset.status);
            Assertions.assertEquals(200, dataset.status, "GET dataset 18");
            JsonObject datasetResult = this.parseObject(dataset.body).getAsJsonObject("result");
            String liveSql = this.readString(datasetResult, "sql").trim();
            Console.log("SystemMutationObservabilityViewIT.dataset.sql", liveSql);
            Assertions.assertEquals(SystemMutationObservabilityView.NAME, this.readString(datasetResult, "table_name"));
            Assertions.assertEquals(SystemMutationObservabilityView.queryset(), liveSql);

            HttpResponse chart = this.request(
                    "GET",
                    "/api/v1/chart/" + SystemMutationObservability.CHART_ID,
                    null,
                    true);
            this.logResponse("chart.get", chart.status);
            Assertions.assertEquals(200, chart.status, "GET chart 31");
            JsonObject chartResult = this.parseObject(chart.body).getAsJsonObject("result");
            Console.log(
                    "SystemMutationObservabilityViewIT.chart.name",
                    this.readString(chartResult, "slice_name"));
            Assertions.assertEquals(SystemMutationObservability.CHART_NAME, this.readString(chartResult, "slice_name"));
            Assertions.assertEquals(SystemMutationObservability.VIZ_TABLE, this.readString(chartResult, "viz_type"));

            JsonArray data = this.executeChart(chartResult);
            Console.log("SystemMutationObservabilityViewIT.chart.rows", String.valueOf(data.size()));
            Assertions.assertEquals(persisted.size(), data.size(), "chart row count");
            this.logChart(data);
            this.assertInstantOrder(data, persisted);

            HttpResponse dashboard = this.request(
                    "GET",
                    "/api/v1/dashboard/" + SystemMutationObservability.DASHBOARD_ID,
                    null,
                    true);
            this.logResponse("dashboard.get", dashboard.status);
            Assertions.assertEquals(200, dashboard.status, "GET dashboard 8");
            JsonObject dashboardResult = this.parseObject(dashboard.body).getAsJsonObject("result");
            this.assertLanding(dashboardResult);
        } finally {
            observations.deleteMany(eq("mutationId", mutationId));
        }
    }

    private Document await(MongoCollection<Document> observations, String mutationId) {
        Document stored = null;
        long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
        while (stored == null && System.nanoTime() < deadline) {
            stored = observations.find(eq("mutationId", mutationId)).first();
            if (stored == null) {
                try {
                    Thread.sleep(200L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return stored;
    }

    private MongoCollection<Document> observations() {
        return this.mongoClient
                .getDatabase(SystemMutationObservabilityView.SOURCE_DATABASE)
                .getCollection(SystemMutationObservabilityView.SOURCE_COLLECTION);
    }

    private Perception perception(String anchorId) {
        Fact anchor = new Fact(anchorId, "{\"id\":\"" + anchorId + "\"}");

        Observable observable = new Observable();
        observable.setObservableFactAnchor(anchor);

        Observation observation = new Observation();
        observation.setObservable(observable);

        Perception perception = new Perception();
        perception.setObservation(observation);
        return perception;
    }

    private JsonArray executeChart(JsonObject chartResult) {
        String queryContext = this.readString(chartResult, "query_context");
        Assertions.assertTrue(queryContext.length() > 0, "chart 31 query_context");
        HttpResponse response = this.request(
                "POST",
                "/api/v1/chart/data?slice_id=" + SystemMutationObservability.CHART_ID,
                queryContext,
                true);
        this.logResponse("chart.data", response.status);
        Assertions.assertEquals(200, response.status, "POST chart 31 data");
        JsonObject json = this.parseObject(response.body);
        JsonArray result = json.getAsJsonArray("result");
        Assertions.assertNotNull(result, "chart result");
        Assertions.assertTrue(result.size() > 0, "chart result rows");
        JsonObject first = result.get(0).getAsJsonObject();
        Assertions.assertEquals("success", this.readString(first, "status"), "chart status");
        JsonArray data = first.getAsJsonArray("data");
        Assertions.assertNotNull(data, "chart data");
        return data;
    }

    private void logChart(JsonArray data) {
        int i = 0;
        while (i < data.size()) {
            JsonObject row = data.get(i).getAsJsonObject();
            Console.log(
                    "SystemMutationObservabilityViewIT.chart.row." + i,
                    this.readString(row, SystemMutationObservability.FIELD_CREATED_AT)
                            + " "
                            + this.readString(row, SystemMutationObservability.FIELD_MUTATION_ID));
            i = i + 1;
        }
        JsonObject newest = data.get(0).getAsJsonObject();
        String cognitiveQuery = this.readString(newest, SystemMutationObservability.FIELD_COGNITIVE_QUERY);
        String cognitiveResult = this.readString(newest, SystemMutationObservability.FIELD_COGNITIVE_RESULT_JSON);
        Console.log("SystemMutationObservabilityViewIT.chart.newest.cognitiveQuery", cognitiveQuery);
        Console.log("SystemMutationObservabilityViewIT.chart.newest.cognitiveResultJson", cognitiveResult);
        Console.log(
                "SystemMutationObservabilityViewIT.chart.newest.perception",
                this.readString(newest, SystemMutationObservability.FIELD_PERCEPTION));
    }

    private void assertInstantOrder(JsonArray data, List<PersistedMutation> persisted) {
        Set<String> seen = new HashSet<String>();
        Instant previous = null;
        boolean seenUnparseable = false;
        int i = 0;
        while (i < data.size()) {
            JsonObject row = data.get(i).getAsJsonObject();
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_ID), "_id");
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_MUTATION_ID), "mutationId");
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_CREATED_AT), "createdAt");
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_PERCEPTION), "perception");
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_COGNITIVE_QUERY), "cognitiveQuery");
            Assertions.assertTrue(
                    row.has(SystemMutationObservability.FIELD_COGNITIVE_RESULT_JSON),
                    "cognitiveResultJson");
            Assertions.assertFalse(row.has("createdAtInstant"), "createdAtInstant column");
            String mutationId = this.readString(row, SystemMutationObservability.FIELD_MUTATION_ID);
            Assertions.assertTrue(seen.add(mutationId), "duplicate mutationId " + mutationId);
            String createdAt = this.readString(row, SystemMutationObservability.FIELD_CREATED_AT);
            Instant instant = this.parseInstant(createdAt);
            if (instant == null) {
                seenUnparseable = true;
            } else {
                Assertions.assertFalse(seenUnparseable, "parseable createdAt after an unparseable row");
                if (previous != null) {
                    Assertions.assertFalse(
                            instant.isAfter(previous),
                            "createdAt " + createdAt + " is newer than " + previous);
                }
                previous = instant;
            }
            i = i + 1;
        }
        Set<String> stored = new HashSet<String>();
        int p = 0;
        while (p < persisted.size()) {
            stored.add(persisted.get(p).mutationId);
            p = p + 1;
        }
        Assertions.assertEquals(stored, seen, "chart mutationIds");
        Instant newest = null;
        int n = 0;
        while (n < persisted.size()) {
            Instant instant = persisted.get(n).createdAt;
            if (instant != null && (newest == null || instant.isAfter(newest))) {
                newest = instant;
            }
            n = n + 1;
        }
        Instant chartNewest = this.parseInstant(
                this.readString(data.get(0).getAsJsonObject(), SystemMutationObservability.FIELD_CREATED_AT));
        Assertions.assertEquals(newest, chartNewest, "newest UTC instant");
    }

    private void assertLanding(JsonObject dashboard) {
        Assertions.assertEquals("MOX", this.readString(dashboard, "dashboard_title"));
        Assertions.assertEquals("mox", this.readString(dashboard, "slug"));
        JsonObject position = this.parseObject(this.readString(dashboard, "position_json"));
        JsonObject grid = position.getAsJsonObject("GRID_ID");
        JsonArray children = grid.getAsJsonArray("children");
        StringBuilder order = new StringBuilder();
        int i = 0;
        while (i < children.size()) {
            if (order.length() > 0) {
                order.append(" ");
            }
            order.append(children.get(i).getAsString());
            i = i + 1;
        }
        Console.log("SystemMutationObservabilityViewIT.dashboard.grid", order.toString());
        Assertions.assertEquals(
                "HEADER-tm ROW-tm HEADER-cgo ROW-cgo HEADER-motion ROW-motion MARKDOWN-f6 HEADER-mutation ROW-mutation MARKDOWN-mutation-audit",
                order.toString());
        Assertions.assertEquals(
                "System Mutation",
                this.readString(position.getAsJsonObject("HEADER-mutation").getAsJsonObject("meta"), "text"));
        JsonObject chart = position.getAsJsonObject("CHART-31");
        Assertions.assertEquals(
                Integer.valueOf(SystemMutationObservability.CHART_ID),
                Integer.valueOf(chart.getAsJsonObject("meta").get("chartId").getAsInt()));
        Assertions.assertEquals(
                SystemMutationObservability.CHART_NAME,
                this.readString(chart.getAsJsonObject("meta"), "sliceName"));
        Assertions.assertTrue(position.has("CHART-25"), "CHART-25");
        Assertions.assertTrue(position.has("CHART-26"), "CHART-26");
        Assertions.assertTrue(position.has("CHART-27"), "CHART-27");
        Assertions.assertTrue(position.has("CHART-28"), "CHART-28");
        Assertions.assertTrue(position.has("CHART-29"), "CHART-29");
        Assertions.assertTrue(position.has("CHART-30"), "CHART-30");
        Assertions.assertEquals(
                "Transaction Manager",
                this.readString(position.getAsJsonObject("HEADER-tm").getAsJsonObject("meta"), "text"));
        Assertions.assertEquals(
                "Cognitive Graph",
                this.readString(position.getAsJsonObject("HEADER-cgo").getAsJsonObject("meta"), "text"));
        Assertions.assertEquals(
                "System Analysis",
                this.readString(position.getAsJsonObject("HEADER-motion").getAsJsonObject("meta"), "text"));

        JsonObject metadata = this.parseObject(this.readString(dashboard, "json_metadata"));
        Assertions.assertEquals(
                Integer.valueOf(60),
                Integer.valueOf(metadata.get("refresh_frequency").getAsInt()));
        JsonObject filter = metadata.getAsJsonArray("native_filter_configuration").get(0).getAsJsonObject();
        JsonArray excluded = filter.getAsJsonObject("scope").getAsJsonArray("excluded");
        JsonArray inScope = filter.getAsJsonArray("chartsInScope");
        Console.log("SystemMutationObservabilityViewIT.dashboard.filter.excluded", excluded.toString());
        Console.log("SystemMutationObservabilityViewIT.dashboard.filter.chartsInScope", inScope.toString());
        Assertions.assertEquals("[28]", inScope.toString());
        Assertions.assertTrue(this.containsInt(excluded, 25), "T excludes 25");
        Assertions.assertTrue(this.containsInt(excluded, 26), "T excludes 26");
        Assertions.assertTrue(this.containsInt(excluded, 27), "T excludes 27");
        Assertions.assertTrue(this.containsInt(excluded, 29), "T excludes 29");
        Assertions.assertTrue(this.containsInt(excluded, 30), "T excludes 30");
        Assertions.assertTrue(this.containsInt(excluded, 31), "T excludes 31");
        JsonArray globalExcluded = metadata
                .getAsJsonObject("global_chart_configuration")
                .getAsJsonObject("scope")
                .getAsJsonArray("excluded");
        Assertions.assertTrue(this.containsInt(globalExcluded, 28), "global excludes 28");
        Assertions.assertTrue(this.containsInt(globalExcluded, 31), "global excludes 31");
        String css = this.readString(dashboard, "css");
        Assertions.assertTrue(css.indexOf("#slice_31-controls") >= 0, "slice 31 controls hidden");
        Assertions.assertTrue(css.indexOf("#slice_30-controls") >= 0, "slice 30 controls hidden");
    }

    private boolean containsInt(JsonArray values, int expected) {
        int i = 0;
        while (i < values.size()) {
            if (values.get(i).getAsInt() == expected) {
                return true;
            }
            i = i + 1;
        }
        return false;
    }

    private List<PersistedMutation> readPersisted() {
        MongoClient client = MongoClients.create(SystemAnalysisObservability.MONGO_URI);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(SystemMutationObservabilityView.SOURCE_DATABASE)
                    .getCollection(SystemMutationObservabilityView.SOURCE_COLLECTION);
            List<PersistedMutation> rows = new ArrayList<PersistedMutation>();
            for (Document document : collection.find()) {
                PersistedMutation row = new PersistedMutation();
                row.mutationId = document.getString(SystemMutationObservability.FIELD_MUTATION_ID);
                row.createdAt = this.parseInstant(document.getString(SystemMutationObservability.FIELD_CREATED_AT));
                rows.add(row);
            }
            return rows;
        } finally {
            client.close();
        }
    }

    private Instant parseInstant(String value) {
        if (value == null || value.trim().length() == 0) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private boolean login() {
        JsonObject body = new JsonObject();
        body.addProperty("username", "admin");
        body.addProperty("password", "admin");
        body.addProperty("provider", "db");
        body.addProperty("refresh", Boolean.TRUE);
        HttpResponse response = this.request("POST", "/api/v1/security/login", body.toString(), false);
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
        if (body == null || body.length() == 0) {
            return null;
        }
        JsonElement element = JsonParser.parseString(body);
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        return element.getAsJsonObject();
    }

    private void logResponse(String label, int status) {
        Console.log("SystemMutationObservabilityViewIT." + label + ".status", String.valueOf(status));
    }

    private HttpResponse request(String method, String path, String jsonBody, boolean authed) {
        HttpResponse result = new HttpResponse();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(SystemAnalysisObservability.SUPERSET_URL + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(120000);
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
            Console.log("SystemMutationObservabilityViewIT.request.exception", String.valueOf(exception));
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

    private static class PersistedMutation {
        private String mutationId;
        private Instant createdAt;
    }

    private static class HttpResponse {
        private int status;
        private String body;
    }
}
