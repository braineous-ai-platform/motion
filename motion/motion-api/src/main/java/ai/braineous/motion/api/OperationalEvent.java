package ai.braineous.motion.api;

final class OperationalEvent {

    private final String eventId;
    private final String subjectId;
    private final String subjectType;
    private final String eventType;
    private final String originTime;
    private final String dataJson;

    OperationalEvent(
            String eventId,
            String subjectId,
            String subjectType,
            String eventType,
            String originTime,
            String dataJson) {
        this.eventId = eventId;
        this.subjectId = subjectId;
        this.subjectType = subjectType;
        this.eventType = eventType;
        this.originTime = originTime;
        this.dataJson = dataJson;
    }

    String getEventId() {
        return this.eventId;
    }

    String getSubjectId() {
        return this.subjectId;
    }

    String getSubjectType() {
        return this.subjectType;
    }

    String getEventType() {
        return this.eventType;
    }

    String getOriginTime() {
        return this.originTime;
    }

    String getDataJson() {
        return this.dataJson;
    }
}
