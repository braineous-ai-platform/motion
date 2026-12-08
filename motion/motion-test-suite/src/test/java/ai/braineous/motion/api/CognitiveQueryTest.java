package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

public class CognitiveQueryTest {

    @Test
    public void test_1() {
        CognitiveQuery query = new CognitiveQuery();

        Assertions.assertNull(query.getFactId());
        Assertions.assertNull(query.getRelatedFactIds());
        Assertions.assertNull(query.getDefinition());
        Assertions.assertNull(query.getExpression());
    }

    @Test
    public void test_2() {
        CognitiveQuery query = new CognitiveQuery();

        query.setFactId("PaymentRequest:PAY-1001");

        Assertions.assertEquals("PaymentRequest:PAY-1001", query.getFactId());
    }

    @Test
    public void test_3() {
        CognitiveQuery query = new CognitiveQuery();
        List<String> relatedFactIds = new ArrayList<String>();
        relatedFactIds.add("CustomerAccount:CUST-2001");
        relatedFactIds.add("PaymentMethod:PM-3001");

        query.setRelatedFactIds(relatedFactIds);

        Assertions.assertEquals(relatedFactIds, query.getRelatedFactIds());
    }

    @Test
    public void test_4() {
        CognitiveQuery query = new CognitiveQuery();
        String definition = "When the expression is true, the result is success.";

        query.setDefinition(definition);

        Assertions.assertEquals(definition, query.getDefinition());
    }

    @Test
    public void test_5() {
        CognitiveQuery query = new CognitiveQuery();
        String expression = "CustomerAccount.status is equal to ACTIVE";

        query.setExpression(expression);

        Assertions.assertEquals(expression, query.getExpression());
    }

    @Test
    public void test_6() {
        CognitiveQuery query = populatedQuery();

        String representation = query.toString();
        Assertions.assertTrue(representation.contains("CognitiveQuery"));
        Assertions.assertTrue(representation.contains("factId="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("relatedFactIds="));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("PaymentMethod:PM-3001"));
        Assertions.assertTrue(representation.contains("definition="));
        Assertions.assertTrue(representation.contains(query.getDefinition()));
        Assertions.assertTrue(representation.contains("expression="));
        Assertions.assertTrue(representation.contains(query.getExpression()));
    }

    @Test
    public void test_7() {
        CognitiveQuery query = populatedQuery();

        JsonObject root = JsonParser.parseString(query.toJson()).getAsJsonObject();
        JsonArray relatedFactIds = root.getAsJsonArray("relatedFactIds");

        Assertions.assertEquals(4, root.size());
        Assertions.assertTrue(root.has("factId"));
        Assertions.assertTrue(root.has("relatedFactIds"));
        Assertions.assertTrue(root.has("definition"));
        Assertions.assertTrue(root.has("expression"));
        Assertions.assertTrue(root.get("factId").isJsonPrimitive());
        Assertions.assertTrue(root.get("relatedFactIds").isJsonArray());
        Assertions.assertTrue(root.get("definition").isJsonPrimitive());
        Assertions.assertTrue(root.get("expression").isJsonPrimitive());
        Assertions.assertEquals("PaymentRequest:PAY-1001", root.get("factId").getAsString());
        Assertions.assertEquals(2, relatedFactIds.size());
        Assertions.assertTrue(relatedFactIds.get(0).isJsonPrimitive());
        Assertions.assertTrue(relatedFactIds.get(1).isJsonPrimitive());
        Assertions.assertEquals("CustomerAccount:CUST-2001", relatedFactIds.get(0).getAsString());
        Assertions.assertEquals("PaymentMethod:PM-3001", relatedFactIds.get(1).getAsString());
        Assertions.assertEquals(query.getDefinition(), root.get("definition").getAsString());
        Assertions.assertEquals(query.getExpression(), root.get("expression").getAsString());
    }

    @Test
    public void test_8() {
        CognitiveQuery query = new CognitiveQuery();

        JsonObject root = JsonParser.parseString(query.toJson()).getAsJsonObject();

        Assertions.assertEquals(4, root.size());
        Assertions.assertTrue(root.has("factId"));
        Assertions.assertTrue(root.has("relatedFactIds"));
        Assertions.assertTrue(root.has("definition"));
        Assertions.assertTrue(root.has("expression"));
        Assertions.assertTrue(root.get("factId").isJsonNull());
        Assertions.assertTrue(root.get("relatedFactIds").isJsonNull());
        Assertions.assertTrue(root.get("definition").isJsonNull());
        Assertions.assertTrue(root.get("expression").isJsonNull());
    }

    @Test
    public void test_9() {
        CognitiveQuery query = new CognitiveQuery();
        query.setRelatedFactIds(new ArrayList<String>());

        JsonObject root = JsonParser.parseString(query.toJson()).getAsJsonObject();
        JsonArray relatedFactIds = root.getAsJsonArray("relatedFactIds");

        Assertions.assertTrue(root.get("relatedFactIds").isJsonArray());
        Assertions.assertEquals(0, relatedFactIds.size());
    }

    private CognitiveQuery populatedQuery() {
        List<String> relatedFactIds = new ArrayList<String>();
        relatedFactIds.add("CustomerAccount:CUST-2001");
        relatedFactIds.add("PaymentMethod:PM-3001");

        CognitiveQuery query = new CognitiveQuery();
        query.setFactId("PaymentRequest:PAY-1001");
        query.setRelatedFactIds(relatedFactIds);
        query.setDefinition("When the expression is true, the result is success.");
        query.setExpression("CustomerAccount.status is equal to ACTIVE");
        return query;
    }
}
