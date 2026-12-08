package ai.braineous.motion.api;

import java.util.List;

public class CognitiveResult extends ApiModel {

    private String outcome;
    private String failureReason;
    private List<QueryResult> queryResults;

    public CognitiveResult() {
    }

    public String getOutcome() {
        return this.outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public String getFailureReason() {
        return this.failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public List<QueryResult> getQueryResults() {
        return this.queryResults;
    }

    public void setQueryResults(List<QueryResult> queryResults) {
        this.queryResults = queryResults;
    }

    @Override
    public String toString() {
        return "CognitiveResult{" +
                "outcome='" + outcome + '\'' +
                ", failureReason='" + failureReason + '\'' +
                ", queryResults=" + queryResults +
                '}';
    }
}
