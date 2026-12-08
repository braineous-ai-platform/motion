package ai.braineous.motion.api;

public class QueryResult extends ApiModel {

    private String stepId;
    private String response;
    private boolean ok;
    private String failureReason;
    private String failureDetails;

    public QueryResult() {
    }

    public String getStepId() {
        return this.stepId;
    }

    public void setStepId(String stepId) {
        this.stepId = stepId;
    }

    public String getResponse() {
        return this.response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public boolean isOk() {
        return this.ok;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public String getFailureReason() {
        return this.failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getFailureDetails() {
        return this.failureDetails;
    }

    public void setFailureDetails(String failureDetails) {
        this.failureDetails = failureDetails;
    }

    @Override
    public String toString() {
        return "QueryResult{" +
                "stepId='" + stepId + '\'' +
                ", response='" + response + '\'' +
                ", ok=" + ok +
                ", failureReason='" + failureReason + '\'' +
                ", failureDetails='" + failureDetails + '\'' +
                '}';
    }
}
