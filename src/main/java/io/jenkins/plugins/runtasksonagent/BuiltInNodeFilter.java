package io.jenkins.plugins.runtasksonagent;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Descriptor;
import hudson.model.DescriptorVisibilityFilter;
import jenkins.model.Jenkins;

/**
 * Hides the conditions and actions that are not offered on the built-in node from its configuration page (see
 * {@link TaskDescriptor#isApplicableToBuiltInNode()}).
 */
@Extension
public final class BuiltInNodeFilter extends DescriptorVisibilityFilter {

    @Override
    public boolean filter(@CheckForNull Object context, @NonNull Descriptor descriptor) {
        return !(context instanceof Jenkins.MasterComputer
                && descriptor instanceof TaskDescriptor<?> task
                && !task.isApplicableToBuiltInNode());
    }
}
