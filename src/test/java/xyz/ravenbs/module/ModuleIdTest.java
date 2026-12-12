package xyz.ravenbs.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class ModuleIdTest {
    @Test
    void derivesStableIdsFromDisplayNames() {
        assertEquals("ravenbs:aimassist", ModuleId.fromName("AimAssist"));
        assertEquals("ravenbs:bridge_info", ModuleId.fromName("  Bridge Info  "));
        assertEquals("ravenbs:auto_clicker", ModuleId.fromName("Auto-Clicker"));
    }

    @Test
    void derivationDoesNotDependOnDefaultLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("ravenbs:indicators", ModuleId.fromName("Indicators"));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void validatesExplicitIds() {
        assertEquals("ravenbs:combat/aim_assist", ModuleId.validate("ravenbs:combat/aim_assist"));
        assertThrows(IllegalArgumentException.class, () -> ModuleId.validate("Aim Assist"));
        assertThrows(IllegalArgumentException.class, () -> ModuleId.validate("ravenbs:"));
    }

    @Test
    void rejectsNamesWithoutAnAsciiIdentifier() {
        assertThrows(IllegalArgumentException.class, () -> ModuleId.fromName("  "));
        assertThrows(IllegalArgumentException.class, () -> ModuleId.fromName("---"));
    }
}
