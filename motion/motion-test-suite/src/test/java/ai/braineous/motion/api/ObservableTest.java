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

public class ObservableTest {

    @Test
    public void test_1() {
        Observable observable = new Observable();

        Assertions.assertNull(observable.getObservableFactAnchor());
        Assertions.assertNull(observable.getObservableFacts());
    }

    @Test
    public void test_2() {
        Observable observable = new Observable();
        Fact observableFactAnchor = anchor();

        observable.setObservableFactAnchor(observableFactAnchor);

        Assertions.assertEquals(observableFactAnchor, observable.getObservableFactAnchor());
    }

    @Test
    public void test_3() {
        Observable observable = new Observable();
        List<Fact> observableFacts = facts();

        observable.setObservableFacts(observableFacts);

        Assertions.assertEquals(observableFacts, observable.getObservableFacts());
    }

    @Test
    public void test_4() {
        Observable observable = populatedObservable();

        String representation = observable.toString();
        Assertions.assertTrue(representation.contains("Observable"));
        Assertions.assertTrue(representation.contains("observableFactAnchor="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("text="));
        Assertions.assertTrue(representation.contains("payment request"));
        Assertions.assertTrue(representation.contains("attributes="));
        Assertions.assertTrue(representation.contains("amount"));
        Assertions.assertTrue(representation.contains("currency"));
        Assertions.assertTrue(representation.contains("mode="));
        Assertions.assertTrue(representation.contains("atomic"));
        Assertions.assertTrue(representation.contains("observableFacts="));
        Assertions.assertTrue(representation.contains("CustomerAccount:CUST-2001"));
        Assertions.assertTrue(representation.contains("customer account"));
        Assertions.assertTrue(representation.contains("PaymentMethod:PM-3001"));
        Assertions.assertTrue(representation.contains("payment method"));
    }

    @Test
    public void test_5() {
        Observable observable = populatedObservable();

        JsonObject root = JsonParser.parseString(observable.toJson()).getAsJsonObject();
        JsonObject anchor = root.getAsJsonObject("observableFactAnchor");
        JsonArray observableFacts = root.getAsJsonArray("observableFacts");

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("observableFactAnchor"));
        Assertions.assertTrue(root.has("observableFacts"));
        Assertions.assertTrue(root.get("observableFactAnchor").isJsonObject());
        Assertions.assertTrue(root.get("observableFacts").isJsonArray());
        assertFact(anchor, "PaymentRequest:PAY-1001", "payment request", "atomic");
        Assertions.assertEquals(2, observableFacts.size());
        Assertions.assertTrue(observableFacts.get(0).isJsonObject());
        Assertions.assertTrue(observableFacts.get(1).isJsonObject());
        assertFact(
                observableFacts.get(0).getAsJsonObject(),
                "CustomerAccount:CUST-2001",
                "customer account",
                "atomic");
        assertFact(
                observableFacts.get(1).getAsJsonObject(),
                "PaymentMethod:PM-3001",
                "payment method",
                "atomic");
    }

    @Test
    public void test_6() {
        Observable observable = new Observable();

        JsonObject root = JsonParser.parseString(observable.toJson()).getAsJsonObject();

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("observableFactAnchor"));
        Assertions.assertTrue(root.has("observableFacts"));
        Assertions.assertTrue(root.get("observableFactAnchor").isJsonNull());
        Assertions.assertTrue(root.get("observableFacts").isJsonNull());
    }

    @Test
    public void test_7() {
        Observable observable = new Observable();
        observable.setObservableFacts(new ArrayList<Fact>());

        JsonObject root = JsonParser.parseString(observable.toJson()).getAsJsonObject();
        JsonArray observableFacts = root.getAsJsonArray("observableFacts");

        Assertions.assertTrue(root.get("observableFacts").isJsonArray());
        Assertions.assertEquals(0, observableFacts.size());
    }

    private void assertFact(JsonObject fact, String id, String text, String mode) {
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
        Assertions.assertEquals(mode, fact.get("mode").getAsString());
    }

    private Observable populatedObservable() {
        Observable observable = new Observable();
        observable.setObservableFactAnchor(anchor());
        observable.setObservableFacts(facts());
        return observable;
    }

    private Fact anchor() {
        return fact("PaymentRequest:PAY-1001", "payment request");
    }

    private List<Fact> facts() {
        List<Fact> observableFacts = new ArrayList<Fact>();
        observableFacts.add(fact("CustomerAccount:CUST-2001", "customer account"));
        observableFacts.add(fact("PaymentMethod:PM-3001", "payment method"));
        return observableFacts;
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
