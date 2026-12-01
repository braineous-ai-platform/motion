package ai.braineous.motion.mox;

public final class TmCompleteExecutionEvidence {

    public static final String TITLE = "TM Complete Execution Evidence";

    public static final String MONGO_URI = "mongodb://localhost:27017";

    public static final String SUPERSET_URL = "http://localhost:8099";

    public static final String SUPERSET_MONGO_URI =
            "mongodb://host.docker.internal:27017/cgo?mode=superset";

    public static final String DATABASE_NAME = "cgo-tm-execution-results";

    public static final int DATABASE_ID = 2;

    public static final int DASHBOARD_ID = 6;

    public static final int SUCCESS_CHART_ID = 11;

    public static final int FAILURE_CHART_ID = 12;

    public static final int BAR_CHART_ID = 13;

    public static final String HEADING_ID = "Transaction";

    public static final String HEADING_DESCRIPTION = "Description";

    public static final String HEADING_STEP_RESULTS = "Step results";

    public static final String HEADING_COMMIT_ORDER = "Commit order";

    public static final String HEADING_POLICY_REF = "Policy";

    public static final String HEADING_GATE_RESULT = "Gate result";

    public static final String DASHBOARD_CSS =
            "\n.dashboard-header .header-controls { display: none !important; }\n"
                    + "#slice_13-controls { display: none !important; }\n"
                    + ".header-title a { pointer-events: none; cursor: default; }\n";

    public static final String FIELD_ID = "_id";

    public static final String FIELD_DESCRIPTION = "description";

    public static final String FIELD_STEP_RESULTS = "stepResults";

    public static final String FIELD_COMMIT_ORDER = "commitOrder";

    public static final String FIELD_POLICY_REF = "policyRef";

    public static final String FIELD_GATE_RESULT = "gateResult";

    private TmCompleteExecutionEvidence() {
    }
}
