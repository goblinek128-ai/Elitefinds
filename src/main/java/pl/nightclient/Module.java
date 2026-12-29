package pl.nightclient;

import java.util.function.Consumer;

public final class Module {
    private final String name;
    private final String description;
    private final ModuleCategory category;
    private final boolean implemented;
    private final Consumer<Boolean> toggleAction;
    private boolean enabled;

    public Module(String name, String description, ModuleCategory category,
                  boolean implemented, Consumer<Boolean> toggleAction) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.implemented = implemented;
        this.toggleAction = toggleAction;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public ModuleCategory getCategory() { return category; }
    public boolean isImplemented() { return implemented; }
    public boolean isEnabled() { return enabled; }

    public void toggle() {
        if (implemented) setEnabled(!enabled);
    }

    public void setEnabled(boolean enabled) {
        if (!implemented || this.enabled == enabled) return;
        this.enabled = enabled;
        if (toggleAction != null) toggleAction.accept(enabled);
    }
}
