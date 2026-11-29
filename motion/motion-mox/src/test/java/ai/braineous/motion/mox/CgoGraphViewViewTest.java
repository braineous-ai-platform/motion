package ai.braineous.motion.mox;

import ai.braineous.rag.prompt.observe.Console;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class CgoGraphViewViewTest {

    private static final String APPROVED_SQL =
            "SELECT * FROM cgo_edges.aggregate('[{"
                    + "\"$project\":{\"_id\":0,\"attributes\":1,\"edgeId\":1,\"fromFactId\":1,"
                    + "\"id\":1,\"mode\":1,\"score\":1,\"toFactId\":1}},"
                    + "{\"$sort\":{\"edgeId\":1}}]','{}')";

    @Test
    public void test_1() {
        Console.log("CgoGraphViewViewTest.test_1", CgoGraphViewView.QUERYSET_RESOURCE);

        String sql = CgoGraphViewView.queryset();

        Console.log("CgoGraphViewViewTest.test_1.queryset", sql);
        Assertions.assertNotNull(sql);
        Assertions.assertFalse(sql.isEmpty());
    }

    @Test
    public void test_2() {
        Console.log("CgoGraphViewViewTest.test_2", "approved SQL match");

        String sql = CgoGraphViewView.queryset();

        Console.log("CgoGraphViewViewTest.test_2.queryset", sql);
        Assertions.assertEquals(APPROVED_SQL, sql);
    }
}
