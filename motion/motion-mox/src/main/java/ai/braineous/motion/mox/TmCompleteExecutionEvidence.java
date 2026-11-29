package ai.braineous.motion.mox;

public final class TmCompleteExecutionEvidence {

    public static final String TITLE = "TM Complete Execution Evidence";

    public static final String MONGO_URI = "mongodb://localhost:27017";

    public static final String SUPERSET_URL = "http://localhost:8099";

    public static final String SUPERSET_MONGO_URI =
            "mongodb://host.docker.internal:27017/cgo?mode=superset";

    public static final String DATABASE_NAME = "cgo-tm-execution-results";

    public static final int DATABASE_ID = 2;

    public static final String FIELD_ID = "_id";

    public static final String FIELD_DESCRIPTION = "description";

    public static final String FIELD_STEP_RESULTS = "stepResults";

    public static final String FIELD_COMMIT_ORDER = "commitOrder";

    public static final String FIELD_POLICY_REF = "policyRef";

    public static final String FIELD_GATE_RESULT = "gateResult";

    private TmCompleteExecutionEvidence() {
    }
}
