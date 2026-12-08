package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ReasoningViewTest {

    @Test
    public void test_1() {
        ReasoningView reasoningView = new ReasoningView();

        Assertions.assertNull(reasoningView.getNodes());
        Assertions.assertNull(reasoningView.getEdges());
    }

    @Test
    public void test_2() {
        ReasoningView reasoningView = new ReasoningView();
        Map<String, Fact> nodes = nodes();

        reasoningView.setNodes(nodes);

        Assertions.assertEquals(nodes, reasoningView.getNodes());
    }

    @Test
    public void test_3() {
        ReasoningView reasoningView = new ReasoningView();
        Map<String, Edge> edges = edges();

        reasoningView.setEdges(edges);

        Assertions.assertEquals(edges, reasoningView.getEdges());
    }

    @Test
    public void test_4() {
        ReasoningView reasoningView = populatedReasoningView();

        String representation = reasoningView.toString();
        Assertions.assertTrue(representation.contains("ReasoningView"));
        Assertions.assertTrue(representation.contains("nodes="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("text="));
        Assertions.assertTrue(representation.contains("payment request"));
        Assertions.assertTrue(representation.contains("attributes="));
        Assertions.assertTrue(representation.contains("amount"));
        Assertions.assertTrue(representation.contains("currency"));
        Assertions.assertTrue(representation.contains("mode="));
        Assertions.assertTrue(representation.contains("atomic"));
        Assertions.assertTrue(representation.contains("edges="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001:CUST-2001"));
        Assertions.assertTrue(representation.contains("fromFactId="));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("toFactId="));
        Assertions.assertTrue(representation.contains("PaymentMethod:PM-3001"));
        Assertions.assertTrue(representation.contains("score="));
        Assertions.assertTrue(representation.contains("1.0"));
    }

    @Test
    public void test_5() {
        ReasoningView reasoningView = populatedReasoningView();

        JsonObject root = JsonParser.parseString(reasoningView.toJson()).getAsJsonObject();
        JsonObject nodes = root.getAsJsonObject("nodes");
        JsonObject edges = root.getAsJsonObject("edges");
        JsonObject fact = nodes.getAsJsonObject("PaymentRequest:PAY-1001");
        JsonObject edge = edges.getAsJsonObject("PaymentRequest:PAY-1001:CUST-2001");

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("nodes"));
        Assertions.assertTrue(root.has("edges"));
        Assertions.assertFalse(root.has("id"));
        Assertions.assertTrue(root.get("nodes").isJsonObject());
        Assertions.assertTrue(root.get("edges").isJsonObject());
        assertFact(fact, "PaymentRequest:PAY-1001", "payment request", "atomic");
        assertEdge(edge);
    }

    @Test
    public void test_6() {
        ReasoningView reasoningView = new ReasoningView();

        JsonObject root = JsonParser.parseString(reasoningView.toJson()).getAsJsonObject();

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("nodes"));
        Assertions.assertTrue(root.has("edges"));
        Assertions.assertFalse(root.has("id"));
        Assertions.assertTrue(root.get("nodes").isJsonNull());
        Assertions.assertTrue(root.get("edges").isJsonNull());
    }

    @Test
    public void test_7() {
        ReasoningView reasoningView = new ReasoningView();
        reasoningView.setNodes(new HashMap<String, Fact>());
        reasoningView.setEdges(new HashMap<String, Edge>());

        JsonObject root = JsonParser.parseString(reasoningView.toJson()).getAsJsonObject();
        JsonObject nodes = root.getAsJsonObject("nodes");
        JsonObject edges = root.getAsJsonObject("edges");

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("nodes"));
        Assertions.assertTrue(root.has("edges"));
        Assertions.assertFalse(root.has("id"));
        Assertions.assertTrue(root.get("nodes").isJsonObject());
        Assertions.assertTrue(root.get("edges").isJsonObject());
        Assertions.assertEquals(0, nodes.size());
        Assertions.assertEquals(0, edges.size());
    }

    private void assertFact(JsonObject fact, String id, String text, String mode) {
        Assertions.assertEquals(4, fact.size());
        assertFactFields(fact, id, text, mode);
    }

    private void assertEdge(JsonObject edge) {
        Assertions.assertEquals(7, edge.size());
        Assertions.assertTrue(edge.has("fromFactId"));
        Assertions.assertTrue(edge.has("toFactId"));
        Assertions.assertTrue(edge.has("score"));
        Assertions.assertTrue(edge.get("fromFactId").isJsonPrimitive());
        Assertions.assertTrue(edge.get("toFactId").isJsonPrimitive());
        Assertions.assertTrue(edge.get("score").isJsonPrimitive());
        Assertions.assertEquals("CustomerAccount:CUST-2001", edge.get("fromFactId").getAsString());
        Assertions.assertEquals("PaymentMethod:PM-3001", edge.get("toFactId").getAsString());
        Assertions.assertEquals(1.0d, edge.get("score").getAsDouble(), 0.0d);
        assertFactFields(edge, "PaymentRequest:PAY-1001:CUST-2001", "payment link", "relational");
    }

    private void assertFactFields(JsonObject fact, String id, String text, String mode) {
        JsonArray attributes = fact.getAsJsonArray("attributes");
        Set<String> serializedAttributes = new HashSet<String>();
        int index = 0;
        while (index < attributes.size()) {
            Assertions.assertTrue(attributes.get(index).isJsonPrimitive());
            serializedAttributes.add(attributes.get(index).getAsString());
            index = index + 1;
        }

        Assertions.assertTrue(fact.has("id"));
        Assertions.assertTrue(fact.has("text"));
        Assertions.assertTrue(fact.has("attributes"));
        Assertions.assertTrue(fact.has("mode"));
        Assertions.assertTrue(fact.get("id").isJsonPrimitive());
        Assertions.assertTrue(fact.get("text").isJsonPrimitive());
        Assertions.assertTrue(fact.get("attributes").isJsonArray());
        Assertions.assertTrue(fact.get("mode").isJsonPrimitive());
        Assertions.assertEquals(id, fact.get("id").getAsString());
        Assertions.assertEquals(text, fact.get("text").getAsString());
        Assertions.assertEquals(attributes(), serializedAttributes);
        Assertions.assertEquals(mode, fact.get("mode").getAsString());
    }

    private ReasoningView populatedReasoningView() {
        ReasoningView reasoningView = new ReasoningView();
        reasoningView.setNodes(nodes());
        reasoningView.setEdges(edges());
        return reasoningView;
    }

    private Map<String, Fact> nodes() {
        Fact fact = new Fact();
        fact.setId("PaymentRequest:PAY-1001");
        fact.setText("payment request");
        fact.setAttributes(attributes());
        fact.setMode("atomic");

        Map<String, Fact> nodes = new HashMap<String, Fact>();
        nodes.put("PaymentRequest:PAY-1001", fact);
        return nodes;
    }

    private Map<String, Edge> edges() {
        Edge edge = new Edge();
        edge.setId("PaymentRequest:PAY-1001:CUST-2001");
        edge.setText("payment link");
        edge.setAttributes(attributes());
        edge.setMode("relational");
        edge.setFromFactId("CustomerAccount:CUST-2001");
        edge.setToFactId("PaymentMethod:PM-3001");
        edge.setScore(1.0d);

        Map<String, Edge> edges = new HashMap<String, Edge>();
        edges.put("PaymentRequest:PAY-1001:CUST-2001", edge);
        return edges;
    }

    private Set<String> attributes() {
        Set<String> attributes = new HashSet<String>();
        attributes.add("amount");
        attributes.add("currency");
        return attributes;
    }
}
