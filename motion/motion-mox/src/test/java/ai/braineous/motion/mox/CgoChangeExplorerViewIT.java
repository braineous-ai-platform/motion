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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CgoChangeExplorerViewIT {

    private static final String SOURCE_DATABASE = "cgo";

    private static final String SOURCE_COLLECTION = "cgo_edges_observability";

    private static final int DISPLAY_CAP = 10000;

    private String accessToken;

    private String csrfToken;

    private String sessionCookie;

    @Test
    public void test_1() {
        Console.log("CgoChangeExplorerViewIT.test_1.resource", CgoChangeExplorerView.QUERYSET_RESOURCE);
        Console.log("CgoChangeExplorerViewIT.queryset", CgoChangeExplorerView.queryset());
        Console.log("CgoChangeExplorerViewIT.view.source", SOURCE_DATABASE + "." + SOURCE_COLLECTION);
        Console.log("CgoChangeExplorerViewIT.superset", TmExecutionOutcomes.SUPERSET_URL);

        SourceRecords source = this.readSource();
        List<WindowRow> expected = this.newestWindow(source.rows);
        Console.log("CgoChangeExplorerViewIT.mongo.total", String.valueOf(source.total));
        Console.log("CgoChangeExplorerViewIT.mongo.add", String.valueOf(source.add));
        Console.log("CgoChangeExplorerViewIT.mongo.update", String.valueOf(source.update));
        Console.log("CgoChangeExplorerViewIT.mongo.remove", String.valueOf(source.remove));
        Console.log("CgoChangeExplorerViewIT.window.size", String.valueOf(expected.size()));
        Assertions.assertTrue(source.total > 0, "cgo.cgo_edges_observability has no records");
        Assertions.assertTrue(expected.size() > 0, "newest window is empty");
        Assertions.assertTrue(expected.size() <= DISPLAY_CAP, "window exceeds display cap");
        if (source.total > DISPLAY_CAP) {
            Assertions.assertEquals(DISPLAY_CAP, expected.size(), "capped window size");
        } else {
            Assertions.assertEquals(source.total, (long) expected.size(), "uncapped window size");
        }

        Assertions.assertTrue(this.login(), "POST /api/v1/security/login");
        Assertions.assertTrue(this.loadCsrf(), "GET /api/v1/security/csrf_token/");

        JsonArray data = this.executeQueryset();
        Assertions.assertEquals((long) expected.size(), (long) data.size(), "queryset row count");

        SourceRecords queryset = this.readQueryset(data);
        Console.log("CgoChangeExplorerViewIT.queryset.add", String.valueOf(queryset.add));
        Console.log("CgoChangeExplorerViewIT.queryset.update", String.valueOf(queryset.update));
        Console.log("CgoChangeExplorerViewIT.queryset.remove", String.valueOf(queryset.remove));
        Console.log("CgoChangeExplorerViewIT.queryset.first", data.get(0).toString());
        Console.log("CgoChangeExplorerViewIT.queryset.last", data.get(data.size() - 1).toString());

        this.assertNewestFirst(data);
        WindowRow newestStored = expected.get(0);
        JsonObject first = data.get(0).getAsJsonObject();
        Assertions.assertEquals(newestStored.observedAt, this.readString(first, "observedAt"), "newest observedAt retained");
        Assertions.assertEquals(newestStored.edgeId, this.readString(first, "edgeId"), "newest edgeId retained");
        Assertions.assertEquals(newestStored.key, this.rowKey(first), "newest event retained");

        Map<String, Integer> expectedKeys = this.keysOf(expected);
        Assertions.assertEquals(expectedKeys.size(), queryset.keys.size(), "queryset key cardinality");
        for (Map.Entry<String, Integer> entry : expectedKeys.entrySet()) {
            Assertions.assertEquals(
                    entry.getValue(),
                    queryset.keys.get(entry.getKey()),
                    "queryset missing newest-window record " + entry.getKey());
        }
        for (Map.Entry<String, Integer> entry : queryset.keys.entrySet()) {
            Assertions.assertEquals(
                    entry.getValue(),
                    expectedKeys.get(entry.getKey()),
                    "queryset extra record " + entry.getKey());
        }

        if (source.total > DISPLAY_CAP) {
            WindowRow oldestStored = this.oldest(source.rows);
            Assertions.assertFalse(
                    queryset.keys.containsKey(oldestStored.key),
                    "oldest event displayed");
            Console.log("CgoChangeExplorerViewIT.oldest.excluded", oldestStored.key);
        }
    }

    private List<WindowRow> newestWindow(List<WindowRow> rows) {
        List<WindowRow> sorted = new ArrayList<WindowRow>(rows);
        Collections.sort(sorted, this.windowOrder());
        if (sorted.size() <= DISPLAY_CAP) {
            return sorted;
        }
        return sorted.subList(0, DISPLAY_CAP);
    }

    private Comparator<WindowRow> windowOrder() {
        return new Comparator<WindowRow>() {
            public int compare(WindowRow left, WindowRow right) {
                int observed = right.observedAt.compareTo(left.observedAt);
                if (observed != 0) {
                    return observed;
                }
                return right.edgeId.compareTo(left.edgeId);
            }
        };
    }

    private void assertNewestFirst(JsonArray data) {
        int i = 0;
        while (i < data.size() - 1) {
            JsonObject current = data.get(i).getAsJsonObject();
            JsonObject next = data.get(i + 1).getAsJsonObject();
            String currentObserved = this.readString(current, "observedAt");
            String nextObserved = this.readString(next, "observedAt");
            int observed = currentObserved.compareTo(nextObserved);
            Assertions.assertTrue(observed >= 0, "observedAt not descending at " + i);
            if (observed == 0) {
                String currentEdge = this.readString(current, "edgeId");
                String nextEdge = this.readString(next, "edgeId");
                Assertions.assertTrue(
                        currentEdge.compareTo(nextEdge) >= 0,
                        "edgeId not descending at tied observedAt " + i);
            }
            i = i + 1;
        }
    }

    private WindowRow oldest(List<WindowRow> rows) {
        WindowRow found = rows.get(0);
        int i = 1;
        while (i < rows.size()) {
            WindowRow row = rows.get(i);
            int observed = row.observedAt.compareTo(found.observedAt);
            if (observed < 0 || (observed == 0 && row.edgeId.compareTo(found.edgeId) < 0)) {
                found = row;
            }
            i = i + 1;
        }
        return found;
    }

    private Map<String, Integer> keysOf(List<WindowRow> rows) {
        Map<String, Integer> keys = new HashMap<String, Integer>();
        int i = 0;
        while (i < rows.size()) {
            WindowRow row = rows.get(i);
            Integer existing = keys.get(row.key);
            if (existing == null) {
                keys.put(row.key, Integer.valueOf(1));
            } else {
                keys.put(row.key, Integer.valueOf(existing.intValue() + 1));
            }
            i = i + 1;
        }
        return keys;
    }

    private String rowKey(JsonObject row) {
        return this.readString(row, "edgeId")
                + "|"
                + this.readString(row, "fromFactId")
                + "|"
                + this.readString(row, "toFactId")
                + "|"
                + this.readString(row, "operation")
                + "|"
                + this.readString(row, "observedAt");
    }

    private SourceRecords readSource() {
        SourceRecords records = new SourceRecords();
        MongoClient client = MongoClients.create(TmExecutionOutcomes.MONGO_URI);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(SOURCE_DATABASE)
                    .getCollection(SOURCE_COLLECTION);
            MongoCursor<Document> cursor = collection.find().iterator();
            while (cursor.hasNext()) {
                Document document = cursor.next();
                String operation = document.getString("operation");
                if (!this.isApprovedOperation(operation)) {
                    continue;
                }
                this.addRecord(
                        records,
                        document.getString("edgeId"),
                        document.getString("fromFactId"),
                        document.getString("toFactId"),
                        operation,
                        document.getString("observedAt"));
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
                this.sqlLabBody(CgoChangeExplorerView.queryset()).toString(),
                true);
        this.logResponse("sqllab.queryset", response.status);
        Assertions.assertEquals(200, response.status, "SQL Lab queryset");
        JsonObject json = this.parseObject(response.body);
        Assertions.assertNotNull(json, "SQL Lab queryset body");
        Assertions.assertEquals("success", this.readString(json, "status"), "SQL Lab status");
        JsonArray data = json.getAsJsonArray("data");
        Assertions.assertNotNull(data, "SQL Lab queryset data");
        Console.log("CgoChangeExplorerViewIT.sqllab.rows", String.valueOf(data.size()));
        return data;
    }

    private SourceRecords readQueryset(JsonArray data) {
        SourceRecords records = new SourceRecords();
        int i = 0;
        while (i < data.size()) {
            JsonObject row = data.get(i).getAsJsonObject();
            Assertions.assertTrue(row.has("edgeId"), "edgeId");
            Assertions.assertTrue(row.has("fromFactId"), "fromFactId");
            Assertions.assertTrue(row.has("toFactId"), "toFactId");
            Assertions.assertTrue(row.has("operation"), "operation");
            Assertions.assertTrue(row.has("observedAt"), "observedAt");
            this.addRecord(
                    records,
                    this.readString(row, "edgeId"),
                    this.readString(row, "fromFactId"),
                    this.readString(row, "toFactId"),
                    this.readString(row, "operation"),
                    this.readString(row, "observedAt"));
            i = i + 1;
        }
        return records;
    }

    private void addRecord(
            SourceRecords records,
            String edgeId,
            String fromFactId,
            String toFactId,
            String operation,
            String observedAt) {
        Assertions.assertNotNull(edgeId, "edgeId");
        Assertions.assertNotNull(fromFactId, "fromFactId");
        Assertions.assertNotNull(toFactId, "toFactId");
        Assertions.assertNotNull(operation, "operation");
        Assertions.assertNotNull(observedAt, "observedAt");
        Assertions.assertFalse(edgeId.isEmpty(), "edgeId empty");
        Assertions.assertFalse(fromFactId.isEmpty(), "fromFactId empty");
        Assertions.assertFalse(toFactId.isEmpty(), "toFactId empty");
        Assertions.assertFalse(operation.isEmpty(), "operation empty");
        Assertions.assertFalse(observedAt.isEmpty(), "observedAt empty");

        records.total = records.total + 1;
        if ("ADD".equals(operation)) {
            records.add = records.add + 1;
        } else if ("UPDATE".equals(operation)) {
            records.update = records.update + 1;
        } else if ("REMOVE".equals(operation)) {
            records.remove = records.remove + 1;
        } else {
            Assertions.fail("unexpected operation " + operation);
        }

        String key = edgeId + "|" + fromFactId + "|" + toFactId + "|" + operation + "|" + observedAt;
        Integer existing = records.keys.get(key);
        if (existing == null) {
            records.keys.put(key, Integer.valueOf(1));
        } else {
            records.keys.put(key, Integer.valueOf(existing.intValue() + 1));
        }

        WindowRow row = new WindowRow();
        row.edgeId = edgeId;
        row.fromFactId = fromFactId;
        row.toFactId = toFactId;
        row.operation = operation;
        row.observedAt = observedAt;
        row.key = key;
        records.rows.add(row);
    }

    private boolean isApprovedOperation(String operation) {
        return "ADD".equals(operation) || "UPDATE".equals(operation) || "REMOVE".equals(operation);
    }

    private JsonObject sqlLabBody(String sql) {
        JsonObject body = new JsonObject();
        body.addProperty("database_id", Integer.valueOf(TmExecutionOutcomes.DATABASE_ID));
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
        Console.log("CgoChangeExplorerViewIT." + label + ".status", String.valueOf(status));
    }

    private HttpResponse request(String method, String path, String jsonBody, boolean authed) {
        HttpResponse result = new HttpResponse();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(TmExecutionOutcomes.SUPERSET_URL + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Referer", TmExecutionOutcomes.SUPERSET_URL + "/");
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
            Console.log("CgoChangeExplorerViewIT.request.exception", String.valueOf(exception));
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
        private long add;
        private long update;
        private long remove;
        private Map<String, Integer> keys = new HashMap<String, Integer>();
        private List<WindowRow> rows = new ArrayList<WindowRow>();
    }

    private static class WindowRow {
        private String edgeId;
        private String fromFactId;
        private String toFactId;
        private String operation;
        private String observedAt;
        private String key;
    }

    private static class HttpResponse {
        private int status;
        private String body;
    }
}
