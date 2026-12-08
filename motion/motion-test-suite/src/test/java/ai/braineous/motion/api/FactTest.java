package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

public class FactTest {

    @Test
    public void test_1() {
        Fact fact = new Fact();

        Assertions.assertNull(fact.getId());
        Assertions.assertNull(fact.getText());
        Assertions.assertNotNull(fact.getAttributes());
        Assertions.assertTrue(fact.getAttributes().isEmpty());
        Assertions.assertEquals("atomic", fact.getMode());
    }

    @Test
    public void test_2() {
        Fact fact = new Fact();

        fact.setId("PaymentRequest:PAY-1001");

        Assertions.assertEquals("PaymentRequest:PAY-1001", fact.getId());
    }

    @Test
    public void test_3() {
        Fact fact = new Fact();

        fact.setText("payment request");

        Assertions.assertEquals("payment request", fact.getText());
    }

    @Test
    public void test_4() {
        Fact fact = new Fact();
        Set<String> attributes = attributes();

        fact.setAttributes(attributes);

        Assertions.assertEquals(attributes, fact.getAttributes());
    }

    @Test
    public void test_5() {
        Fact fact = new Fact();

        fact.setMode("relational");

        Assertions.assertEquals("relational", fact.getMode());
    }

    @Test
    public void test_6() {
        Fact fact = populatedFact();

        String representation = fact.toString();
        Assertions.assertTrue(representation.contains("Fact"));
        Assertions.assertTrue(representation.contains("id="));
        Assertions.assertTrue(representation.contains("PaymentRequest:PAY-1001"));
        Assertions.assertTrue(representation.contains("text="));
        Assertions.assertTrue(representation.contains("payment request"));
        Assertions.assertTrue(representation.contains("attributes="));
        Assertions.assertTrue(representation.contains("amount"));
        Assertions.assertTrue(representation.contains("currency"));
        Assertions.assertTrue(representation.contains("mode="));
        Assertions.assertTrue(representation.contains("atomic"));
    }

    @Test
    public void test_7() {
        Fact fact = populatedFact();

        JsonObject root = JsonParser.parseString(fact.toJson()).getAsJsonObject();
        JsonArray attributes = root.getAsJsonArray("attributes");
        Set<String> serializedAttributes = new HashSet<String>();
        int index = 0;
        while (index < attributes.size()) {
            Assertions.assertTrue(attributes.get(index).isJsonPrimitive());
            serializedAttributes.add(attributes.get(index).getAsString());
            index = index + 1;
        }

        Assertions.assertEquals(4, root.size());
        Assertions.assertTrue(root.has("id"));
        Assertions.assertTrue(root.has("text"));
        Assertions.assertTrue(root.has("attributes"));
        Assertions.assertTrue(root.has("mode"));
        Assertions.assertTrue(root.get("id").isJsonPrimitive());
        Assertions.assertTrue(root.get("text").isJsonPrimitive());
        Assertions.assertTrue(root.get("attributes").isJsonArray());
        Assertions.assertTrue(root.get("mode").isJsonPrimitive());
        Assertions.assertEquals("PaymentRequest:PAY-1001", root.get("id").getAsString());
        Assertions.assertEquals("payment request", root.get("text").getAsString());
        Assertions.assertEquals(fact.getAttributes(), serializedAttributes);
        Assertions.assertEquals("atomic", root.get("mode").getAsString());
    }

    @Test
    public void test_8() {
        Fact fact = new Fact();

        JsonObject root = JsonParser.parseString(fact.toJson()).getAsJsonObject();
        JsonArray attributes = root.getAsJsonArray("attributes");

        Assertions.assertEquals(4, root.size());
        Assertions.assertTrue(root.has("id"));
        Assertions.assertTrue(root.has("text"));
        Assertions.assertTrue(root.has("attributes"));
        Assertions.assertTrue(root.has("mode"));
        Assertions.assertTrue(root.get("id").isJsonNull());
        Assertions.assertTrue(root.get("text").isJsonNull());
        Assertions.assertTrue(root.get("attributes").isJsonArray());
        Assertions.assertEquals(0, attributes.size());
        Assertions.assertTrue(root.get("mode").isJsonPrimitive());
        Assertions.assertEquals("atomic", root.get("mode").getAsString());
    }

    private Fact populatedFact() {
        Fact fact = new Fact();
        fact.setId("PaymentRequest:PAY-1001");
        fact.setText("payment request");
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
