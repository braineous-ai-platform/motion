package ai.braineous.motion.mox;

public final class SystemAnalysisObservability {

    public static final String TITLE = "System Analysis Observability";

    public static final String MONGO_URI = "mongodb://localhost:27018";

    public static final String SUPERSET_URL = "http://localhost:8099";

    public static final String SUPERSET_MONGO_URI =
            "mongodb://host.docker.internal:27018/motion?mode=superset";

    public static final String DATABASE_NAME = "motion-analysis-observability";

    public static final int DATABASE_ID = 4;

    public static final int EVIDENCE_DATASET_ID = 10;

    public static final int METRICS_DATASET_ID = 11;

    public static final int OVERVIEW_DATASET_ID = 12;

    public static final int EDGES_DATASET_ID = 13;

    public static final int STEP_EDGES_DATASET_ID = 14;

    public static final int QUERY_DATASET_ID = 15;

    public static final int STEPS_DATASET_ID = 16;

    public static final int FACTS_DATASET_ID = 17;

    public static final int PERCEPTION_GRAPH_CHART_ID = 19;

    public static final int EXECUTION_GRAPH_CHART_ID = 20;

    public static final int COGNITIVE_QUERY_CHART_ID = 21;

    public static final int STEP_RESULTS_CHART_ID = 22;

    public static final int OBSERVED_FACTS_CHART_ID = 23;

    public static final int COMPLETE_EVIDENCE_CHART_ID = 24;

    public static final int DASHBOARD_ID = 7;

    public static final String PERCEPTION_GRAPH_CHART_NAME = "Perception";

    public static final String EXECUTION_GRAPH_CHART_NAME = "Cognitive Commit Order";

    public static final String COGNITIVE_QUERY_CHART_NAME = "Cognitive query";

    public static final String STEP_RESULTS_CHART_NAME = "Actual Step Results";

    public static final String OBSERVED_FACTS_CHART_NAME = "Observed facts";

    public static final String COMPLETE_EVIDENCE_CHART_NAME = "Complete evidence";

    public static final String DASHBOARD_TITLE = "System Analysis Observability";

    public static final String VIZ_TABLE = "table";

    public static final String VIZ_GRAPH = "graph_chart";

    public static final String FIELD_ID = "_id";

    public static final String FIELD_PERCEPTION = "perception";

    public static final String FIELD_ANALYSIS_ID = "analysisId";

    public static final String FIELD_CREATED_AT = "createdAt";

    public static final String FIELD_COGNITIVE_QUERY = "cognitiveQuery";

    public static final String FIELD_COGNITIVE_RESULT_JSON = "cognitiveResultJson";

    public static final String FIELD_FROM_FACT_ID = "fromFactId";

    public static final String FIELD_TO_FACT_ID = "toFactId";

    public static final String FIELD_FROM_STEP = "fromStep";

    public static final String FIELD_TO_STEP = "toStep";

    public static final String FIELD_OK = "ok";

    public static final String FIELD_WHY = "why";

    public static final String FIELD_MODE = "mode";

    public static final String FIELD_TEXT = "text";

    public static final String FIELD_STEP_ID = "id";

    public static final String FIELD_OBSERVABLE_FACT_ANCHOR = "observableFactAnchor";

    public static final String METRIC_OBSERVATION_COUNT = "observation_count";

    public static final String METRIC_DISTINCT_ANALYSIS_COUNT = "distinct_analysis_count";

    public static final String NATIVE_FILTER_ID = "NATIVE_FILTER-F6-PERCEPTION";

    public static final int PAGE_LENGTH = 10;

    public static final String STANDALONE = "2";

    public static final String HEADING_ID = "Observation";

    public static final String HEADING_ANALYSIS_ID = "Analysis";

    public static final String HEADING_CREATED_AT = "Created";

    public static final String HEADING_PERCEPTION = "Perception";

    public static final String HEADING_COGNITIVE_QUERY = "Cognitive query";

    public static final String HEADING_COGNITIVE_RESULT = "Cognitive result";

    public static final String HEADING_STEP = "Step";

    public static final String HEADING_FACT = "Fact";

    public static final String HEADING_MODE = "Mode";

    public static final String DASHBOARD_CSS =
            "\n.dashboard-header .header-controls { display: none !important; }\n"
                    + ".header-title a { pointer-events: none; cursor: default; }\n";

