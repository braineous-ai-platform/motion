package ai.braineous.motion.api;

import java.util.HashSet;
import java.util.Set;

public class Fact extends ApiModel {

    private String id;
    private String text;
    private Set<String> attributes = new HashSet<String>();
    private String mode = "atomic";

    public Fact() {
    }

    public String getId() {
        return this.id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getText() {
        return this.text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Set<String> getAttributes() {
        return this.attributes;
    }

    public void setAttributes(Set<String> attributes) {
        this.attributes = attributes;
    }

    public String getMode() {
        return this.mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    @Override
    public String toString() {
        return "Fact{" +
                "id='" + id + '\'' +
                ", text='" + text + '\'' +
                ", attributes=" + attributes +
                ", mode='" + mode + '\'' +
                '}';
    }
}
