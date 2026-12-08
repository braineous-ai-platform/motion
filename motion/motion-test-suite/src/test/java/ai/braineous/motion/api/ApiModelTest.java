package ai.braineous.motion.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class ApiModelTest {

    @Test
    public void test_1() {
        SampleModel model = new SampleModel();
        model.setName("pay_v1");
        model.setText("select decision from llm");

        JsonObject root = JsonParser.parseString(model.toJson()).getAsJsonObject();

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("name"));
        Assertions.assertTrue(root.has("text"));
        Assertions.assertTrue(root.get("name").isJsonPrimitive());
        Assertions.assertTrue(root.get("text").isJsonPrimitive());
        Assertions.assertEquals("pay_v1", root.get("name").getAsString());
        Assertions.assertEquals("select decision from llm", root.get("text").getAsString());
    }

    @Test
    public void test_2() {
        SampleModel original = new SampleModel();

        String json = original.toJson();
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        Assertions.assertEquals(2, root.size());
        Assertions.assertTrue(root.has("name"));
        Assertions.assertTrue(root.has("text"));
        Assertions.assertTrue(root.get("name").isJsonNull());
        Assertions.assertTrue(root.get("text").isJsonNull());
    }

    @Test
    public void test_3() {
        SampleModel model = new SampleModel();
        String text = "a<b>&'c'=d";
        model.setText(text);

        String json = model.toJson();

        Assertions.assertTrue(json.contains(text));
        Assertions.assertFalse(json.contains("\\u003c"));
        Assertions.assertFalse(json.contains("\\u003e"));
        Assertions.assertFalse(json.contains("\\u0026"));
        Assertions.assertFalse(json.contains("\\u0027"));
        Assertions.assertFalse(json.contains("\\u003d"));
    }

    static class SampleModel extends ApiModel {

        private String name;
        private String text;

        public String getName() {
            return this.name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getText() {
            return this.text;
        }

        public void setText(String text) {
            this.text = text;
        }
    }
}
