package ai.braineous.motion.mox;

public final class CgoGraphView {

    public static final String TITLE = "CGO Graph View";

    public static final String MONGO_URI = "mongodb://localhost:27018";

    public static final String SUPERSET_URL = "http://localhost:8099";

    public static final String SUPERSET_MONGO_URI =
            "mongodb://host.docker.internal:27018/cgo?mode=superset";

    public static final String DATABASE_NAME = "cgo-graph-now";

    public static final int DATABASE_ID = 3;

    public static final String FIELD_ATTRIBUTES = "attributes";

    public static final String FIELD_EDGE_ID = "edgeId";

    public static final String FIELD_FROM_FACT_ID = "fromFactId";

    public static final String FIELD_ID = "id";

    public static final String FIELD_MODE = "mode";

    public static final String FIELD_SCORE = "score";

    public static final String FIELD_TO_FACT_ID = "toFactId";

    private CgoGraphView() {
    }
}
