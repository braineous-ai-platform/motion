package ai.braineous.motion.api;

interface MotionEventPublisher {

    void publish(String eventId, String motionEventJson);

    void close();
}
