package ai.braineous.motion.mox;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class SystemMutationAuditDefinitionsView {

    public static final String NAME = "mutation_audit_definitions";

    public static final String SOURCE_DATABASE = "motion";

    public static final String SOURCE_COLLECTION = "mutation_observability";

    public static final String QUERYSET_RESOURCE =
            "/ai/braineous/motion/mox/mutation-audit-definitions.sql";

    private SystemMutationAuditDefinitionsView() {
    }

    public static String queryset() {
        InputStream stream = SystemMutationAuditDefinitionsView.class.getResourceAsStream(QUERYSET_RESOURCE);
        if (stream == null) {
            throw new IllegalStateException("missing resource " + QUERYSET_RESOURCE);
        }
        try {
            byte[] bytes = stream.readAllBytes();
            stream.close();
            return new String(bytes, StandardCharsets.UTF_8).trim();
        } catch (Exception exception) {
            throw new IllegalStateException("failed to read " + QUERYSET_RESOURCE, exception);
        }
    }
}
