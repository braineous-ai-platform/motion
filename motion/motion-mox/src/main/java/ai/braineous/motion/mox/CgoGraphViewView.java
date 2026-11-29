package ai.braineous.motion.mox;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class CgoGraphViewView {

    public static final String NAME = "cgo_graph_view";

    public static final String SOURCE_DATABASE = "cgo";

    public static final String SOURCE_COLLECTION = "cgo_edges";

    public static final String QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/cgo-graph-view.sql";

    private CgoGraphViewView() {
    }

    public static String queryset() {
        return read(QUERYSET_RESOURCE);
    }

    private static String read(String resource) {
        InputStream stream = CgoGraphViewView.class.getResourceAsStream(resource);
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
