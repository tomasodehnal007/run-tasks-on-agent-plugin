package io.jenkins.plugins.runtasksonagent.condition;

import hudson.Extension;
import io.jenkins.plugins.runtasksonagent.TaskContext;
import io.jenkins.plugins.runtasksonagent.TaskDescriptor;
import org.kohsuke.stapler.DataBoundConstructor;

/** Condition that holds when the agent runs on the chosen operating system. */
public class OperatingSystemCondition extends Condition {

    /** Operating systems as Jenkins tells them apart. */
    public enum OperatingSystem {
        UNIX("Unix (Linux, macOS, …)"),
        WINDOWS("Windows");

        private final String displayName;

        OperatingSystem(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final OperatingSystem system;

    /**
     * @param system the operating system the agent must run on
     */
    @DataBoundConstructor
    public OperatingSystemCondition(OperatingSystem system) {
        this.system = system;
    }

    public OperatingSystem getSystem() {
        return system;
    }

    /**
     * Decides whether an agent of the given kind runs the chosen operating system.
     *
     * @param unix {@code true} if the agent runs on a Unix-like system
     * @return {@code true} if the agent runs the chosen operating system
     */
    public boolean holdsFor(boolean unix) {
        return (system == OperatingSystem.UNIX) == unix;
    }

    @Override
    public boolean conditionPasses(TaskContext context) {
        return holdsFor(context.launcher().isUnix());
    }

    @Extension(ordinal = 65)
    public static final class DescriptorImpl extends TaskDescriptor<Condition> {

        @Override
        public String getDisplayName() {
            return "Agent's operating system";
        }
    }
}
