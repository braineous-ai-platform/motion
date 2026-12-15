package ai.braineous.motion.mox;

public final class SystemMutationAudit {

    public static final String CHART_NAME = "Mutation Audit";

    public static final int DATASET_ID = 19;

    public static final int CHART_ID = 32;

    public static final String DEFINITION_FILTER_ID = "NATIVE_FILTER-MOX-MUTATION-DEFINITION";

    public static final String DEFINITION_FILTER_NAME = "Definition";

    public static final String TIME_FILTER_ID = "NATIVE_FILTER-MOX-MUTATION-TIME";

    public static final String TIME_FILTER_NAME = "Created";

    public static final int DEFINITIONS_DATASET_ID = 20;

    public static final String DEFINITIONS_DATASET_NAME = "mutation_audit_definitions";

    public static final String FIELD_DEFINITION = "definition";

    public static final int DASHBOARD_ID = 9;

    public static final String DASHBOARD_TITLE = "Mutation Audit";

    public static final String DASHBOARD_SLUG = "mutation-audit";

    public static final String STANDALONE = "1";

    public static final String LANDING_LINK =
            "[Mutation Audit](/superset/dashboard/9/?standalone=1)";

    public static final String DEFINITION_FILTER_DESCRIPTION =
            "Stored definition text. Required. Applies only to Mutation Audit.";

    public static final String TIME_FILTER_DESCRIPTION =
            "Inclusive UTC createdAt range. Required. Applies only to Mutation Audit.";

    private SystemMutationAudit() {
    }
}
