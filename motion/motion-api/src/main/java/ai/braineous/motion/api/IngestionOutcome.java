package ai.braineous.motion.api;

public final class IngestionOutcome {

    private final int index;
    private final boolean success;
    private final String failureReason;

    public IngestionOutcome(int index, boolean success, String failureReason) {
        this.index = index;
        this.success = success;
        this.failureReason = failureReason;
    }

    public int getIndex() {
        return this.index;
    }

    public boolean isSuccess() {
        return this.success;
    }

    public String getFailureReason() {
        return this.failureReason;
    }
}
