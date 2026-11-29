package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TmCompleteExecutionEvidenceViewTest {

    private static final String APPROVED_SQL =
            "SELECT * FROM tm.aggregate('[{"
                    + "\"$project\":{\"_id\":1,\"description\":1,\"stepResults\":1,"
                    + "\"commitOrder\":1,\"policyRef\":1,\"gateResult\":1}},"
                    + "{\"$sort\":{\"_id\":1}}]','{}')";

    @Test
    public void test_1() {
        Console.log("TmCompleteExecutionEvidenceViewTest.test_1", TmCompleteExecutionEvidenceView.QUERYSET_RESOURCE);

        String sql = TmCompleteExecutionEvidenceView.queryset();

        Console.log("TmCompleteExecutionEvidenceViewTest.test_1.queryset", sql);
        Assertions.assertNotNull(sql);
        Assertions.assertFalse(sql.isEmpty());
    }

    @Test
    public void test_2() {
        Console.log("TmCompleteExecutionEvidenceViewTest.test_2", "approved SQL match");

        String sql = TmCompleteExecutionEvidenceView.queryset();

        Console.log("TmCompleteExecutionEvidenceViewTest.test_2.queryset", sql);
        Assertions.assertEquals(APPROVED_SQL, sql);
    }
}
