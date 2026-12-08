package ai.braineous.motion.api;

public class Perception extends ApiModel {

    private Observable observable;
    private ReasoningView reasoningView;

    public Perception() {
    }

    public Observable getObservable() {
        return this.observable;
    }

    public void setObservable(Observable observable) {
        this.observable = observable;
    }

    public ReasoningView getReasoningView() {
        return this.reasoningView;
    }

    public void setReasoningView(ReasoningView reasoningView) {
        this.reasoningView = reasoningView;
    }

    @Override
    public String toString() {
        return "Perception{" +
                "observable=" + observable +
                ", reasoningView=" + reasoningView +
                '}';
    }
}
