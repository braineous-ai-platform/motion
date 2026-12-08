package ai.braineous.motion.api;

import java.util.List;

public class Observable extends ApiModel {

    private Fact observableFactAnchor;
    private List<Fact> observableFacts;

    public Observable() {
    }

    public Fact getObservableFactAnchor() {
        return this.observableFactAnchor;
    }

    public void setObservableFactAnchor(Fact observableFactAnchor) {
        this.observableFactAnchor = observableFactAnchor;
    }

    public List<Fact> getObservableFacts() {
        return this.observableFacts;
    }

    public void setObservableFacts(List<Fact> observableFacts) {
        this.observableFacts = observableFacts;
    }

    @Override
    public String toString() {
        return "Observable{" +
                "observableFactAnchor=" + observableFactAnchor +
                ", observableFacts=" + observableFacts +
                '}';
    }
}
