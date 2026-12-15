package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SystemMutationAuditViewTest {

    private static final String APPROVED_SQL =
            "{% set definition_values = filter_values('definition', remove_filter=True) %}\n"
                    + "{% set definition = definition_values|first if definition_values else '' %}\n"
                    + "{% set tf = get_time_filter(strftime=\"%Y-%m-%dT%H:%M:%S.%fZ\", remove_filter=True) %}\n"
                    + "{% if definition and tf.from_expr and tf.to_expr %}\n"
                    + "SELECT * FROM mutation_observability.aggregate('[{"
                    + "\"$addFields\":{\"createdAtInstant\":{\"$dateFromString\":{"
                    + "\"dateString\":\"$createdAt\",\"onError\":null,\"onNull\":null}}}},"
                    + "{\"$match\":{\"$expr\":{\"$and\":["
                    + "{\"$gte\":[\"$createdAtInstant\",{\"$dateFromString\":{\"dateString\":\"{{ tf.from_expr }}\","
                    + "\"onError\":null,\"onNull\":null}}]},"
                    + "{\"$lte\":[\"$createdAtInstant\",{\"$dateFromString\":{\"dateString\":\"{{ tf.to_expr }}\","
                    + "\"onError\":null,\"onNull\":null}}]},"
                    + "{\"$gte\":[{\"$indexOfCP\":[{\"$toLower\":{\"$ifNull\":[\"$cognitiveQuery\",\"\"]}},"
                    + "{{ definition|lower|tojson }}]},0]}]}}},"
                    + "{\"$sort\":{\"createdAtInstant\":-1}},"
                    + "{\"$project\":{\"_id\":1,\"perception\":1,\"mutationId\":1,\"createdAt\":1,"
                    + "\"createdAtInstant\":1,\"cognitiveQuery\":1,\"cognitiveResultJson\":1}}]','{}')\n"
                    + "{% else %}\n"
                    + "SELECT * FROM mutation_observability.aggregate('[{"
                    + "\"$match\":{\"_id\":{\"$exists\":false}}},"
                    + "{\"$project\":{\"_id\":1,\"perception\":1,\"mutationId\":1,\"createdAt\":1,"
                    + "\"createdAtInstant\":{\"$literal\":null},\"cognitiveQuery\":1,"
                    + "\"cognitiveResultJson\":1}}]','{}')\n"
                    + "{% endif %}";

    @Test
    public void test_1() {
        Console.log("SystemMutationAuditViewTest.test_1", "approved mutation audit SQL match");
        String sql = SystemMutationAuditView.queryset();
        Console.log("SystemMutationAuditViewTest.test_1.queryset", sql);
        Assertions.assertEquals(APPROVED_SQL, sql);
        Assertions.assertEquals(SystemMutationAuditView.SOURCE_COLLECTION, "mutation_observability");
        Assertions.assertEquals(SystemMutationAuditView.SOURCE_DATABASE, "motion");
        Assertions.assertTrue(sql.indexOf("filter_values('definition', remove_filter=True)") >= 0);
        Assertions.assertTrue(sql.indexOf("filter_values('cognitiveQuery'") < 0);
        Assertions.assertTrue(sql.indexOf("$toLower") >= 0);
        Assertions.assertTrue(sql.indexOf("$indexOfCP") >= 0);
        Assertions.assertTrue(sql.indexOf("$gte") >= 0);
        Assertions.assertTrue(sql.indexOf("$lte") >= 0);
        Assertions.assertTrue(sql.indexOf("\"createdAtInstant\":-1") >= 0);
        Assertions.assertTrue(sql.indexOf("\"$sort\":{\"createdAt\":") < 0);
    }
}
