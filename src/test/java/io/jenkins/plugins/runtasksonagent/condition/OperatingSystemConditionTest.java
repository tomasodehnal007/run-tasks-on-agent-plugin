package io.jenkins.plugins.runtasksonagent.condition;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jenkins.plugins.runtasksonagent.condition.OperatingSystemCondition.OperatingSystem;
import org.junit.jupiter.api.Test;

class OperatingSystemConditionTest {

    @Test
    void unixConditionHoldsOnlyOnUnix() {
        OperatingSystemCondition unix = new OperatingSystemCondition(OperatingSystem.UNIX);

        assertTrue(unix.holdsFor(true));
        assertFalse(unix.holdsFor(false));
    }

    @Test
    void windowsConditionHoldsOnlyOnWindows() {
        OperatingSystemCondition windows = new OperatingSystemCondition(OperatingSystem.WINDOWS);

        assertTrue(windows.holdsFor(false));
        assertFalse(windows.holdsFor(true));
    }
}
