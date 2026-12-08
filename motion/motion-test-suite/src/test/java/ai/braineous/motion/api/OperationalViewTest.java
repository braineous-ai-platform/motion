package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OperationalViewTest {

    @Test
    public void test_1() {
        OperationalView operationalView = new OperationalView();

        Assertions.assertNull(operationalView.getObservedView());
    }

    @Test
    public void test_2() {
        OperationalView operationalView = new OperationalView();
        List<Fact> observedView = facts();

        operationalView.setObservedView(observedView);

        Assertions.assertEquals(observedView, operationalView.getObservedView());
    }

    @Test
    public void test_3() {
        OperationalView operationalView = populatedOperationalView();

        String representation = operationalView.toString();
        Assertions.assertTrue(representation.contains("OperationalView"));
        Assertions.assertTrue(representation.contains("observedView="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("payment request"));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("customer account"));
        Assertions.assertTrue(representation.contains("text="));
        Assertions.assertTrue(representation.contains("attributes="));
        Assertions.assertTrue(representation.contains("amount"));
        Assertions.assertTrue(representation.contains("currency"));
        Assertions.assertTrue(representation.contains("mode="));
        Assertions.assertTrue(representation.contains("atomic"));
    }

    @Test
    public void test_4() {
        OperationalView operationalView = populatedOperationalView();

        JsonObject root = JsonParser.parseString(operationalView.toJson()).getAsJsonObject();
        JsonArray observedView = root.getAsJsonArray("observedView");

        Assertions.assertEquals(1, root.size());
        Assertions.assertTrue(root.has("observedView"));
        Assertions.assertEquals(Set.of("observedView"), root.keySet());
        Assertions.assertTrue(root.get("observedView").isJsonArray());
        Assertions.assertEquals(2, observedView.size());
        Assertions.assertTrue(observedView.get(0).isJsonObject());
        Assertions.assertTrue(observedView.get(1).isJsonObject());
        assertFact(
                observedView.get(0).getAsJsonObject(),
                "PaymentRequest:PAY-1001",
                "payment request");
        assertFact(
                observedView.get(1).getAsJsonObject(),
                "CustomerAccount:CUST-2001",
                "customer account");
    }

    @Test
    public void test_5() {
        OperationalView operationalView = new OperationalView();

        JsonObject root = JsonParser.parseString(operationalView.toJson()).getAsJsonObject();

        Assertions.assertEquals(1, root.size());
        Assertions.assertTrue(root.has("observedView"));
        Assertions.assertEquals(Set.of("observedView"), root.keySet());
        Assertions.assertTrue(root.get("observedView").isJsonNull());
    }

    @Test
    public void test_6() {
        OperationalView operationalView = new OperationalView();
        operationalView.setObservedView(new ArrayList<Fact>());

        JsonObject root = JsonParser.parseString(operationalView.toJson()).getAsJsonObject();
        JsonArray observedView = root.getAsJsonArray("observedView");

        Assertions.assertEquals(1, root.size());
        Assertions.assertTrue(root.has("observedView"));
        Assertions.assertEquals(Set.of("observedView"), root.keySet());
        Assertions.assertTrue(root.get("observedView").isJsonArray());
        Assertions.assertEquals(0, observedView.size());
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

        Assertions.assertEquals(4, fact.size());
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
        Assertions.assertEquals("atomic", fact.get("mode").getAsString());
    }

    private OperationalView populatedOperationalView() {
        OperationalView operationalView = new OperationalView();
        operationalView.setObservedView(facts());
        return operationalView;
    }

    private List<Fact> facts() {
        List<Fact> observedView = new ArrayList<Fact>();
        observedView.add(fact("PaymentRequest:PAY-1001", "payment request"));
        observedView.add(fact("CustomerAccount:CUST-2001", "customer account"));
        return observedView;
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
