package ai.braineous.motion.perception.cognition;

import ai.braineous.motion.perception.model.Perception;
import ai.braineous.motion.perception.model.SystemMutation;
import io.braineous.dd.llm.transaction.model.TxExecutionResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class MutationOrchestrator {

    @Inject
    MutationCognitiveQueryExecutor mutationCognitiveQueryExecutor;

    public MutationOrchestrator() {
    }

    public SystemMutation analyze(
            Perception perception,
            List<String> queryNames) {

        List<String> executedSql = new ArrayList<String>();
        TxExecutionResult txResult =
                this.mutationCognitiveQueryExecutor.analyze(
                        perception,
                        queryNames,
                        executedSql);

        SystemMutation mutation = new SystemMutation();
        mutation.setPerception(perception);
        mutation.setMutationId(UUID.randomUUID().toString());
        mutation.setCreatedAt(Instant.now().toString());
        mutation.setCognitiveQuery(executedCognitiveQuery(executedSql));

        if (txResult != null) {
            mutation.setCognitiveResultJson(txResult.toJson());
        }

        return mutation;
    }

    private static String executedCognitiveQuery(List<String> executedSql) {
        StringBuilder preserved = new StringBuilder();
        int written = 0;
        int index = 0;
        while (index < executedSql.size()) {
            String sql = executedSql.get(index);
            if (sql != null) {
                if (written > 0) {
                    preserved.append('\n');
                }
                preserved.append(sql);
                written = written + 1;
            }
            index = index + 1;
        }
        if (written == 0) {
            return null;
        }
        return preserved.toString();
    }
}
