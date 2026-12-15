package ai.braineous.motion.perception.cognition;

import ai.braineous.motion.perception.model.Perception;
import io.braineous.dd.llm.orchestra.def.model.ExecutionResult;
import io.braineous.dd.llm.orchestra.def.model.Query;
import io.braineous.dd.llm.orchestra.def.model.Transaction;
import io.braineous.dd.llm.orchestra.def.model.Workflow;
import io.braineous.dd.llm.orchestra.def.service.ExecutorSPI;
import io.braineous.dd.llm.transaction.model.TxExecutionResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MutationCognitiveQueryExecutorTest {

    @Test
    public void test_1() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);
        queryStore.register("risk_v1", RISK_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        executor.txResult = new TxExecutionResult();

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");
        queryNames.add("risk_v1");

        List<String> executedSql = new ArrayList<String>();
        analyst.analyze(perception, queryNames, executedSql);

        List<Query> queries = executor.workflow.getTransaction().getQueries();
        Assertions.assertEquals(2, queries.size());
        Assertions.assertEquals("pay_v1", queries.get(0).getId());
        Assertions.assertEquals(PAY_V1_SQL, queries.get(0).getSql());
        Assertions.assertEquals("risk_v1", queries.get(1).getId());
        Assertions.assertEquals(RISK_V1_SQL, queries.get(1).getSql());
        Assertions.assertEquals(2, executedSql.size());
        Assertions.assertEquals(PAY_V1_SQL, executedSql.get(0));
        Assertions.assertEquals(RISK_V1_SQL, executedSql.get(1));
        Assertions.assertEquals(2, queryStore.getCount);
    }

    @Test
    public void test_2() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);
        queryStore.register("risk_v1", RISK_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        executor.txResult = new TxExecutionResult();

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("risk_v1");
        queryNames.add("pay_v1");

        List<String> executedSql = new ArrayList<String>();
        analyst.analyze(perception, queryNames, executedSql);

        List<String> commitOrder = executor.workflow.getTransaction().getCommitOrder();
        Assertions.assertEquals(2, commitOrder.size());
        Assertions.assertEquals("risk_v1", commitOrder.get(0));
        Assertions.assertEquals("pay_v1", commitOrder.get(1));
        Assertions.assertEquals(RISK_V1_SQL, executedSql.get(0));
        Assertions.assertEquals(PAY_V1_SQL, executedSql.get(1));
        Assertions.assertEquals(2, queryStore.getCount);
    }

    @Test
    public void test_3() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        executor.txResult = new TxExecutionResult();

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        List<String> executedSql = new ArrayList<String>();
        analyst.analyze(perception, queryNames, executedSql);

        Assertions.assertNotNull(executor.workflow);
        Transaction transaction = executor.workflow.getTransaction();
        Assertions.assertNotNull(transaction);
        Assertions.assertSame(transaction, executor.workflow.getTransaction());
        Assertions.assertEquals(1, transaction.getQueries().size());
        Assertions.assertSame(
                transaction.getQueries(),
                executor.workflow.getTransaction().getQueries());
        Assertions.assertSame(
                transaction.getCommitOrder(),
                executor.workflow.getTransaction().getCommitOrder());
    }

    @Test
    public void test_4() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        executor.txResult = new TxExecutionResult();

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        List<String> executedSql = new ArrayList<String>();
        analyst.analyze(perception, queryNames, executedSql);

        Assertions.assertEquals(1, executor.invocationCount);
        Assertions.assertEquals(PAY_V1_SQL, executedSql.get(0));
        Assertions.assertEquals(1, queryStore.getCount);
    }

    @Test
    public void test_5() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        TxExecutionResult expected = new TxExecutionResult();
        executor.txResult = expected;

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        List<String> executedSql = new ArrayList<String>();
        TxExecutionResult actual = analyst.analyze(perception, queryNames, executedSql);

        Assertions.assertSame(expected, actual);
        Assertions.assertEquals(PAY_V1_SQL, executedSql.get(0));
        Assertions.assertEquals(1, queryStore.getCount);
    }

    @Test
    public void test_6() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        executor.txResult = new TxExecutionResult();

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");

        List<String> executedSql = new ArrayList<String>();
        analyst.analyze(perception, queryNames, executedSql);

        Assertions.assertNotNull(executor.input);
        Assertions.assertSame(perception, executor.input.get("perception"));
        Assertions.assertEquals(PAY_V1_SQL, executedSql.get(0));
        Assertions.assertEquals(1, queryStore.getCount);
    }

    @Test
    public void test_7() {
        IsolatedMutationQueryStore queryStore = new IsolatedMutationQueryStore();
        queryStore.register("pay_v1", PAY_V1_SQL);
        queryStore.register("risk_v1", RISK_V1_SQL);

        IsolatedExecutor executor = new IsolatedExecutor();
        executor.txResult = new TxExecutionResult();

        MutationCognitiveQueryExecutor analyst = new MutationCognitiveQueryExecutor();
        analyst.mutationQueryStore = queryStore;
        analyst.executorSPI = executor;

        Perception perception = new Perception();
        List<String> queryNames = new ArrayList<String>();
        queryNames.add("pay_v1");
        queryNames.add("risk_v1");

        List<String> executedSql = new ArrayList<String>();
        analyst.analyze(perception, queryNames, executedSql);

        queryStore.register("pay_v1", "select changed from llm");
        queryStore.register("risk_v1", "select changed risk from llm");

        Assertions.assertEquals(2, queryStore.getCount);
        Assertions.assertEquals(PAY_V1_SQL, executedSql.get(0));
        Assertions.assertEquals(RISK_V1_SQL, executedSql.get(1));
        Assertions.assertEquals(
                PAY_V1_SQL,
                executor.workflow.getTransaction().getQueries().get(0).getSql());
        Assertions.assertEquals(
                RISK_V1_SQL,
                executor.workflow.getTransaction().getQueries().get(1).getSql());
    }

    private static final String PAY_V1_SQL =
            "select decision, reason, code "
                    + "from llm "
                    + "where factId = 'PaymentRequest:PAY-1001' "
                    + "and relatedFactIds = 'CustomerAccount:CUST-2001,"
                    + "PaymentMethod:PM-3001,"
                    + "RiskProfile:RISK-4001,"
                    + "MerchantPolicy:POL-5001' "
                    + "control intent = 'decide_payment_capture', "
                    + "action = 'determine', "
                    + "subject = 'primary_payment_request', "
                    + "decision = 'allow_capture', "
                    + "basis = 'related_system_facts', "
                    + "goal = 'decision'";

    private static final String RISK_V1_SQL =
            "select decision, reason, code "
                    + "from llm "
                    + "where factId = 'RiskProfile:RISK-4001' "
                    + "control intent = 'assess_risk', "
                    + "action = 'determine', "
                    + "subject = 'risk_profile', "
                    + "decision = 'allow_capture', "
                    + "basis = 'related_system_facts', "
                    + "goal = 'decision'";

    static class IsolatedMutationQueryStore extends MutationQueryStore {

        private Map<String, String> sqlByName = new HashMap<String, String>();
        int getCount;

        void register(String name, String sql) {
            this.sqlByName.put(name, sql);
        }

        @Override
        public String get(String name) {
            this.getCount = this.getCount + 1;
            return this.sqlByName.get(name);
        }
    }

    static class IsolatedExecutor implements ExecutorSPI {

        int invocationCount;
        Workflow workflow;
        Map<String, Object> input;
        TxExecutionResult txResult;

        @Override
        public ExecutionResult executeTransaction(
                Workflow workflow,
                Map<String, Object> input) {
            return null;
        }

        @Override
        public TxExecutionResult executeCognitiveTransaction(
                Workflow workflow,
                Map<String, Object> input) {
            this.invocationCount = this.invocationCount + 1;
            this.workflow = workflow;
            this.input = input;
            return this.txResult;
        }

        @Override
        public String getWorkflowStatus(String executionId) {
            return null;
        }
    }
}
