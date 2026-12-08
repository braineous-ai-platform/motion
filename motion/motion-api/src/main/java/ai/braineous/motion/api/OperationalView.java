package ai.braineous.motion.api;

import java.util.List;

public class OperationalView extends ApiModel {

    private List<Fact> observedView;

    public OperationalView() {
    }

    public List<Fact> getObservedView() {
        return this.observedView;
    }

    public void setObservedView(List<Fact> observedView) {
        this.observedView = observedView;
    }

    @Override
    public String toString() {
        return "OperationalView{" +
                "observedView=" + observedView +
                '}';
    }
}