    public static final String DASHBOARD_POSITION_JSON =
            "{\"DASHBOARD_VERSION_KEY\": \"v2\","
                    + " \"ROOT_ID\": {\"children\": [\"GRID_ID\"], \"id\": \"ROOT_ID\", \"type\": \"ROOT\"},"
                    + " \"GRID_ID\": {\"children\": [\"ROW-19\", \"ROW-20\", \"ROW-21\", \"ROW-22\", \"ROW-23\", \"ROW-24\"],"
                    + " \"id\": \"GRID_ID\", \"type\": \"GRID\"},"
                    + " \"ROW-19\": {\"children\": [\"CHART-19\"], \"id\": \"ROW-19\","
                    + " \"meta\": {\"background\": \"BACKGROUND_TRANSPARENT\"}, \"type\": \"ROW\"},"
                    + " \"CHART-19\": {\"children\": [], \"id\": \"CHART-19\","
                    + " \"meta\": {\"chartId\": 19, \"height\": 52, \"hideChartControls\": false,"
                    + " \"sliceName\": \"Perception\","
                    + " \"uuid\": \"5a2eb887-f400-494a-9167-56d3bbb63c22\", \"width\": 12}, \"type\": \"CHART\"},"
                    + " \"ROW-20\": {\"children\": [\"CHART-20\"], \"id\": \"ROW-20\","
                    + " \"meta\": {\"background\": \"BACKGROUND_TRANSPARENT\"}, \"type\": \"ROW\"},"
                    + " \"CHART-20\": {\"children\": [], \"id\": \"CHART-20\","
                    + " \"meta\": {\"chartId\": 20, \"height\": 46, \"hideChartControls\": false,"
                    + " \"sliceName\": \"Cognitive Commit Order\","
                    + " \"uuid\": \"648cdd3c-70ba-4555-af0d-6fdaf09c5f3a\", \"width\": 12}, \"type\": \"CHART\"},"
                    + " \"ROW-21\": {\"children\": [\"CHART-21\"], \"id\": \"ROW-21\","
                    + " \"meta\": {\"background\": \"BACKGROUND_TRANSPARENT\"}, \"type\": \"ROW\"},"
                    + " \"CHART-21\": {\"children\": [], \"id\": \"CHART-21\","
                    + " \"meta\": {\"chartId\": 21, \"height\": 26, \"hideChartControls\": false,"
                    + " \"sliceName\": \"Cognitive query\","
                    + " \"uuid\": \"8002ac53-48c3-4767-8f8a-ba612320397f\", \"width\": 12}, \"type\": \"CHART\"},"
                    + " \"ROW-22\": {\"children\": [\"CHART-22\"], \"id\": \"ROW-22\","
                    + " \"meta\": {\"background\": \"BACKGROUND_TRANSPARENT\"}, \"type\": \"ROW\"},"
                    + " \"CHART-22\": {\"children\": [], \"id\": \"CHART-22\","
                    + " \"meta\": {\"chartId\": 22, \"height\": 30, \"hideChartControls\": false,"
                    + " \"sliceName\": \"Actual Step Results\","
                    + " \"uuid\": \"2b76f1ac-ae9c-49c9-b265-e530400f7a19\", \"width\": 12}, \"type\": \"CHART\"},"
                    + " \"ROW-23\": {\"children\": [\"CHART-23\"], \"id\": \"ROW-23\","
                    + " \"meta\": {\"background\": \"BACKGROUND_TRANSPARENT\"}, \"type\": \"ROW\"},"
                    + " \"CHART-23\": {\"children\": [], \"id\": \"CHART-23\","
                    + " \"meta\": {\"chartId\": 23, \"height\": 44, \"hideChartControls\": false,"
                    + " \"sliceName\": \"Observed facts\","
                    + " \"uuid\": \"3d45d6cb-92be-48ca-8c34-e368f9af30fb\", \"width\": 12}, \"type\": \"CHART\"},"
                    + " \"ROW-24\": {\"children\": [\"CHART-24\"], \"id\": \"ROW-24\","
                    + " \"meta\": {\"background\": \"BACKGROUND_TRANSPARENT\"}, \"type\": \"ROW\"},"
                    + " \"CHART-24\": {\"children\": [], \"id\": \"CHART-24\","
                    + " \"meta\": {\"chartId\": 24, \"height\": 28, \"hideChartControls\": false,"
                    + " \"sliceName\": \"Complete evidence\","
                    + " \"uuid\": \"a06206da-7ae9-4e8e-b094-71e1373ab23a\", \"width\": 12}, \"type\": \"CHART\"}}";

    private SystemAnalysisObservability() {
    }

    public static String dashboardUrl() {
        return SUPERSET_URL
                + "/superset/dashboard/"
                + DASHBOARD_ID
                + "/?standalone="
                + STANDALONE;
    }
}
