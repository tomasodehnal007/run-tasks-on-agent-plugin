package io.jenkins.plugins.runtasksonagent;

import hudson.model.Describable;
import hudson.model.Descriptor;
import io.jenkins.plugins.runtasksonagent.action.Action;
import io.jenkins.plugins.runtasksonagent.condition.Condition;
import java.util.List;
import jenkins.model.Jenkins;

/**
 * Base descriptor of {@link Condition}s and {@link Action}s. Besides the name shown in the dropdown it
 * says in which {@link Phase} the condition or action makes sense.
 *
 * <p>There is one class per condition or action. The dropdown on the agent's page lists only those
 * whose descriptor returns {@code true} from {@link #isApplicable(Phase)}.
 *
 * @param <T> {@link Condition} or {@link Action}
 */
public abstract class TaskDescriptor<T extends Describable<T>> extends Descriptor<T> {

    /**
     * Tells whether the condition or action is offered in the given phase. Override to restrict it.
     *
     * @param phase the phase of the entry being edited
     * @return {@code true} if it is offered in {@code phase}; by default in every phase
     */
    public boolean isApplicable(Phase phase) {
        return true;
    }

    /**
     * Tells whether the condition or action is offered on the built-in node. Override to hide it there; the
     * form applies it through {@link BuiltInNodeFilter}.
     *
     * @return {@code true} if it is offered on the built-in node; by default it is
     */
    public boolean isApplicableToBuiltInNode() {
        return true;
    }

    /**
     * Lists the registered descriptors of the given type that are offered in the given phase.
     *
     * @param <T> {@link Condition} or {@link Action}
     * @param type {@code Condition.class} or {@code Action.class}
     * @param phase the phase of the entry being edited
     * @return the descriptors to show in the dropdown; descriptors of other plugins that are not
     *     {@link TaskDescriptor}s are offered in every phase
     */
    public static <T extends Describable<T>> List<Descriptor<T>> applicableTo(Class<T> type, Phase phase) {
        return Jenkins.get().getDescriptorList(type).stream()
                .filter(descriptor -> !(descriptor instanceof TaskDescriptor<?> task) || task.isApplicable(phase))
                .toList();
    }
}
