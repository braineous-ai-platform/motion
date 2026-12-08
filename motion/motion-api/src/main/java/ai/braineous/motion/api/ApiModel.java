package ai.braineous.motion.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

abstract class ApiModel {
    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .disableHtmlEscaping()
            .create();

    public String toJson() {
        return GSON.toJson(this);
    }
}
