package ai.braineous.motion.api;

public class Edge extends Fact {

    private String fromFactId;
    private String toFactId;
    private double score;

    public Edge() {
    }

    public String getFromFactId() {
        return this.fromFactId;
    }

    public void setFromFactId(String fromFactId) {
        this.fromFactId = fromFactId;
    }

    public String getToFactId() {
        return this.toFactId;
    }

    public void setToFactId(String toFactId) {
        this.toFactId = toFactId;
    }

    public double getScore() {
        return this.score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    @Override
    public String toString() {
        return "Edge{" +
                "fromFactId='" + fromFactId + '\'' +
                ", toFactId='" + toFactId + '\'' +
                ", score=" + score +
                '}';
    }
}
