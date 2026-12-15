package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SystemMutationObservabilityViewTest {

    private static final String APPROVED_SQL =
            "SELECT * FROM mutation_observability.aggregate('[{"
                    + "\"$addFields\":{\"createdAtInstant\":{\"$dateFromString\":{"
                    + "\"dateString\":\"$createdAt\",\"onError\":null,\"onNull\":null}}}},"
                    + "{\"$sort\":{\"createdAtInstant\":-1}},"
                    + "{\"$project\":{\"_id\":1,\"perception\":1,\"mutationId\":1,"
                    + "\"createdAt\":1,\"createdAtInstant\":1,\"cognitiveQuery\":1,"
                    + "\"cognitiveResultJson\":1}}]','{}')";

    @Test
    public void test_1() {
        Console.log("SystemMutationObservabilityViewTest.test_1", "approved mutation SQL match");
        String sql = SystemMutationObservabilityView.queryset();
        Console.log("SystemMutationObservabilityViewTest.test_1.queryset", sql);
        Assertions.assertEquals(APPROVED_SQL, sql);
        Assertions.assertEquals(
                SystemMutationObservabilityView.SOURCE_COLLECTION,
                "mutation_observability");
        Assertions.assertEquals(SystemMutationObservabilityView.SOURCE_DATABASE, "motion");
        Assertions.assertTrue(sql.indexOf("$dateFromString") >= 0);
        Assertions.assertTrue(sql.indexOf("\"createdAtInstant\":-1") >= 0);
        Assertions.assertTrue(sql.indexOf("\"$sort\":{\"createdAt\":") < 0);
    }
}
