package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SystemMutationAuditDefinitionsViewTest {

    @Test
    public void test_1() {
        Console.log("SystemMutationAuditDefinitionsViewTest.test_1", "approved definition list SQL");
        String quote = "\\" + "u0027";
        String regex = "(?:^|[^A-Za-z0-9_])definition\\\\s*=\\\\s*"
                + quote
                + "([^"
                + quote
                + "]*)"
                + quote;
        String approved = "SELECT * FROM mutation_observability.aggregate('["
                + "{\"$match\":{\"cognitiveQuery\":{\"$type\":\"string\"}}},"
                + "{\"$project\":{\"matches\":{\"$regexFindAll\":{\"input\":\"$cognitiveQuery\","
                + "\"regex\":\"" + regex + "\",\"options\":\"i\"}}}},"
                + "{\"$unwind\":\"$matches\"},"
                + "{\"$project\":{\"definition\":{\"$trim\":{\"input\":{\"$arrayElemAt\":[\"$matches.captures\",0]}}}}},"
                + "{\"$match\":{\"definition\":{\"$nin\":[null,\"\"]}}},"
                + "{\"$group\":{\"_id\":\"$definition\"}},"
                + "{\"$project\":{\"_id\":0,\"definition\":\"$_id\"}},"
                + "{\"$sort\":{\"definition\":1}}]','{}')";
        String sql = SystemMutationAuditDefinitionsView.queryset();
        Console.log("SystemMutationAuditDefinitionsViewTest.test_1.queryset", sql);
        Assertions.assertEquals(approved, sql);
        Assertions.assertEquals(SystemMutationAudit.DEFINITIONS_DATASET_NAME, SystemMutationAuditDefinitionsView.NAME);
        Assertions.assertEquals("mutation_observability", SystemMutationAuditDefinitionsView.SOURCE_COLLECTION);
        Assertions.assertEquals("motion", SystemMutationAuditDefinitionsView.SOURCE_DATABASE);
        int pipelineStart = sql.indexOf("aggregate('") + "aggregate('".length();
        int pipelineEnd = sql.lastIndexOf("','{}')");
        Assertions.assertTrue(sql.substring(pipelineStart, pipelineEnd).indexOf('\'') < 0, "pipeline quote");
        Assertions.assertTrue(sql.indexOf("$regexFindAll") >= 0);
        Assertions.assertTrue(sql.indexOf("$trim") >= 0);
        Assertions.assertTrue(sql.indexOf("\"definition\":1") >= 0);
        Assertions.assertTrue(sql.indexOf("filter_values(") < 0);
    }
}
