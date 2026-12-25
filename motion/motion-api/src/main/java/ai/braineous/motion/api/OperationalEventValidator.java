package ai.braineous.motion.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

final class OperationalEventValidator {

    OperationalEvent validate(String eventJson) {
        if (eventJson == null || eventJson.trim().isEmpty()) {
            throw new OperationalEventValidationException("event is required");
        }

        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(eventJson);
        } catch (RuntimeException exception) {
            throw new OperationalEventValidationException("event must be canonical JSON");
        }

        if (parsed == null || !parsed.isJsonObject()) {
            throw new OperationalEventValidationException("event must be a JSON object");
        }

        JsonObject root = parsed.getAsJsonObject();
        String eventId = requiredText(root, "eventId");
        String subjectId = requiredText(root, "subjectId");
        String subjectType = requiredText(root, "subjectType");
        String eventType = requiredText(root, "eventType");
        String originTime = optionalText(root, "originTime");
        String dataJson = requiredObject(root, "data");

        return new OperationalEvent(
                eventId,
                subjectId,
                subjectType,
                eventType,
                originTime,
                dataJson);
    }

    private String requiredText(JsonObject object, String fieldName) {
        if (!object.has(fieldName) || object.get(fieldName).isJsonNull()) {
            throw new OperationalEventValidationException(fieldName + " is required");
        }
        if (!object.get(fieldName).isJsonPrimitive()
                || !object.get(fieldName).getAsJsonPrimitive().isString()) {
            throw new OperationalEventValidationException(fieldName + " must be a string");
        }

        String value = object.get(fieldName).getAsString();
        if (value == null || value.trim().isEmpty()) {
            throw new OperationalEventValidationException(fieldName + " is required");
        }
        return value;
    }

    private String optionalText(JsonObject object, String fieldName) {
        if (!object.has(fieldName) || object.get(fieldName).isJsonNull()) {
            return null;
        }
        if (!object.get(fieldName).isJsonPrimitive()
                || !object.get(fieldName).getAsJsonPrimitive().isString()) {
            throw new OperationalEventValidationException(fieldName + " must be a string");
        }

        String value = object.get(fieldName).getAsString();
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value;
    }

    private String requiredObject(JsonObject object, String fieldName) {
        if (!object.has(fieldName) || object.get(fieldName).isJsonNull()) {
            throw new OperationalEventValidationException(fieldName + " is required");
        }
        if (!object.get(fieldName).isJsonObject()) {
            throw new OperationalEventValidationException(fieldName + " must be a JSON object");
        }
        return object.get(fieldName).toString();
    }
}
