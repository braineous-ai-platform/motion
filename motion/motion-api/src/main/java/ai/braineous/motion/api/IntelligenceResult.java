package ai.braineous.motion.api;

import java.util.List;

public class IntelligenceResult extends ApiModel {

    private List<Intelligence> intelligence;

    public IntelligenceResult() {
    }

    public List<Intelligence> getIntelligence() {
        return this.intelligence;
    }

    public void setIntelligence(List<Intelligence> intelligence) {
        this.intelligence = intelligence;
    }

    @Override
    public String toString() {
        return "IntelligenceResult{" +
                "intelligence=" + intelligence +
                '}';
    }
}
