package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import org.bson.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CgoGraphViewViewIT {

    private static final int GRAPH_CHART_ID = 10;

    private String accessToken;

    private String csrfToken;

    private String sessionCookie;

    @Test
    public void test_1() {
        Console.log("CgoGraphViewViewIT.test_1.resource", CgoGraphViewView.QUERYSET_RESOURCE);
        Console.log("CgoGraphViewViewIT.queryset", CgoGraphViewView.queryset());
        Console.log(
                "CgoGraphViewViewIT.view.source",
                CgoGraphViewView.SOURCE_DATABASE + "." + CgoGraphViewView.SOURCE_COLLECTION);
        Console.log("CgoGraphViewViewIT.mongo", CgoGraphView.MONGO_URI);
        Console.log("CgoGraphViewViewIT.superset", CgoGraphView.SUPERSET_URL);
        Console.log("CgoGraphViewViewIT.database_id", String.valueOf(CgoGraphView.DATABASE_ID));

        SourceRecords source = this.readSource();
        Console.log("CgoGraphViewViewIT.mongo.total", String.valueOf(source.total));

        Assertions.assertTrue(this.login(), "POST /api/v1/security/login");
        Assertions.assertTrue(this.loadCsrf(), "GET /api/v1/security/csrf_token/");

        JsonArray data = this.executeQueryset();
        Assertions.assertEquals(source.total, (long) data.size(), "queryset row count");

        SourceRecords queryset = this.readQueryset(data);
        Console.log("CgoGraphViewViewIT.queryset.total", String.valueOf(queryset.total));
        if (data.size() > 0) {
            Console.log("CgoGraphViewViewIT.queryset.first", data.get(0).toString());
            Console.log("CgoGraphViewViewIT.queryset.last", data.get(data.size() - 1).toString());
        } else {
            Console.log("CgoGraphViewViewIT.queryset.empty", "true");
        }

        Assertions.assertEquals(source.keys.size(), queryset.keys.size(), "queryset key cardinality");
        for (Map.Entry<String, Integer> entry : source.keys.entrySet()) {
            Assertions.assertEquals(
                    entry.getValue(),
                    queryset.keys.get(entry.getKey()),
                    "queryset missing source record " + entry.getKey());
        }
        for (Map.Entry<String, Integer> entry : queryset.keys.entrySet()) {
            Assertions.assertEquals(
                    entry.getValue(),
                    source.keys.get(entry.getKey()),
                    "queryset extra record " + entry.getKey());
        }

        JsonArray graph = this.executeGraphChart();
        Console.log(
                "CgoGraphViewViewIT.expected.graph.edges",
                String.valueOf(source.graphPairs.size()));
        Console.log(
                "CgoGraphViewViewIT.actual.graph.edges",
                String.valueOf(graph.size()));
        Assertions.assertEquals(
                source.graphPairs.size(),
                graph.size(),
                "chart 10 unique source edge pairs");
        this.assertGraphChart(source.graphPairs, graph);
    }

    private SourceRecords readSource() {
        SourceRecords records = new SourceRecords();
        MongoClient client = MongoClients.create(CgoGraphView.MONGO_URI);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(CgoGraphViewView.SOURCE_DATABASE)
                    .getCollection(CgoGraphViewView.SOURCE_COLLECTION);
            MongoCursor<Document> cursor = collection.find().iterator();
            while (cursor.hasNext()) {
                Document document = cursor.next();
                this.addRecord(
                        records,
                        document.getString(CgoGraphView.FIELD_EDGE_ID),
                        document.getString(CgoGraphView.FIELD_FROM_FACT_ID),
                        document.getString(CgoGraphView.FIELD_TO_FACT_ID),
                        document.getString(CgoGraphView.FIELD_ID),
                        document.getString(CgoGraphView.FIELD_MODE),
                        document.get(CgoGraphView.FIELD_SCORE),
                        document.get(CgoGraphView.FIELD_ATTRIBUTES));
            }
            return records;
        } finally {
            client.close();
        }
    }

    private JsonArray executeQueryset() {
        HttpResponse response = this.request(
                "POST",
                "/api/v1/sqllab/execute/",
                this.sqlLabBody(CgoGraphViewView.queryset()).toString(),
                true);
        this.logResponse("sqllab.queryset", response.status);
        Assertions.assertEquals(200, response.status, "SQL Lab queryset");
        JsonObject json = this.parseObject(response.body);
        Assertions.assertNotNull(json, "SQL Lab queryset body");
        Assertions.assertEquals("success", this.readString(json, "status"), "SQL Lab status");
        JsonArray data = json.getAsJsonArray("data");
        Assertions.assertNotNull(data, "SQL Lab queryset data");
        Console.log("CgoGraphViewViewIT.sqllab.rows", String.valueOf(data.size()));
        return data;
    }

    private SourceRecords readQueryset(JsonArray data) {
        SourceRecords records = new SourceRecords();
        int i = 0;
        while (i < data.size()) {
            JsonObject row = data.get(i).getAsJsonObject();
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_EDGE_ID), CgoGraphView.FIELD_EDGE_ID);
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_FROM_FACT_ID), CgoGraphView.FIELD_FROM_FACT_ID);
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_TO_FACT_ID), CgoGraphView.FIELD_TO_FACT_ID);
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_ID), CgoGraphView.FIELD_ID);
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_MODE), CgoGraphView.FIELD_MODE);
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_SCORE), CgoGraphView.FIELD_SCORE);
            Assertions.assertTrue(row.has(CgoGraphView.FIELD_ATTRIBUTES), CgoGraphView.FIELD_ATTRIBUTES);
            this.addRecord(
                    records,
                    this.readString(row, CgoGraphView.FIELD_EDGE_ID),
                    this.readString(row, CgoGraphView.FIELD_FROM_FACT_ID),
                    this.readString(row, CgoGraphView.FIELD_TO_FACT_ID),
                    this.readString(row, CgoGraphView.FIELD_ID),
                    this.readString(row, CgoGraphView.FIELD_MODE),
                    row.get(CgoGraphView.FIELD_SCORE),
                    row.get(CgoGraphView.FIELD_ATTRIBUTES));
            i = i + 1;
        }
        return records;
    }

    private void addRecord(
            SourceRecords records,
            String edgeId,
            String fromFactId,
            String toFactId,
            String id,
            String mode,
            Object score,
            Object attributes) {
        Assertions.assertNotNull(edgeId, CgoGraphView.FIELD_EDGE_ID);
        Assertions.assertNotNull(fromFactId, CgoGraphView.FIELD_FROM_FACT_ID);
        Assertions.assertNotNull(toFactId, CgoGraphView.FIELD_TO_FACT_ID);
        Assertions.assertNotNull(id, CgoGraphView.FIELD_ID);
        Assertions.assertNotNull(mode, CgoGraphView.FIELD_MODE);
        Assertions.assertNotNull(score, CgoGraphView.FIELD_SCORE);
        Assertions.assertFalse(edgeId.isEmpty(), "edgeId empty");
        Assertions.assertFalse(fromFactId.isEmpty(), "fromFactId empty");
        Assertions.assertFalse(toFactId.isEmpty(), "toFactId empty");
        Assertions.assertFalse(id.isEmpty(), "id empty");
        Assertions.assertFalse(mode.isEmpty(), "mode empty");

        records.total = records.total + 1;
        String key = edgeId
                + "|"
                + fromFactId
                + "|"
                + toFactId
                + "|"
                + id
                + "|"
                + mode
                + "|"
                + this.canonicalScore(score)
                + "|"
                + this.canonicalAttributes(attributes);
        Integer existing = records.keys.get(key);
        if (existing == null) {
            records.keys.put(key, Integer.valueOf(1));
        } else {
            records.keys.put(key, Integer.valueOf(existing.intValue() + 1));
        }
        String pair = this.edgePairKey(fromFactId, toFactId);
        Integer pairCount = records.graphPairs.get(pair);
        if (pairCount == null) {
            records.graphPairs.put(pair, Integer.valueOf(1));
        } else {
            records.graphPairs.put(pair, Integer.valueOf(pairCount.intValue() + 1));
        }
    }

    private JsonArray executeGraphChart() {
        HttpResponse chart = this.request("GET", "/api/v1/chart/" + GRAPH_CHART_ID, null, true);
        this.logResponse("chart.get", chart.status);
        Assertions.assertEquals(200, chart.status, "GET /api/v1/chart/10");
        JsonObject chartJson = this.parseObject(chart.body).getAsJsonObject("result");
        Assertions.assertEquals(
                "CGO Graph View graph",
                this.readString(chartJson, "slice_name"),
                "chart 10 name");
        JsonObject queryContext = this.parseObject(this.readString(chartJson, "query_context"));
        Assertions.assertNotNull(queryContext, "chart 10 query_context");
        queryContext.addProperty("force", Boolean.TRUE);
        HttpResponse response = this.request(
                "POST",
                "/api/v1/chart/data?force=true",
                queryContext.toString(),
                true);
        this.logResponse("chart.data", response.status);
        Assertions.assertEquals(200, response.status, "POST /api/v1/chart/data chart 10");
        JsonObject json = this.parseObject(response.body);
        JsonArray result = json.getAsJsonArray("result");
        Assertions.assertTrue(result != null && result.size() > 0, "chart 10 result");
        JsonObject first = result.get(0).getAsJsonObject();
        Assertions.assertEquals("success", this.readString(first, "status"), "chart 10 status");
        JsonElement error = first.get("error");
        Assertions.assertTrue(error == null || error.isJsonNull(), "chart 10 error");
        String query = this.readString(first, "query");
        Assertions.assertFalse(
                query.indexOf("no such table: virtual_table") >= 0,
                "chart 10 virtual_table");
        Console.log("CgoGraphViewViewIT.chart.10.sql", query);
        JsonArray data = first.getAsJsonArray("data");
        Assertions.assertNotNull(data, "chart 10 data");
        return data;
    }

    private String edgePairKey(String fromFactId, String toFactId) {
        return fromFactId + "\t" + toFactId;
    }

    private void assertGraphChart(Map<String, Integer> expected, JsonArray rows) {
        Set<String> seen = new HashSet<String>();
        int i = 0;
        while (i < rows.size()) {
            JsonObject row = rows.get(i).getAsJsonObject();
            String from = this.readString(row, CgoGraphView.FIELD_FROM_FACT_ID);
            String to = this.readString(row, CgoGraphView.FIELD_TO_FACT_ID);
            String key = this.edgePairKey(from, to);
            Assertions.assertTrue(
                    expected.containsKey(key),
                    "chart 10 extra edge pair " + from + " -> " + to);
            seen.add(key);
            JsonElement countElement = row.get("count");
            Assertions.assertNotNull(countElement, "chart 10 count " + from + " -> " + to);
            Assertions.assertEquals(
                    expected.get(key).intValue(),
                    countElement.getAsInt(),
                    "chart 10 instance count " + from + " -> " + to);
            i = i + 1;
        }
        for (Map.Entry<String, Integer> entry : expected.entrySet()) {
            Assertions.assertTrue(
                    seen.contains(entry.getKey()),
                    "chart 10 missing source edge pair " + entry.getKey().replace("\t", " -> "));
        }
        Assertions.assertEquals(
                expected.size(),
                seen.size(),
                "chart 10 edge-pair identities");
    }

    private String canonicalScore(Object score) {
        if (score instanceof JsonElement) {
            JsonElement element = (JsonElement) score;
            if (element.isJsonNull()) {
                return "";
            }
            return String.valueOf(element.getAsDouble());
        }
        if (score instanceof Number) {
            return String.valueOf(((Number) score).doubleValue());
        }
        return String.valueOf(score);
    }

    private String canonicalAttributes(Object attributes) {
        if (attributes == null) {
            return "[]";
        }
        if (attributes instanceof JsonElement) {
            JsonElement element = (JsonElement) attributes;
            if (element.isJsonNull()) {
                return "[]";
            }
            if (element.isJsonArray()) {
                return element.getAsJsonArray().toString();
            }
            if (element.isJsonPrimitive()) {
                return this.canonicalAttributes(element.getAsString());
            }
            return element.toString();
        }
        if (attributes instanceof List) {
            return JsonParser.parseString(new com.google.gson.Gson().toJson(attributes))
                    .toString();
        }
        String text = String.valueOf(attributes).trim();
        if (text.isEmpty() || "null".equals(text)) {
            return "[]";
        }
        return text;
    }

    private JsonObject sqlLabBody(String sql) {
        JsonObject body = new JsonObject();
        body.addProperty("database_id", Integer.valueOf(CgoGraphView.DATABASE_ID));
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
        Console.log("CgoGraphViewViewIT." + label + ".status", String.valueOf(status));
    }

    private HttpResponse request(String method, String path, String jsonBody, boolean authed) {
        HttpResponse result = new HttpResponse();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(CgoGraphView.SUPERSET_URL + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Referer", CgoGraphView.SUPERSET_URL + "/");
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
            Console.log("CgoGraphViewViewIT.request.exception", String.valueOf(exception));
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
        private Map<String, Integer> keys = new HashMap<String, Integer>();
        private Map<String, Integer> graphPairs = new HashMap<String, Integer>();
    }

    private static class HttpResponse {
        private int status;
        private String body;
    }
}
