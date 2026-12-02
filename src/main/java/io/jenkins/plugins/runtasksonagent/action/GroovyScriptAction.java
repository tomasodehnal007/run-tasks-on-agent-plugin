package io.jenkins.plugins.runtasksonagent.action;

import hudson.AbortException;
import hudson.Extension;
import hudson.model.Computer;
import hudson.remoting.VirtualChannel;
import hudson.util.RemotingDiagnostics;
import io.jenkins.plugins.runtasksonagent.TaskContext;
import io.jenkins.plugins.runtasksonagent.TaskDescriptor;
import java.io.IOException;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import jenkins.util.SystemProperties;
import org.kohsuke.stapler.DataBoundConstructor;

/**
 * Action with a parameter: a Groovy script that runs <em>inside the agent's JVM</em> (like the
 * script console of the agent). Everything the script prints, and its result, goes into the build log.
 */
public class GroovyScriptAction extends Action {

    /**
     * The longest time a script may run; 60 minutes by default, changed by the system property
     * {@code io.jenkins.plugins.runtasksonagent.action.GroovyScriptAction.timeout} (in minutes, or with a unit such
     * as {@code 90m}).
     */
    static Duration timeout = SystemProperties.getDuration(
            GroovyScriptAction.class.getName() + ".timeout", ChronoUnit.MINUTES, Duration.ofMinutes(60));

    private final String scriptText;

    /**
     * @param scriptText the Groovy script, as typed into the form
     */
    @DataBoundConstructor
    public GroovyScriptAction(String scriptText) {
        this.scriptText = scriptText;
    }

    public String getScriptText() {
        return scriptText;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Sends the script to the agent, runs it there and writes its output into the build log. A script still
     * running after {@link #timeout} is interrupted on the agent.
     *
     * @throws AbortException if there is no connection to the agent, or the script did not finish in time
     * @throws IOException if the script cannot be sent to the agent
     * @throws InterruptedException if the thread is interrupted while waiting for the script
     */
    @Override
    public void runAction(TaskContext context) throws IOException, InterruptedException {
        VirtualChannel channel = context.launcher().getChannel();
        if (channel == null) {
            throw new AbortException("There is no channel to the agent");
        }
        Future<String> output =
                Computer.threadPoolForRemoting.submit(() -> RemotingDiagnostics.executeGroovy(scriptText, channel));
        try {
            context.listener().getLogger().print(output.get(timeout.toSeconds(), TimeUnit.SECONDS));
        } catch (TimeoutException e) {
            throw new AbortException("The Groovy script did not finish within " + timeout.toSeconds() + " seconds");
        } catch (ExecutionException e) {
            throw new IOException("The Groovy script could not be run on the agent", e.getCause());
        } finally {
            // Interrupting the call makes remoting interrupt the script on the agent too.
            output.cancel(true);
        }
    }

    @Extension(ordinal = 90)
    public static final class DescriptorImpl extends TaskDescriptor<Action> {

        @Override
        public String getDisplayName() {
            return "Run Groovy script on the agent";
        }
    }
}
