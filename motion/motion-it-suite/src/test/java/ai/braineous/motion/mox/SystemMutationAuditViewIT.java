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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.mongodb.client.model.Filters.eq;

@QuarkusTest
@TestProfile(SystemMutationAuditViewIT.Profile.class)
public class SystemMutationAuditViewIT {

    public static class Profile implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            Map<String, String> overrides = new HashMap<String, String>();
            overrides.put("mp.messaging.incoming.mutation-event-in.enabled", "false");
            return overrides;
        }
    }

    private static final String DEFINITION = "RESULT IS SUCCESS";
    private static final String CREATED_AT_OLDER = "2026-12-10T22:16:00Z";
    private static final String CREATED_AT_NEWER = "2026-12-10T22:17:00Z";
    private static final String DEFINITION_CLAUSE =
            "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'";
    private static final String COGNITIVE_QUERY =
            "select from llm where factId = 'PaymentRequest:PAY-1001' "
                    + DEFINITION_CLAUSE
                    + "\n"
                    + "select from llm where factId = 'RiskProfile:RISK-4001' "
                    + DEFINITION_CLAUSE;

    @Inject
    MutationPublisher mutationPublisher;

    @Inject
    MongoClient mongoClient;

    private String accessToken;

    private String csrfToken;

    private String sessionCookie;

    @Test
    public void test_1() {
        String olderMutationId = "mutation-audit-it-" + UUID.randomUUID();
        String newerMutationId = "mutation-audit-it-" + UUID.randomUUID();
        MongoCollection<Document> observations = observations();

        try {
            Console.log("SystemMutationAuditViewIT.test_1", "live Mutation Audit against motion.mutation_observability");
            Console.log("SystemMutationAuditViewIT.mutationId.older", olderMutationId);
            Console.log("SystemMutationAuditViewIT.mutationId.newer", newerMutationId);

            this.mutationPublisher.publish(this.mutation(olderMutationId, CREATED_AT_OLDER));
            this.mutationPublisher.publish(this.mutation(newerMutationId, CREATED_AT_NEWER));
            Assertions.assertNotNull(this.await(observations, olderMutationId), "persisted mutation event " + olderMutationId);
            Assertions.assertNotNull(this.await(observations, newerMutationId), "persisted mutation event " + newerMutationId);

            Assertions.assertTrue(this.login(), "Superset login");
            Assertions.assertTrue(this.loadCsrf(), "Superset csrf");

            List<PersistedMutation> persisted = this.readPersisted();
            Console.log("SystemMutationAuditViewIT.persisted.count", String.valueOf(persisted.size()));
            Assertions.assertTrue(persisted.size() > 1, "persisted mutation events");

            this.assertLanding();
            this.assertAuditDashboard();
            this.assertDefinitions(persisted);

        JsonArray realtime = this.chartRows(SystemMutationObservability.CHART_ID, null, null);
        Console.log("SystemMutationAuditViewIT.realtime.rows", String.valueOf(realtime.size()));
        Assertions.assertEquals(persisted.size(), realtime.size(), "Real-time Mutations row count");
        this.assertNewest(realtime, persisted);

        JsonArray missingBoth = this.chartRows(SystemMutationAudit.CHART_ID, null, null);
        Console.log("SystemMutationAuditViewIT.audit.missingBoth", String.valueOf(missingBoth.size()));
        Assertions.assertEquals(0, missingBoth.size(), "missing both inputs");

        List<PersistedMutation> matches = this.matching(persisted, DEFINITION);
        Assertions.assertTrue(matches.size() > 1, "definition matches in persisted events");
        matches.sort(this::newestFirst);
        Instant from = matches.get(1).createdAt;
        Instant to = matches.get(0).createdAt;
        String timeRange = from.toString() + " : " + to.toString();
        Console.log("SystemMutationAuditViewIT.audit.window", timeRange);
        Console.log("SystemMutationAuditViewIT.audit.definition", DEFINITION);

        JsonArray definitionOnly = this.chartRows(SystemMutationAudit.CHART_ID, DEFINITION, null);
        Console.log("SystemMutationAuditViewIT.audit.definitionOnly", String.valueOf(definitionOnly.size()));
        Assertions.assertEquals(0, definitionOnly.size(), "missing time range");

        JsonArray timeOnly = this.chartRows(SystemMutationAudit.CHART_ID, null, timeRange);
        Console.log("SystemMutationAuditViewIT.audit.timeOnly", String.valueOf(timeOnly.size()));
        Assertions.assertEquals(0, timeOnly.size(), "missing definition");

        JsonArray audited = this.chartRows(SystemMutationAudit.CHART_ID, DEFINITION, timeRange);
        Console.log("SystemMutationAuditViewIT.audit.rows", String.valueOf(audited.size()));
        List<PersistedMutation> expected = new ArrayList<PersistedMutation>();
        int index = 0;
        while (index < matches.size()) {
            PersistedMutation row = matches.get(index);
            if (!row.createdAt.isBefore(from) && !row.createdAt.isAfter(to)) {
                expected.add(row);
            }
            index = index + 1;
        }
        this.assertAudit(audited, expected, from, to);

        String exactRange = to.toString() + " : " + to.toString();
        JsonArray exact = this.chartRows(SystemMutationAudit.CHART_ID, DEFINITION, exactRange);
        Console.log("SystemMutationAuditViewIT.audit.exactInstant", String.valueOf(exact.size()));
        Assertions.assertEquals(1, exact.size(), "inclusive instant");
        Assertions.assertEquals(
                matches.get(0).mutationId,
                this.readString(exact.get(0).getAsJsonObject(), SystemMutationObservability.FIELD_MUTATION_ID));

        JsonArray unmatched = this.chartRows(
                SystemMutationAudit.CHART_ID,
                "no such mutation definition",
                timeRange);
        Console.log("SystemMutationAuditViewIT.audit.unmatched", String.valueOf(unmatched.size()));
        Assertions.assertEquals(0, unmatched.size(), "definition that is absent");

        JsonArray realtimeAfter = this.chartRows(SystemMutationObservability.CHART_ID, null, null);
        Console.log("SystemMutationAuditViewIT.realtime.after", String.valueOf(realtimeAfter.size()));
        Assertions.assertEquals(realtime.size(), realtimeAfter.size(), "Real-time Mutations unchanged");
        Assertions.assertEquals(
                this.readString(realtime.get(0).getAsJsonObject(), SystemMutationObservability.FIELD_MUTATION_ID),
                this.readString(realtimeAfter.get(0).getAsJsonObject(), SystemMutationObservability.FIELD_MUTATION_ID),
                "Real-time Mutations newest unchanged");
        } finally {
            observations.deleteMany(eq("mutationId", olderMutationId));
            observations.deleteMany(eq("mutationId", newerMutationId));
        }
    }

    private SystemMutation mutation(String mutationId, String createdAt) {
        SystemMutation mutation = new SystemMutation();
        mutation.setPerception(this.perception("PaymentRequest:PAY-OBS-" + UUID.randomUUID()));
        mutation.setMutationId(mutationId);
        mutation.setCreatedAt(createdAt);
        mutation.setCognitiveQuery(COGNITIVE_QUERY);
        mutation.setCognitiveResultJson(
                "{\"gateResult\":{\"ok\":true,\"why\":\"approved\"}}");
        return mutation;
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
                .getDatabase(SystemMutationAuditView.SOURCE_DATABASE)
                .getCollection(SystemMutationAuditView.SOURCE_COLLECTION);
    }

    private void assertAudit(JsonArray audited, List<PersistedMutation> expected, Instant from, Instant to) {
        Assertions.assertEquals(expected.size(), audited.size(), "audit row count");
        Instant previous = null;
        int index = 0;
        while (index < audited.size()) {
            JsonObject row = audited.get(index).getAsJsonObject();
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_PERCEPTION), "perception");
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_COGNITIVE_QUERY), "cognitiveQuery");
            Assertions.assertTrue(row.has(SystemMutationObservability.FIELD_COGNITIVE_RESULT_JSON), "cognitiveResultJson");
            Assertions.assertFalse(row.has("createdAtInstant"), "createdAtInstant column");
            String mutationId = this.readString(row, SystemMutationObservability.FIELD_MUTATION_ID);
            String createdAt = this.readString(row, SystemMutationObservability.FIELD_CREATED_AT);
            String cognitiveQuery = this.readString(row, SystemMutationObservability.FIELD_COGNITIVE_QUERY);
            Console.log(
                    "SystemMutationAuditViewIT.audit.row." + index,
                    createdAt + " " + mutationId);
            Assertions.assertEquals(expected.get(index).mutationId, mutationId, "audit order");
            Assertions.assertTrue(
                    cognitiveQuery.toLowerCase(Locale.ROOT).contains(DEFINITION.toLowerCase(Locale.ROOT)),
                    "definition match");
            Instant instant = Instant.parse(createdAt);
            Assertions.assertFalse(instant.isBefore(from), "range start");
            Assertions.assertFalse(instant.isAfter(to), "range end");
            if (previous != null) {
                Assertions.assertFalse(instant.isAfter(previous), "newest first");
            }
            previous = instant;
            index = index + 1;
        }
    }

    private void assertNewest(JsonArray rows, List<PersistedMutation> persisted) {
        Instant newest = null;
        int index = 0;
        while (index < persisted.size()) {
            Instant createdAt = persisted.get(index).createdAt;
            if (createdAt != null && (newest == null || createdAt.isAfter(newest))) {
                newest = createdAt;
            }
            index = index + 1;
        }
        Instant chartNewest = Instant.parse(
                this.readString(rows.get(0).getAsJsonObject(), SystemMutationObservability.FIELD_CREATED_AT));
        Assertions.assertEquals(newest, chartNewest, "Real-time Mutations newest instant");
    }

    private void assertLanding() {
        HttpResponse dashboard = this.request(
                "GET",
                "/api/v1/dashboard/" + SystemMutationObservability.DASHBOARD_ID,
                null,
                true);
        this.logResponse("landing.get", dashboard.status);
        Assertions.assertEquals(200, dashboard.status, "GET dashboard 8");
        JsonObject result = this.parseObject(dashboard.body).getAsJsonObject("result");
        JsonObject position = this.parseObject(this.readString(result, "position_json"));
        String order = this.gridOrder(position);
        Console.log("SystemMutationAuditViewIT.landing.grid", order);
        Assertions.assertTrue(order.endsWith(
                "HEADER-mutation ROW-mutation MARKDOWN-mutation-audit"));
        Assertions.assertFalse(position.has("CHART-32"), "landing has no audit chart");
        Assertions.assertFalse(position.has("ROW-mutation-audit"), "landing has no audit row");
        Assertions.assertEquals(
                SystemMutationAudit.LANDING_LINK,
                this.readString(
                        position.getAsJsonObject("MARKDOWN-mutation-audit").getAsJsonObject("meta"),
                        "code"));
        Assertions.assertEquals(
                "System Mutation",
                this.readString(position.getAsJsonObject("HEADER-mutation").getAsJsonObject("meta"), "text"));
        Assertions.assertEquals(
                Integer.valueOf(SystemMutationObservability.CHART_ID),
                Integer.valueOf(position.getAsJsonObject("CHART-31").getAsJsonObject("meta").get("chartId").getAsInt()));

        JsonObject metadata = this.parseObject(this.readString(result, "json_metadata"));
        Assertions.assertEquals(Integer.valueOf(60), Integer.valueOf(metadata.get("refresh_frequency").getAsInt()));
        JsonArray filters = metadata.getAsJsonArray("native_filter_configuration");
        Assertions.assertEquals(1, filters.size(), "landing keeps Historical T only");
        JsonObject historical = this.filterById(filters, "NATIVE_FILTER-MOX-T");
        Assertions.assertNull(this.findFilter(filters, SystemMutationAudit.DEFINITION_FILTER_ID), "no definition filter");
        Assertions.assertNull(this.findFilter(filters, SystemMutationAudit.TIME_FILTER_ID), "no created filter");
        Assertions.assertEquals("[28]", historical.getAsJsonArray("chartsInScope").toString());
        Assertions.assertTrue(this.containsInt(historical.getAsJsonObject("scope").getAsJsonArray("excluded"), 31));
        Assertions.assertFalse(this.containsInt(historical.getAsJsonArray("chartsInScope"), 32), "T does not scope audit");
        Assertions.assertEquals(
                "2026-11-28T19:44:01.478092Z : 2026-11-28T19:46:10.361174Z",
                historical.getAsJsonObject("defaultDataMask").getAsJsonObject("extraFormData").get("time_range").getAsString());
    }

    private void assertAuditDashboard() {
        HttpResponse dashboard = this.request(
                "GET",
                "/api/v1/dashboard/" + SystemMutationAudit.DASHBOARD_ID,
                null,
                true);
        this.logResponse("audit.dashboard", dashboard.status);
        Assertions.assertEquals(200, dashboard.status, "GET Mutation Audit dashboard");
        JsonObject result = this.parseObject(dashboard.body).getAsJsonObject("result");
        Assertions.assertEquals(SystemMutationAudit.DASHBOARD_TITLE, this.readString(result, "dashboard_title"));
        Assertions.assertEquals(SystemMutationAudit.DASHBOARD_SLUG, this.readString(result, "slug"));
        JsonObject position = this.parseObject(this.readString(result, "position_json"));
        String order = this.gridOrder(position);
        Console.log("SystemMutationAuditViewIT.audit.grid", order);
        Assertions.assertEquals("ROW-mutation-audit", order);
        Assertions.assertEquals(
                SystemMutationAudit.CHART_NAME,
                this.readString(position.getAsJsonObject("CHART-32").getAsJsonObject("meta"), "sliceName"));
        Assertions.assertEquals(
                Integer.valueOf(SystemMutationAudit.CHART_ID),
                Integer.valueOf(position.getAsJsonObject("CHART-32").getAsJsonObject("meta").get("chartId").getAsInt()));
        Assertions.assertTrue(this.readString(result, "css").indexOf("#slice_32-controls") >= 0, "audit chart controls hidden");

        JsonObject metadata = this.parseObject(this.readString(result, "json_metadata"));
        JsonArray filters = metadata.getAsJsonArray("native_filter_configuration");
        JsonObject definition = this.filterById(filters, SystemMutationAudit.DEFINITION_FILTER_ID);
        JsonObject created = this.filterById(filters, SystemMutationAudit.TIME_FILTER_ID);
        Assertions.assertEquals(SystemMutationAudit.DEFINITION_FILTER_NAME, this.readString(definition, "name"));
        Assertions.assertEquals("filter_select", this.readString(definition, "filterType"));
        Assertions.assertEquals("[32]", definition.getAsJsonArray("chartsInScope").toString());
        Assertions.assertFalse(this.containsInt(definition.getAsJsonObject("scope").getAsJsonArray("excluded"), 32));
        JsonObject controls = definition.getAsJsonObject("controlValues");
        Assertions.assertFalse(controls.get("creatable").getAsBoolean(), "no free-text definition");
        Assertions.assertTrue(controls.get("enableEmptyFilter").getAsBoolean(), "definition required");
        Assertions.assertFalse(controls.get("multiSelect").getAsBoolean(), "one definition");
        Assertions.assertFalse(controls.get("defaultToFirstItem").getAsBoolean(), "no default definition");
        Assertions.assertFalse(controls.get("searchAllOptions").getAsBoolean(), "stored definition list");
        JsonObject target = definition.getAsJsonArray("targets").get(0).getAsJsonObject();
        Assertions.assertEquals(
                Integer.valueOf(SystemMutationAudit.DEFINITIONS_DATASET_ID),
                Integer.valueOf(target.get("datasetId").getAsInt()));
        Assertions.assertEquals(
                SystemMutationAudit.FIELD_DEFINITION,
                target.getAsJsonObject("column").get("name").getAsString());
        Assertions.assertFalse(
                definition.getAsJsonObject("defaultDataMask").getAsJsonObject("filterState").has("value"),
                "definition default empty");
        Assertions.assertEquals(
                SystemMutationAudit.DEFINITION_FILTER_DESCRIPTION,
                this.readString(definition, "description"));
        Assertions.assertEquals(SystemMutationAudit.TIME_FILTER_NAME, this.readString(created, "name"));
        Assertions.assertEquals("filter_time", this.readString(created, "filterType"));
        Assertions.assertEquals("[32]", created.getAsJsonArray("chartsInScope").toString());
        Assertions.assertFalse(this.containsInt(created.getAsJsonObject("scope").getAsJsonArray("excluded"), 32));
        Assertions.assertFalse(
                created.getAsJsonObject("defaultDataMask").getAsJsonObject("extraFormData").has("time_range"),
                "created default empty");
        Assertions.assertEquals(
                SystemMutationAudit.TIME_FILTER_DESCRIPTION,
                this.readString(created, "description"));
        Console.log(
                "SystemMutationAuditViewIT.dashboard.filters",
                this.readString(definition, "name") + " " + this.readString(created, "name"));
    }

    private String gridOrder(JsonObject position) {
        JsonArray children = position.getAsJsonObject("GRID_ID").getAsJsonArray("children");
        StringBuilder order = new StringBuilder();
        int index = 0;
        while (index < children.size()) {
            if (order.length() > 0) {
                order.append(" ");
            }
            order.append(children.get(index).getAsString());
            index = index + 1;
        }
        return order.toString();
    }

    private JsonObject findFilter(JsonArray filters, String id) {
        int index = 0;
        while (index < filters.size()) {
            JsonObject filter = filters.get(index).getAsJsonObject();
            if (id.equals(this.readString(filter, "id"))) {
                return filter;
            }
            index = index + 1;
        }
        return null;
    }

    private JsonObject filterById(JsonArray filters, String id) {
        JsonObject filter = this.findFilter(filters, id);
        Assertions.assertNotNull(filter, "missing filter " + id);
        return filter;
    }

    private JsonArray chartRows(int chartId, String definition, String timeRange) {
        HttpResponse chart = this.request("GET", "/api/v1/chart/" + chartId, null, true);
        Assertions.assertEquals(200, chart.status, "GET chart " + chartId);
        JsonObject chartResult = this.parseObject(chart.body).getAsJsonObject("result");
        JsonObject queryContext = this.parseObject(this.readString(chartResult, "query_context"));
        queryContext.addProperty("force", Boolean.TRUE);
        JsonObject query = queryContext.getAsJsonArray("queries").get(0).getAsJsonObject();
        if (definition != null) {
            JsonArray adhoc = new JsonArray();
            JsonObject filter = new JsonObject();
            filter.addProperty("clause", "WHERE");
            filter.addProperty("expressionType", "SIMPLE");
            filter.addProperty("subject", SystemMutationAudit.FIELD_DEFINITION);
            filter.addProperty("operator", "IN");
            JsonArray comparator = new JsonArray();
            comparator.add(definition);
            filter.add("comparator", comparator);
            adhoc.add(filter);
            query.add("adhoc_filters", adhoc);
        }
        if (timeRange != null) {
            query.addProperty("time_range", timeRange);
        }
        HttpResponse response = this.request(
                "POST",
                "/api/v1/chart/data?slice_id=" + chartId,
                queryContext.toString(),
                true);
        this.logResponse("chart.data." + chartId, response.status);
        Assertions.assertEquals(200, response.status, "POST chart " + chartId);
        JsonObject json = this.parseObject(response.body);
        JsonObject first = json.getAsJsonArray("result").get(0).getAsJsonObject();
        Assertions.assertEquals("success", this.readString(first, "status"), "chart " + chartId + " status");
        JsonArray data = first.getAsJsonArray("data");
        Assertions.assertNotNull(data, "chart " + chartId + " data");
        return data;
    }

    private void assertDefinitions(List<PersistedMutation> persisted) {
        HttpResponse dataset = this.request(
                "GET",
                "/api/v1/dataset/" + SystemMutationAudit.DEFINITIONS_DATASET_ID,
                null,
                true);
        this.logResponse("definitions.dataset", dataset.status);
        Assertions.assertEquals(200, dataset.status, "GET definitions dataset");
        JsonObject result = this.parseObject(dataset.body).getAsJsonObject("result");
        Assertions.assertEquals(
                SystemMutationAudit.DEFINITIONS_DATASET_NAME,
                this.readString(result, "table_name"));
        Assertions.assertEquals(SystemMutationAuditDefinitionsView.queryset(), this.readString(result, "sql").trim());

        List<String> expected = this.definitionsIn(persisted);
        JsonArray rows = this.definitionRows();
        Console.log("SystemMutationAuditViewIT.definitions.rows", String.valueOf(rows.size()));
        List<String> actual = new ArrayList<String>();
        int index = 0;
        while (index < rows.size()) {
            String value = this.readString(rows.get(index).getAsJsonObject(), SystemMutationAudit.FIELD_DEFINITION);
            Console.log("SystemMutationAuditViewIT.definitions.row." + index, value);
            actual.add(value);
            index = index + 1;
        }
        Assertions.assertEquals(expected, actual, "distinct stored definitions");
        Assertions.assertTrue(expected.size() > 0, "at least one stored definition");
    }

    private JsonArray definitionRows() {
        JsonObject body = new JsonObject();
        JsonObject datasource = new JsonObject();
        datasource.addProperty("id", SystemMutationAudit.DEFINITIONS_DATASET_ID);
        datasource.addProperty("type", "table");
        body.add("datasource", datasource);
        body.addProperty("force", Boolean.TRUE);
        body.addProperty("result_type", "results");
        body.addProperty("result_format", "json");
        JsonObject query = new JsonObject();
        JsonArray columns = new JsonArray();
        columns.add(SystemMutationAudit.FIELD_DEFINITION);
        query.add("columns", columns);
        query.add("metrics", new JsonArray());
        query.addProperty("row_limit", 10000);
        JsonArray queries = new JsonArray();
        queries.add(query);
        body.add("queries", queries);
        HttpResponse response = this.request("POST", "/api/v1/chart/data", body.toString(), true);
        this.logResponse("definitions.data", response.status);
        Assertions.assertEquals(200, response.status, "POST definitions dataset");
        JsonObject first = this.parseObject(response.body).getAsJsonArray("result").get(0).getAsJsonObject();
        JsonArray data = first.getAsJsonArray("data");
        Assertions.assertNotNull(data, "definitions data");
        return data;
    }

    private List<String> definitionsIn(List<PersistedMutation> persisted) {
        Pattern pattern = Pattern.compile("(?i)(?:^|[^A-Za-z0-9_])definition\\s*=\\s*'([^']*)'");
        List<String> values = new ArrayList<String>();
        int index = 0;
        while (index < persisted.size()) {
            String cognitiveQuery = persisted.get(index).cognitiveQuery;
            if (cognitiveQuery != null) {
                Matcher matcher = pattern.matcher(cognitiveQuery);
                while (matcher.find()) {
                    String value = matcher.group(1).trim();
                    if (value.length() > 0 && !values.contains(value)) {
                        values.add(value);
                    }
                }
            }
            index = index + 1;
        }
        Collections.sort(values);
        return values;
    }

    private List<PersistedMutation> matching(List<PersistedMutation> persisted, String definition) {
        List<PersistedMutation> matches = new ArrayList<PersistedMutation>();
        String needle = definition.toLowerCase(Locale.ROOT);
        int index = 0;
        while (index < persisted.size()) {
            PersistedMutation row = persisted.get(index);
            if (row.createdAt != null
                    && row.cognitiveQuery != null
                    && row.cognitiveQuery.toLowerCase(Locale.ROOT).contains(needle)) {
                matches.add(row);
            }
            index = index + 1;
        }
        return matches;
    }

    private int newestFirst(PersistedMutation left, PersistedMutation right) {
        return right.createdAt.compareTo(left.createdAt);
    }

    private List<PersistedMutation> readPersisted() {
        MongoClient client = MongoClients.create(SystemAnalysisObservability.MONGO_URI);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(SystemMutationAuditView.SOURCE_DATABASE)
                    .getCollection(SystemMutationAuditView.SOURCE_COLLECTION);
            List<PersistedMutation> rows = new ArrayList<PersistedMutation>();
            for (Document document : collection.find()) {
                PersistedMutation row = new PersistedMutation();
                row.mutationId = document.getString(SystemMutationObservability.FIELD_MUTATION_ID);
                row.cognitiveQuery = document.getString(SystemMutationObservability.FIELD_COGNITIVE_QUERY);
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

    private boolean containsInt(JsonArray values, int expected) {
        int index = 0;
        while (index < values.size()) {
            if (values.get(index).getAsInt() == expected) {
                return true;
            }
            index = index + 1;
        }
        return false;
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
        Console.log("SystemMutationAuditViewIT." + label + ".status", String.valueOf(status));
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
            Console.log("SystemMutationAuditViewIT.request.exception", String.valueOf(exception));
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
        int count = stream.read(chunk);
        while (count >= 0) {
            buffer.write(chunk, 0, count);
            count = stream.read(chunk);
        }
        stream.close();
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private static class PersistedMutation {
        private String mutationId;
        private String cognitiveQuery;
        private Instant createdAt;
    }

    private static class HttpResponse {
        private int status;
        private String body;
    }
}
