package ai.braineous.motion.mox;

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
import java.util.HashMap;
import java.util.Map;

public class TmCompleteExecutionEvidenceViewIT {

    private static final Gson GSON = new Gson();

    private String accessToken;

    private String csrfToken;

    private String sessionCookie;

    @Test
    public void test_1() {
        Console.log("TmCompleteExecutionEvidenceViewIT.test_1.resource", TmCompleteExecutionEvidenceView.QUERYSET_RESOURCE);
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset", TmCompleteExecutionEvidenceView.queryset());
        Console.log(
                "TmCompleteExecutionEvidenceViewIT.view.source",
                TmCompleteExecutionEvidenceView.SOURCE_DATABASE + "." + TmCompleteExecutionEvidenceView.SOURCE_COLLECTION);
        Console.log("TmCompleteExecutionEvidenceViewIT.mongo", TmCompleteExecutionEvidence.MONGO_URI);
        Console.log("TmCompleteExecutionEvidenceViewIT.superset", TmCompleteExecutionEvidence.SUPERSET_URL);
        Console.log("TmCompleteExecutionEvidenceViewIT.database_id", String.valueOf(TmCompleteExecutionEvidence.DATABASE_ID));

        SourceRecords source = this.readSource();
        Console.log("TmCompleteExecutionEvidenceViewIT.mongo.total", String.valueOf(source.total));
        Console.log("TmCompleteExecutionEvidenceViewIT.mongo.success", String.valueOf(source.success));
        Console.log("TmCompleteExecutionEvidenceViewIT.mongo.failure", String.valueOf(source.failure));
        Console.log("TmCompleteExecutionEvidenceViewIT.mongo.steps", String.valueOf(source.steps));
        Assertions.assertTrue(source.total > 0, "cgo.tm has no records");

        Assertions.assertTrue(this.login(), "POST /api/v1/security/login");
        Assertions.assertTrue(this.loadCsrf(), "GET /api/v1/security/csrf_token/");

        JsonArray data = this.executeQueryset();
        Assertions.assertEquals(source.total, (long) data.size(), "one row per transaction");

        SourceRecords queryset = this.readQueryset(data);
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset.total", String.valueOf(queryset.total));
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset.success", String.valueOf(queryset.success));
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset.failure", String.valueOf(queryset.failure));
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset.steps", String.valueOf(queryset.steps));
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset.first", data.get(0).toString());
        Console.log("TmCompleteExecutionEvidenceViewIT.queryset.last", data.get(data.size() - 1).toString());

        Assertions.assertEquals(source.success, queryset.success, "queryset SUCCESS");
        Assertions.assertEquals(source.failure, queryset.failure, "queryset FAILURE");
        Assertions.assertEquals(source.steps, queryset.steps, "nested stepResults preserved");
        Assertions.assertEquals(source.byId.size(), queryset.byId.size(), "queryset key cardinality");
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
    }

