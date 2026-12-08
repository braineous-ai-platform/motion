package ai.braineous.motion.api;

import java.util.Map;

public class ReasoningView extends ApiModel {

    private Map<String, Fact> nodes;
    private Map<String, Edge> edges;

    public ReasoningView() {
    }

    public Map<String, Fact> getNodes() {
        return this.nodes;
    }

    public void setNodes(Map<String, Fact> nodes) {
        this.nodes = nodes;
    }

    public Map<String, Edge> getEdges() {
        return this.edges;
    }

    public void setEdges(Map<String, Edge> edges) {
        this.edges = edges;
    }

    @Override
    public String toString() {
        return "ReasoningView{" +
                "nodes=" + nodes +
                ", edges=" + edges +
                '}';
    }
}
