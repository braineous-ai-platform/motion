package ai.braineous.motion.api;

public class Intelligence extends ApiModel {

    private String analysisId;
    private String createdAt;
    private Perception perception;
    private String cognitiveQuery;
    private CognitiveResult cognitiveResult;

    public Intelligence() {
    }

    public String getAnalysisId() {
        return this.analysisId;
    }

    public void setAnalysisId(String analysisId) {
        this.analysisId = analysisId;
    }

    public String getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public Perception getPerception() {
        return this.perception;
    }

    public void setPerception(Perception perception) {
        this.perception = perception;
    }

    public String getCognitiveQuery() {
        return this.cognitiveQuery;
    }

    public void setCognitiveQuery(String cognitiveQuery) {
        this.cognitiveQuery = cognitiveQuery;
    }

    public CognitiveResult getCognitiveResult() {
        return this.cognitiveResult;
    }

    public void setCognitiveResult(CognitiveResult cognitiveResult) {
        this.cognitiveResult = cognitiveResult;
    }

    @Override
    public String toString() {
        return "Intelligence{" +
                "analysisId='" + analysisId + '\'' +
                ", createdAt='" + createdAt + '\'' +
                ", perception=" + perception +
                ", cognitiveQuery='" + cognitiveQuery + '\'' +
                ", cognitiveResult=" + cognitiveResult +
                '}';
    }
}
