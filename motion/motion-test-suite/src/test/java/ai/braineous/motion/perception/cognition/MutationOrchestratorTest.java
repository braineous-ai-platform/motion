package ai.braineous.motion.perception.cognition;

import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemMutation;
import io.braineous.dd.llm.transaction.model.TxExecutionResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class MutationOrchestratorTest {

    @Test
    public void test_1() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = new TxExecutionResult();

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        orchestrator.analyze(perception, queryNames);

        Assertions.assertSame(perception, analyst.perception);
        Assertions.assertSame(queryNames, analyst.queryNames);
    }

    @Test
    public void test_2() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = new TxExecutionResult();

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        orchestrator.analyze(perception, queryNames);

        Assertions.assertEquals(1, analyst.invocationCount);
    }

    @Test
    public void test_3() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = new TxExecutionResult();

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertNotNull(mutation);
        Assertions.assertSame(perception, mutation.getPerception());
    }

    @Test
    public void test_4() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        TxExecutionResult txResult = new TxExecutionResult();
        analyst.txResult = txResult;

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertNotNull(mutation.getMutationId());
        Assertions.assertFalse(mutation.getMutationId().trim().isEmpty());
        assertUtcInstant(mutation.getCreatedAt());
    }

    @Test
    public void test_5() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        TxExecutionResult txResult = new TxExecutionResult();
        txResult.setDescription("DD-LLM-QUERY1");
        analyst.txResult = txResult;

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertEquals(
                txResult.toJson(),
                mutation.getCognitiveResultJson());
        Assertions.assertTrue(
                mutation.getCognitiveResultJson().contains("DD-LLM-QUERY1"));
    }

    @Test
    public void test_6() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = null;

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertNotNull(mutation);
        Assertions.assertSame(perception, mutation.getPerception());
        Assertions.assertNotNull(mutation.getMutationId());
        Assertions.assertFalse(mutation.getMutationId().trim().isEmpty());
        Assertions.assertNull(mutation.getCognitiveResultJson());
        Assertions.assertNull(mutation.getCognitiveQuery());
        assertUtcInstant(mutation.getCreatedAt());
    }

    @Test
    public void test_7() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = new TxExecutionResult();
        analyst.capturedSql.add(PAY_SQL);

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertEquals(PAY_SQL, mutation.getCognitiveQuery());
        Assertions.assertTrue(mutation.getCognitiveQuery().contains(DEFINITION));
    }

    @Test
    public void test_8() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = new TxExecutionResult();
        analyst.capturedSql.add(Z_SQL);
        analyst.capturedSql.add(A_SQL);

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("z_query");
        queryNames.add("a_query");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertEquals(Z_SQL + "\n" + A_SQL, mutation.getCognitiveQuery());
        Assertions.assertTrue(mutation.getCognitiveQuery().startsWith(Z_SQL));
        Assertions.assertTrue(mutation.getCognitiveQuery().contains(DEFINITION));
    }

    @Test
    public void test_9() {
        IsolatedMutationCognitiveQueryExecutor analyst =
                new IsolatedMutationCognitiveQueryExecutor();
        analyst.txResult = null;
        analyst.capturedSql.add(PAY_SQL);
        analyst.capturedSql.add(null);
        analyst.capturedSql.add(RISK_SQL);

        MutationOrchestrator orchestrator = new MutationOrchestrator();
        orchestrator.mutationCognitiveQueryExecutor = analyst;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");
        queryNames.add("missing");
        queryNames.add("risk_v1");

        SystemMutation mutation = orchestrator.analyze(perception, queryNames);

        Assertions.assertNull(mutation.getCognitiveResultJson());
        Assertions.assertEquals(PAY_SQL + "\n" + RISK_SQL, mutation.getCognitiveQuery());
        assertUtcInstant(mutation.getCreatedAt());
    }

    private static void assertUtcInstant(String createdAt) {
        Assertions.assertNotNull(createdAt);
        Instant parsed = Instant.parse(createdAt);
        Assertions.assertEquals(parsed.toString(), createdAt);
    }

    static class IsolatedMutationCognitiveQueryExecutor
            extends MutationCognitiveQueryExecutor {

        int invocationCount;
        Perception perception;
        List<String> queryNames;
        List<String> executedSql;
        List<String> capturedSql = new ArrayList<String>();
        TxExecutionResult txResult;

        @Override
        public TxExecutionResult analyze(
                Perception perception,
                List<String> queryNames,
                List<String> executedSql) {
            this.invocationCount = this.invocationCount + 1;
            this.perception = perception;
            this.queryNames = queryNames;
            this.executedSql = executedSql;
            int index = 0;
            while (index < this.capturedSql.size()) {
                executedSql.add(this.capturedSql.get(index));
                index = index + 1;
            }
            return this.txResult;
        }
    }

    private static final String DEFINITION =
            "definition = 'When the expression is true, the result is success. Otherwise, the result is fail.'";

    private static final String PAY_SQL =
            "select from llm "
                    + "where factId = 'PaymentRequest:PAY-1001' "
                    + DEFINITION;

    private static final String RISK_SQL =
            "select from llm "
                    + "where factId = 'RiskProfile:RISK-4001' "
                    + DEFINITION;

    private static final String Z_SQL =
            "select from llm where factId = 'Z' " + DEFINITION;

    private static final String A_SQL =
            "select from llm where factId = 'A' " + DEFINITION;
}
