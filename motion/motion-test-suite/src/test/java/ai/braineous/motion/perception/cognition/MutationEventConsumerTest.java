package ai.braineous.motion.perception.cognition;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class MutationEventConsumerTest {

    private static final String PAYLOAD =
            "{\"mutationId\":\"mutation-event-ut-1\","
                    + "\"createdAt\":\"2026-12-10T22:16:00Z\","
                    + "\"cognitiveQuery\":\"select from llm "
                    + "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'\\n"
                    + "select from llm "
                    + "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'\"}";

    @Test
    public void test_1() {
        RecordingMutationObservabilityStore store = new RecordingMutationObservabilityStore();
        MutationEventConsumer consumer = new MutationEventConsumer();
        consumer.mutationObservabilityStore = store;

        consumer.consume(PAYLOAD);

        Assertions.assertEquals(1, store.invocationCount);
        Assertions.assertEquals(PAYLOAD, store.payload);
        Assertions.assertTrue(store.payload.contains(
                "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'"));
        Assertions.assertTrue(store.payload.contains("\\n"));
    }

    static class RecordingMutationObservabilityStore extends MutationObservabilityStore {

        int invocationCount;
        String payload;

        @Override
        public void insert(String payload) {
            this.invocationCount = this.invocationCount + 1;
            this.payload = payload;
        }
    }
}
