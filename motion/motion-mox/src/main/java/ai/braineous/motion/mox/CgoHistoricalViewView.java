package ai.braineous.motion.mox;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class CgoHistoricalViewView {

    public static final String NAME = "cgo_historical_view";

    public static final String SOURCE_DATABASE = "cgo";

    public static final String SOURCE_COLLECTION = "cgo_edges_observability";

    public static final String QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/cgo-historical-view.sql";

    public static final String TIME_PLACEHOLDER = "{{ t }}";

    public static final String JINJA_TIME_FILTER =
            "{% set tf = get_time_filter(strftime=\"%Y-%m-%dT%H:%M:%S.%fZ\", remove_filter=True) %}";

    public static final String JINJA_TIME_BIND =
            "{% set t = url_param(\"T\") or tf.to_expr %}";

    private CgoHistoricalViewView() {
    }

    public static String queryset() {
        return read(QUERYSET_RESOURCE);
    }

    public static String queryset(String observedAt) {
        return queryset()
                .replace(JINJA_TIME_FILTER, "")
                .replace(JINJA_TIME_BIND, "")
                .replace(TIME_PLACEHOLDER, observedAt)
                .trim();
    }

    private static String read(String resource) {
        InputStream stream = CgoHistoricalViewView.class.getResourceAsStream(resource);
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
