package ai.braineous.motion.mox;

public final class CgoHistoricalView {

    public static final String TITLE = "CGO Historical View";

    public static final String MONGO_URI = "mongodb://localhost:27017";

    public static final String SUPERSET_URL = "http://localhost:8099";

    public static final String SUPERSET_MONGO_URI =
            "mongodb://host.docker.internal:27017/cgo?mode=superset";

    public static final String DATABASE_NAME = "cgo-tm-execution-results";

    public static final int DATABASE_ID = 2;

    public static final String FIELD_EDGE_ID = "edgeId";

    public static final String FIELD_FROM_FACT_ID = "fromFactId";

    public static final String FIELD_TO_FACT_ID = "toFactId";

    public static final String FIELD_OPERATION = "operation";

    public static final String FIELD_OBSERVED_AT = "observedAt";

    private CgoHistoricalView() {
    }
}
