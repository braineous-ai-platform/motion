package ai.braineous.motion.perception.cognition;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class MutationEventConsumer {

    @Inject
    MutationObservabilityStore mutationObservabilityStore;

    @Incoming("mutation-event-in")
    public void consume(String payload) {
        this.mutationObservabilityStore.insert(payload);
    }
}
