package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class CgoChangeExplorerViewTest {

    private static final String APPROVED_SQL =
            "SELECT * FROM cgo_edges_observability.aggregate('[{"
                    + "\"$match\":{\"operation\":{\"$in\":[\"ADD\",\"UPDATE\",\"REMOVE\"]}}},"
                    + "{\"$project\":{\"_id\":0,\"edgeId\":1,\"fromFactId\":1,\"toFactId\":1,"
                    + "\"operation\":1,\"observedAt\":1}},"
                    + "{\"$sort\":{\"observedAt\":-1,\"edgeId\":-1}},"
                    + "{\"$limit\":10000}]','{}')";

    @Test
    public void test_1() {
        Console.log("CgoChangeExplorerViewTest.test_1", CgoChangeExplorerView.QUERYSET_RESOURCE);

        String sql = CgoChangeExplorerView.queryset();

        Console.log("CgoChangeExplorerViewTest.test_1.queryset", sql);
        Assertions.assertNotNull(sql);
        Assertions.assertFalse(sql.isEmpty());
    }

    @Test
    public void test_2() {
        Console.log("CgoChangeExplorerViewTest.test_2", "approved SQL match");

        String sql = CgoChangeExplorerView.queryset();

        Console.log("CgoChangeExplorerViewTest.test_2.queryset", sql);
        Assertions.assertEquals(APPROVED_SQL, sql);
    }
}
