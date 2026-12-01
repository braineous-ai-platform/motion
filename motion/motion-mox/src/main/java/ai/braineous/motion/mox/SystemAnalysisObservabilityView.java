package ai.braineous.motion.mox;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class SystemAnalysisObservabilityView {

    public static final String NAME = "system_analysis_observability";

    public static final String METRICS_NAME = "system_analysis_observability_metrics";

    public static final String OVERVIEW_NAME = "system_analysis_observability_overview";

    public static final String EDGES_NAME = "system_analysis_perception_edges";

    public static final String STEP_EDGES_NAME = "system_analysis_cognitive_step_edges";

    public static final String QUERY_NAME = "system_analysis_cognitive_query";

    public static final String STEPS_NAME = "system_analysis_cognitive_steps";

    public static final String FACTS_NAME = "system_analysis_observed_facts";

    public static final String SOURCE_DATABASE = "motion";

    public static final String SOURCE_COLLECTION = "analysis_observability";

    public static final String QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-observability.sql";

    public static final String METRICS_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-observability-metrics.sql";

    public static final String OVERVIEW_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-observability-overview.sql";

    public static final String EDGES_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-perception-edges.sql";

    public static final String STEP_EDGES_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-cognitive-step-edges.sql";

    public static final String QUERY_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-cognitive-query.sql";

    public static final String STEPS_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-cognitive-steps.sql";

    public static final String FACTS_QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/system-analysis-observed-facts.sql";

    private SystemAnalysisObservabilityView() {
    }

    public static String queryset() {
        return read(QUERYSET_RESOURCE);
    }

    public static String metricsQueryset() {
        return read(METRICS_QUERYSET_RESOURCE);
    }

    public static String overviewQueryset() {
        return read(OVERVIEW_QUERYSET_RESOURCE);
    }

    public static String edgesQueryset() {
        return read(EDGES_QUERYSET_RESOURCE);
    }

    public static String stepEdgesQueryset() {
        return read(STEP_EDGES_QUERYSET_RESOURCE);
    }

    public static String queryQueryset() {
        return read(QUERY_QUERYSET_RESOURCE);
    }

    public static String stepsQueryset() {
        return read(STEPS_QUERYSET_RESOURCE);
    }

    public static String factsQueryset() {
        return read(FACTS_QUERYSET_RESOURCE);
    }

    private static String read(String resource) {
        InputStream stream = SystemAnalysisObservabilityView.class.getResourceAsStream(resource);
        if (stream == null) {
            throw new IllegalStateException("missing resource " + resource);
        }
        try {
            byte[] bytes = stream.readAllBytes();
            stream.close();
            return new String(bytes, StandardCharsets.UTF_8).trim();
        } catch (Exception exception) {
            throw new IllegalStateException("failed to read " + resource, exception);
        }
    }
}
