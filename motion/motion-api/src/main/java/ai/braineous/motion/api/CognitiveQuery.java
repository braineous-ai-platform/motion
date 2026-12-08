package ai.braineous.motion.api;

import java.util.List;

public class CognitiveQuery extends ApiModel {

    private String factId;
    private List<String> relatedFactIds;
    private String definition;
    private String expression;

    public CognitiveQuery() {
    }

    public String getFactId() {
        return this.factId;
    }

    public void setFactId(String factId) {
        this.factId = factId;
    }

    public List<String> getRelatedFactIds() {
        return this.relatedFactIds;
    }

    public void setRelatedFactIds(List<String> relatedFactIds) {
        this.relatedFactIds = relatedFactIds;
    }

    public String getDefinition() {
        return this.definition;
    }

    public void setDefinition(String definition) {
        this.definition = definition;
    }

    public String getExpression() {
        return this.expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }

    @Override
    public String toString() {
        return "CognitiveQuery{" +
                "factId='" + factId + '\'' +
                ", relatedFactIds=" + relatedFactIds +
                ", definition='" + definition + '\'' +
                ", expression='" + expression + '\'' +
                '}';
    }
}