    private SourceRecords readSource() {
        SourceRecords records = new SourceRecords();
        MongoClient client = MongoClients.create(TmCompleteExecutionEvidence.MONGO_URI);
        try {
            MongoCollection<Document> collection = client
                    .getDatabase(TmCompleteExecutionEvidenceView.SOURCE_DATABASE)
                    .getCollection(TmCompleteExecutionEvidenceView.SOURCE_COLLECTION);
            MongoCursor<Document> cursor = collection.find().iterator();
            while (cursor.hasNext()) {
                Document document = cursor.next();
                this.addRecord(
                        records,
                        this.mongoId(document.get(TmCompleteExecutionEvidence.FIELD_ID)),
                        document.get(TmCompleteExecutionEvidence.FIELD_DESCRIPTION),
                        document.get(TmCompleteExecutionEvidence.FIELD_STEP_RESULTS),
                        document.get(TmCompleteExecutionEvidence.FIELD_COMMIT_ORDER),
                        document.get(TmCompleteExecutionEvidence.FIELD_POLICY_REF),
                        document.get(TmCompleteExecutionEvidence.FIELD_GATE_RESULT));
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
                this.sqlLabBody(TmCompleteExecutionEvidenceView.queryset()).toString(),
                true);
        this.logResponse("sqllab.queryset", response.status);
        Assertions.assertEquals(200, response.status, "SQL Lab queryset");
        JsonObject json = this.parseObject(response.body);
        Assertions.assertNotNull(json, "SQL Lab queryset body");
        Assertions.assertEquals("success", this.readString(json, "status"), "SQL Lab status");
        JsonArray data = json.getAsJsonArray("data");
        Assertions.assertNotNull(data, "SQL Lab queryset data");
        Console.log("TmCompleteExecutionEvidenceViewIT.sqllab.rows", String.valueOf(data.size()));
        return data;
    }

    private SourceRecords readQueryset(JsonArray data) {
        SourceRecords records = new SourceRecords();
        int i = 0;
        while (i < data.size()) {
            JsonObject row = data.get(i).getAsJsonObject();
            Assertions.assertTrue(row.has(TmCompleteExecutionEvidence.FIELD_ID), TmCompleteExecutionEvidence.FIELD_ID);
            Assertions.assertTrue(row.has(TmCompleteExecutionEvidence.FIELD_STEP_RESULTS), TmCompleteExecutionEvidence.FIELD_STEP_RESULTS);
            Assertions.assertTrue(row.has(TmCompleteExecutionEvidence.FIELD_COMMIT_ORDER), TmCompleteExecutionEvidence.FIELD_COMMIT_ORDER);
            Assertions.assertTrue(row.has(TmCompleteExecutionEvidence.FIELD_GATE_RESULT), TmCompleteExecutionEvidence.FIELD_GATE_RESULT);
            this.addRecord(
                    records,
                    this.readString(row, TmCompleteExecutionEvidence.FIELD_ID),
                    this.nested(row.get(TmCompleteExecutionEvidence.FIELD_DESCRIPTION)),
                    this.nested(row.get(TmCompleteExecutionEvidence.FIELD_STEP_RESULTS)),
                    this.nested(row.get(TmCompleteExecutionEvidence.FIELD_COMMIT_ORDER)),
                    this.nested(row.get(TmCompleteExecutionEvidence.FIELD_POLICY_REF)),
                    this.nested(row.get(TmCompleteExecutionEvidence.FIELD_GATE_RESULT)));
            i = i + 1;
        }
        return records;
    }

    private void addRecord(
            SourceRecords records,
            String id,
            Object description,
            Object stepResults,
            Object commitOrder,
            Object policyRef,
            Object gateResult) {
        Assertions.assertNotNull(id, TmCompleteExecutionEvidence.FIELD_ID);
        Assertions.assertFalse(id.isEmpty(), "_id empty");
        JsonElement steps = this.toJson(stepResults);
        Assertions.assertTrue(steps.isJsonArray(), "stepResults must remain a nested array");

        records.total = records.total + 1;
        records.steps = records.steps + steps.getAsJsonArray().size();
        String outcome = this.outcome(gateResult);
        if ("SUCCESS".equals(outcome)) {
            records.success = records.success + 1;
        } else if ("FAILURE".equals(outcome)) {
            records.failure = records.failure + 1;
        } else {
            Assertions.fail("missing gateResult.ok on " + id);
        }

        JsonObject snapshot = new JsonObject();
        snapshot.add(TmCompleteExecutionEvidence.FIELD_DESCRIPTION, this.toJson(description));
        snapshot.add(TmCompleteExecutionEvidence.FIELD_STEP_RESULTS, this.toJson(stepResults));
        snapshot.add(TmCompleteExecutionEvidence.FIELD_COMMIT_ORDER, this.toJson(commitOrder));
        snapshot.add(TmCompleteExecutionEvidence.FIELD_POLICY_REF, this.toJson(policyRef));
        snapshot.add(TmCompleteExecutionEvidence.FIELD_GATE_RESULT, this.toJson(gateResult));
        records.byId.put(id, snapshot);
    }

    private String outcome(Object gateResult) {
        JsonElement element = this.toJson(gateResult);
        if (element == null || !element.isJsonObject()) {
            return "MISSING";
        }
        JsonElement ok = element.getAsJsonObject().get("ok");
        if (ok == null || ok.isJsonNull() || !ok.isJsonPrimitive()) {
            return "MISSING";
        }
        if (ok.getAsBoolean()) {
            return "SUCCESS";
        }
        return "FAILURE";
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
            int i = 0;
            JsonArray array = element.getAsJsonArray();
            while (i < array.size()) {
                stripped.add(this.stripNulls(array.get(i)));
                i = i + 1;
            }
            return stripped;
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
        return JsonParser.parseString(GSON.toJson(value));
    }

    private JsonElement nested(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return JsonNull.INSTANCE;
        }
        if (element.isJsonObject() || element.isJsonArray()) {
            return element;
        }
        if (element.isJsonPrimitive()) {
            if (element.getAsJsonPrimitive().isString()) {
                return this.parseFlexible(element.getAsString());
            }
            return element;
        }
        return element;
    }

    private JsonElement parseFlexible(String text) {
        if (text == null) {
            return JsonNull.INSTANCE;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty() || "null".equals(trimmed) || "None".equals(trimmed)) {
            return JsonNull.INSTANCE;
        }
        if (trimmed.contains("None") || trimmed.contains("True") || trimmed.contains("False")) {
            String json = trimmed
                    .replace(": None", ": null")
                    .replace(":None", ":null")
                    .replace(": True", ": true")
                    .replace(":True", ":true")
                    .replace(": False", ": false")
                    .replace(":False", ":false")
                    .replace("'", "\"");
            try {
                return JsonParser.parseString(json);
            } catch (RuntimeException ignored) {
                return new JsonPrimitive(trimmed);
            }
        }
        try {
            return JsonParser.parseString(trimmed);
        } catch (RuntimeException ignored) {
            return new JsonPrimitive(trimmed);
        }
    }

    private String mongoId(Object id) {
        if (id instanceof ObjectId) {
            return ((ObjectId) id).toHexString();
        }
        return String.valueOf(id);
    }

    private JsonObject sqlLabBody(String sql) {
        JsonObject body = new JsonObject();
        body.addProperty("database_id", Integer.valueOf(TmCompleteExecutionEvidence.DATABASE_ID));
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
        Console.log("TmCompleteExecutionEvidenceViewIT." + label + ".status", String.valueOf(status));
    }

    private HttpResponse request(String method, String path, String jsonBody, boolean authed) {
        HttpResponse result = new HttpResponse();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(TmCompleteExecutionEvidence.SUPERSET_URL + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(120000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Referer", TmCompleteExecutionEvidence.SUPERSET_URL + "/");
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
            Console.log("TmCompleteExecutionEvidenceViewIT.request.exception", String.valueOf(exception));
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
        private long success;
        private long failure;
        private long steps;
        private Map<String, JsonObject> byId = new HashMap<String, JsonObject>();
    }

    private static class HttpResponse {
        private int status;
        private String body;
    }
}
