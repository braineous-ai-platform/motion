package ai.braineous.motion.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class CanonicalEventValidator {

    CanonicalEvent validate(String eventJson) {
        if (eventJson == null || eventJson.trim().isEmpty()) {
            throw new CanonicalEventValidationException("event is required");
        }

        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(eventJson);
        } catch (RuntimeException exception) {
            throw new CanonicalEventValidationException("event must be canonical JSON");
        }

        if (parsed == null || !parsed.isJsonObject()) {
            throw new CanonicalEventValidationException("event must be a JSON object");
        }

        JsonObject root = parsed.getAsJsonObject();
        if (!root.has("facts") || root.get("facts").isJsonNull()) {
            throw new CanonicalEventValidationException("facts is mandatory");
        }
        if (!root.get("facts").isJsonArray()) {
            throw new CanonicalEventValidationException("facts must be an array");
        }

        JsonArray factsArray = root.getAsJsonArray("facts");
        if (factsArray.size() == 0) {
            throw new CanonicalEventValidationException("facts must be a non-empty array");
        }

        List<CanonicalEvent.CanonicalFact> facts = new ArrayList<CanonicalEvent.CanonicalFact>();
        Set<String> factIds = new HashSet<String>();
        int factIndex = 0;
        while (factIndex < factsArray.size()) {
            JsonElement factElement = factsArray.get(factIndex);
            if (factElement == null || !factElement.isJsonObject()) {
                throw new CanonicalEventValidationException(
                        "facts[" + factIndex + "] must be a JSON object");
            }

            JsonObject factObject = factElement.getAsJsonObject();
            String factId = requiredText(factObject, "id", "facts[" + factIndex + "].id");
            if (!factObject.has("data") || factObject.get("data").isJsonNull()) {
                throw new CanonicalEventValidationException(
                        "facts[" + factIndex + "].data is required");
            }
            if (!factObject.get("data").isJsonObject()) {
                throw new CanonicalEventValidationException(
                        "facts[" + factIndex + "].data must be a JSON object");
            }
            if (!factIds.add(factId)) {
                throw new CanonicalEventValidationException(
                        "duplicate fact id: " + factId);
            }

            facts.add(new CanonicalEvent.CanonicalFact(
                    factId,
                    factObject.get("data").toString()));
            factIndex = factIndex + 1;
        }

        List<CanonicalEvent.CanonicalRelationship> relationships =
                new ArrayList<CanonicalEvent.CanonicalRelationship>();
        if (root.has("relationships") && !root.get("relationships").isJsonNull()) {
            if (!root.get("relationships").isJsonArray()) {
                throw new CanonicalEventValidationException("relationships must be an array");
            }

            JsonArray relationshipArray = root.getAsJsonArray("relationships");
            Set<String> relationshipIds = new HashSet<String>();
            int relationshipIndex = 0;
            while (relationshipIndex < relationshipArray.size()) {
                JsonElement relationshipElement = relationshipArray.get(relationshipIndex);
                if (relationshipElement == null || !relationshipElement.isJsonObject()) {
                    throw new CanonicalEventValidationException(
                            "relationships[" + relationshipIndex + "] must be a JSON object");
                }

                JsonObject relationshipObject = relationshipElement.getAsJsonObject();
                String relationshipId = requiredText(
                        relationshipObject,
                        "id",
                        "relationships[" + relationshipIndex + "].id");
                String fromFactId = requiredText(
                        relationshipObject,
                        "fromFactId",
                        "relationships[" + relationshipIndex + "].fromFactId");
                String toFactId = requiredText(
                        relationshipObject,
                        "toFactId",
                        "relationships[" + relationshipIndex + "].toFactId");

                if (!factIds.contains(fromFactId) || !factIds.contains(toFactId)) {
                    throw new CanonicalEventValidationException(
                            "relationship endpoints must exist within the same event facts array");
                }
                if (!relationshipIds.add(relationshipId)) {
                    throw new CanonicalEventValidationException(
                            "duplicate relationship id: " + relationshipId);
                }

                relationships.add(new CanonicalEvent.CanonicalRelationship(
                        relationshipId,
                        fromFactId,
                        toFactId));
                relationshipIndex = relationshipIndex + 1;
            }
        }

        return new CanonicalEvent(eventJson, facts, relationships);
    }

    private String requiredText(JsonObject object, String fieldName, String path) {
        if (!object.has(fieldName) || object.get(fieldName).isJsonNull()) {
            throw new CanonicalEventValidationException(path + " is required");
        }
        if (!object.get(fieldName).isJsonPrimitive()
                || !object.get(fieldName).getAsJsonPrimitive().isString()) {
            throw new CanonicalEventValidationException(path + " must be a string");
        }

        String value = object.get(fieldName).getAsString();
        if (value == null || value.trim().isEmpty()) {
            throw new CanonicalEventValidationException(path + " is required");
        }
        return value;
    }
}
