package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

public class EdgeTest {

    @Test
    public void test_1() {
        Edge edge = new Edge();

        Assertions.assertNull(edge.getFromFactId());
        Assertions.assertNull(edge.getToFactId());
        Assertions.assertEquals(0.0d, edge.getScore(), 0.0d);
        Assertions.assertNull(edge.getId());
        Assertions.assertNull(edge.getText());
        Assertions.assertNotNull(edge.getAttributes());
        Assertions.assertTrue(edge.getAttributes().isEmpty());
        Assertions.assertEquals("atomic", edge.getMode());
    }

    @Test
    public void test_2() {
        Edge edge = new Edge();

        edge.setFromFactId("CustomerAccount:CUST-2001");

        Assertions.assertEquals("CustomerAccount:CUST-2001", edge.getFromFactId());
    }

    @Test
    public void test_3() {
        Edge edge = new Edge();

        edge.setToFactId("PaymentMethod:PM-3001");

        Assertions.assertEquals("PaymentMethod:PM-3001", edge.getToFactId());
    }

    @Test
    public void test_4() {
        Edge edge = new Edge();

        edge.setScore(1.0d);

        Assertions.assertEquals(1.0d, edge.getScore(), 0.0d);
    }

    @Test
    public void test_5() {
        Edge edge = populatedEdge();

        String representation = edge.toString();
        Assertions.assertTrue(representation.contains("Edge"));
        Assertions.assertTrue(representation.contains("fromFactId="));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("toFactId="));
        Assertions.assertTrue(representation.contains("PaymentMethod:PM-3001"));
        Assertions.assertTrue(representation.contains("score="));
        Assertions.assertTrue(representation.contains("1.0"));
    }

    @Test
    public void test_6() {
        Edge edge = populatedEdge();

        JsonObject root = JsonParser.parseString(edge.toJson()).getAsJsonObject();
        JsonArray attributes = root.getAsJsonArray("attributes");
        Set<String> serializedAttributes = new HashSet<String>();
        int index = 0;
        while (index < attributes.size()) {
            Assertions.assertTrue(attributes.get(index).isJsonPrimitive());
            serializedAttributes.add(attributes.get(index).getAsString());
            index = index + 1;
        }

        Assertions.assertEquals(7, root.size());
        Assertions.assertTrue(root.has("id"));
        Assertions.assertTrue(root.has("text"));
        Assertions.assertTrue(root.has("attributes"));
        Assertions.assertTrue(root.has("mode"));
        Assertions.assertTrue(root.has("fromFactId"));
        Assertions.assertTrue(root.has("toFactId"));
        Assertions.assertTrue(root.has("score"));
        Assertions.assertTrue(root.get("id").isJsonPrimitive());
        Assertions.assertTrue(root.get("text").isJsonPrimitive());
        Assertions.assertTrue(root.get("attributes").isJsonArray());
        Assertions.assertTrue(root.get("mode").isJsonPrimitive());
        Assertions.assertTrue(root.get("fromFactId").isJsonPrimitive());
        Assertions.assertTrue(root.get("toFactId").isJsonPrimitive());
        Assertions.assertTrue(root.get("score").isJsonPrimitive());
        Assertions.assertEquals("PaymentRequest:PAY-1001", root.get("id").getAsString());
        Assertions.assertEquals("payment request", root.get("text").getAsString());
        Assertions.assertEquals(edge.getAttributes(), serializedAttributes);
        Assertions.assertEquals("relational", root.get("mode").getAsString());
        Assertions.assertEquals("CustomerAccount:CUST-2001", root.get("fromFactId").getAsString());
        Assertions.assertEquals("PaymentMethod:PM-3001", root.get("toFactId").getAsString());
        Assertions.assertEquals(1.0d, root.get("score").getAsDouble(), 0.0d);
    }

    @Test
    public void test_7() {
        Edge edge = new Edge();

        JsonObject root = JsonParser.parseString(edge.toJson()).getAsJsonObject();
        JsonArray attributes = root.getAsJsonArray("attributes");

        Assertions.assertEquals(7, root.size());
        Assertions.assertTrue(root.has("id"));
        Assertions.assertTrue(root.has("text"));
        Assertions.assertTrue(root.has("attributes"));
        Assertions.assertTrue(root.has("mode"));
        Assertions.assertTrue(root.has("fromFactId"));
        Assertions.assertTrue(root.has("toFactId"));
        Assertions.assertTrue(root.has("score"));
        Assertions.assertTrue(root.get("id").isJsonNull());
        Assertions.assertTrue(root.get("text").isJsonNull());
        Assertions.assertTrue(root.get("attributes").isJsonArray());
        Assertions.assertEquals(0, attributes.size());
        Assertions.assertTrue(root.get("mode").isJsonPrimitive());
        Assertions.assertEquals("atomic", root.get("mode").getAsString());
        Assertions.assertTrue(root.get("fromFactId").isJsonNull());
        Assertions.assertTrue(root.get("toFactId").isJsonNull());
        Assertions.assertTrue(root.get("score").isJsonPrimitive());
        Assertions.assertEquals(0.0d, root.get("score").getAsDouble(), 0.0d);
    }

    private Edge populatedEdge() {
        Edge edge = new Edge();
        edge.setId("PaymentRequest:PAY-1001");
        edge.setText("payment request");
        edge.setAttributes(attributes());
        edge.setMode("relational");
        edge.setFromFactId("CustomerAccount:CUST-2001");
        edge.setToFactId("PaymentMethod:PM-3001");
        edge.setScore(1.0d);
        return edge;
    }

    private Set<String> attributes() {
        Set<String> attributes = new HashSet<String>();
        attributes.add("amount");
        attributes.add("currency");
        return attributes;
    }
}
