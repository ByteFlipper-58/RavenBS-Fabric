package xyz.ravenbs.module.setting.impl;

import com.google.gson.JsonObject;
import java.util.Locale;
import net.minecraft.client.resource.language.I18n;
import xyz.ravenbs.module.setting.Setting;

public class ModeSetting extends Setting {
    private final String[] options;
    private final String translationPrefix;
    private int input;

    public ModeSetting(String name, String[] options, int defaultInput) {
        this(name, options, defaultInput, null);
    }

    public ModeSetting(String name, String[] options, int defaultInput, String translationPrefix) {
        super(name);
        this.options = options;
        this.translationPrefix = translationPrefix;
        setInput(defaultInput);
    }

    public String[] getOptions() {
        return options;
    }

    public int getInput() {
        return input;
    }

    public void setInput(int input) {
        this.input = options.length == 0 ? 0 : Math.max(0, Math.min(input, options.length - 1));
    }

    public void cycle() {
        if (options.length == 0) {
            return;
        }
        input = (input + 1) % options.length;
    }

    public void cycleBack() {
        if (options.length == 0) {
            return;
        }
        input = (input - 1 + options.length) % options.length;
    }

    public String getLocalizedOption() {
        return getLocalizedOption(input);
    }

    public String getLocalizedOption(int index) {
        if (options.length == 0) {
            return "";
        }
        int safeIndex = Math.max(0, Math.min(index, options.length - 1));
        String raw = options[safeIndex];
        if (translationPrefix != null && !translationPrefix.isEmpty()) {
            String key = translationPrefix + "." + slug(raw) + ".name";
            if (I18n.hasTranslation(key)) {
                return I18n.translate(key);
            }
        }
        return raw;
    }

    public String getOptionTooltip() {
        return getOptionTooltip(input);
    }

    public String getOptionTooltip(int index) {
        if (options.length == 0) {
            return "";
        }
        int safeIndex = Math.max(0, Math.min(index, options.length - 1));
        String raw = options[safeIndex];
        if (translationPrefix != null && !translationPrefix.isEmpty()) {
            String key = translationPrefix + "." + slug(raw) + ".desc";
            if (I18n.hasTranslation(key)) {
                return I18n.translate(key);
            }
        }
        return super.getTooltip();
    }

    private static String slug(String value) {
        return value.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    @Override
    public void loadProfile(JsonObject data) {
        com.google.gson.JsonElement value = getProfileValue(data);
        if (value != null && value.isJsonPrimitive()) {
            setInput(value.getAsInt());
        }
    }

    @Override
    public JsonObject toJson() {
        JsonObject data = new JsonObject();
        data.addProperty(getStorageId(), input);
        return data;
    }
}
