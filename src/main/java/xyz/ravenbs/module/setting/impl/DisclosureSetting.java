package xyz.ravenbs.module.setting.impl;

import com.google.gson.JsonObject;

/** A temporary UI toggle. Opening a group must not change profile IDs or saved preferences. */
public final class DisclosureSetting extends ButtonSetting {
    public DisclosureSetting(String name) {
        super(name, false);
    }

    @Override
    public boolean isPersistent() {
        return false;
    }

    @Override
    public void loadProfile(JsonObject data) {
        setEnabled(false);
    }

    @Override
    public JsonObject toJson() {
        return null;
    }
}
