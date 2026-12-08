package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PerceptionTest {

    @Test
    public void test_1() {
        Perception perception = new Perception();

        Assertions.assertNull(perception.getObservable());
        Assertions.assertNull(perception.getReasoningView());
    }

    @Test
    public void test_2() {
        Perception perception = new Perception();
        Observable observable = populatedObservable();

        perception.setObservable(observable);

        Assertions.assertEquals(observable, perception.getObservable());
    }

    @Test
    public void test_3() {
        Perception perception = new Perception();
        ReasoningView reasoningView = populatedReasoningView();

        perception.setReasoningView(reasoningView);

        Assertions.assertEquals(reasoningView, perception.getReasoningView());
    }

    @Test
    public void test_4() {
        Perception perception = populatedPerception();

        String representation = perception.toString();
        Assertions.assertTrue(representation.contains("Perception"));
        Assertions.assertTrue(representation.contains("observable="));
        Assertions.assertTrue(representation.contains("observableFactAnchor="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("payment request"));
        Assertions.assertTrue(representation.contains("observableFacts="));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("customer account"));
        Assertions.assertTrue(representation.contains("text="));
        Assertions.assertTrue(representation.contains("attributes="));
        Assertions.assertTrue(representation.contains("amount"));
        Assertions.assertTrue(representation.contains("currency"));
        Assertions.assertTrue(representation.contains("mode="));
        Assertions.assertTrue(representation.contains("atomic"));
        Assertions.assertTrue(representation.contains("reasoningView="));
        Assertions.assertTrue(representation.contains("nodes="));
        Assertions.assertTrue(representation.contains("edges="));
        Assertions.assertTrue(representation.contains("fromFactId="));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("toFactId="));
        Assertions.assertTrue(representation.contains("PaymentMethod:PM-3001"));
        Assertions.assertTrue(representation.contains("score="));
        Assertions.assertTrue(representation.contains("1.0"));
    }

    @Test
    public void test_5() {
        Perception perception = populatedPerception();

        JsonObject root = JsonParser.parseString(perception.toJson()).getAsJsonObject();
        JsonObject observable = root.getAsJsonObject("observable");
        JsonObject anchor = observable.getAsJsonObject("observableFactAnchor");
        JsonArray observableFacts = observable.getAsJsonArray("observableFacts");

        JsonObject reasoningView = root.getAsJsonObject("reasoningView");
        JsonObject nodes = reasoningView.getAsJsonObject("nodes");
        JsonObject edges = reasoningView.getAsJsonObject("edges");
        JsonObject edge = edges.getAsJsonObject("PaymentRequest:PAY-1001:CUST-2001");

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("observable"));
        Assertions.assertTrue(root.has("reasoningView"));
        Assertions.assertEquals(Set.of("observable", "reasoningView"), root.keySet());
        Assertions.assertTrue(root.get("observable").isJsonObject());
        Assertions.assertTrue(root.get("reasoningView").isJsonObject());
        Assertions.assertEquals(2, reasoningView.size());
        Assertions.assertTrue(reasoningView.has("nodes"));
        Assertions.assertTrue(reasoningView.has("edges"));
        Assertions.assertFalse(reasoningView.has("id"));
        Assertions.assertTrue(nodes.has("PaymentRequest:PAY-1001"));
        assertFact(nodes.getAsJsonObject("PaymentRequest:PAY-1001"), "PaymentRequest:PAY-1001", "payment request");
        Assertions.assertEquals(7, edge.size());
        Assertions.assertEquals("CustomerAccount:CUST-2001", edge.get("fromFactId").getAsString());
        Assertions.assertEquals("PaymentMethod:PM-3001", edge.get("toFactId").getAsString());
        Assertions.assertEquals(1.0d, edge.get("score").getAsDouble(), 0.0d);
        assertFact(edge, "PaymentRequest:PAY-1001:CUST-2001", "payment link");
        Assertions.assertEquals(2, observable.size());
        Assertions.assertTrue(observable.has("observableFactAnchor"));
        Assertions.assertTrue(observable.has("observableFacts"));
        assertFact(anchor, "PaymentRequest:PAY-1001", "payment request");
        Assertions.assertEquals(2, observableFacts.size());
        Assertions.assertTrue(observableFacts.get(0).isJsonObject());
        Assertions.assertTrue(observableFacts.get(1).isJsonObject());
        assertFact(
                observableFacts.get(0).getAsJsonObject(),
                "CustomerAccount:CUST-2001",
                "customer account");
        assertFact(
                observableFacts.get(1).getAsJsonObject(),
                "PaymentMethod:PM-3001",
                "payment method");
    }

    @Test
    public void test_6() {
        Perception perception = new Perception();

        JsonObject root = JsonParser.parseString(perception.toJson()).getAsJsonObject();

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("observable"));
        Assertions.assertTrue(root.has("reasoningView"));
        Assertions.assertEquals(Set.of("observable", "reasoningView"), root.keySet());
        Assertions.assertTrue(root.get("observable").isJsonNull());
        Assertions.assertTrue(root.get("reasoningView").isJsonNull());
    }

    private void assertFact(JsonObject fact, String id, String text) {
        JsonArray attributes = fact.getAsJsonArray("attributes");
        Set<String> serializedAttributes = new HashSet<String>();
        int index = 0;
        while (index < attributes.size()) {
            Assertions.assertTrue(attributes.get(index).isJsonPrimitive());
            serializedAttributes.add(attributes.get(index).getAsString());
            index = index + 1;
        }

        Assertions.assertTrue(fact.has("id"));
        Assertions.assertTrue(fact.size() == 4 || fact.size() == 7);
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
        Assertions.assertEquals(id.equals("PaymentRequest:PAY-1001:CUST-2001") ? "relational" : "atomic", fact.get("mode").getAsString());
    }

    private Perception populatedPerception() {
        Perception perception = new Perception();
        perception.setObservable(populatedObservable());
        perception.setReasoningView(populatedReasoningView());
        return perception;
    }

    private ReasoningView populatedReasoningView() {
        Fact node = fact("PaymentRequest:PAY-1001", "payment request");
        Edge edge = new Edge();
        edge.setId("PaymentRequest:PAY-1001:CUST-2001");
        edge.setText("payment link");
        edge.setAttributes(attributes());
        edge.setMode("relational");
        edge.setFromFactId("CustomerAccount:CUST-2001");
        edge.setToFactId("PaymentMethod:PM-3001");
        edge.setScore(1.0d);

        Map<String, Fact> nodes = new HashMap<String, Fact>();
        nodes.put("PaymentRequest:PAY-1001", node);
        Map<String, Edge> edges = new HashMap<String, Edge>();
        edges.put("PaymentRequest:PAY-1001:CUST-2001", edge);

        ReasoningView reasoningView = new ReasoningView();
        reasoningView.setNodes(nodes);
        reasoningView.setEdges(edges);
        return reasoningView;
    }

    private Observable populatedObservable() {
        Observable observable = new Observable();
        observable.setObservableFactAnchor(fact("PaymentRequest:PAY-1001", "payment request"));
        List<Fact> observableFacts = new ArrayList<Fact>();
        observableFacts.add(fact("CustomerAccount:CUST-2001", "customer account"));
        observableFacts.add(fact("PaymentMethod:PM-3001", "payment method"));
        observable.setObservableFacts(observableFacts);
        return observable;
    }

    private Fact fact(String id, String text) {
        Fact fact = new Fact();
        fact.setId(id);
        fact.setText(text);
        fact.setAttributes(attributes());
        fact.setMode("atomic");
        return fact;
    }

    private Set<String> attributes() {
        Set<String> attributes = new HashSet<String>();
        attributes.add("amount");
        attributes.add("currency");
        return attributes;
    }
}
