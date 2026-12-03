package io.jenkins.plugins.runtasksonagent.action;

import static io.jenkins.plugins.runtasksonagent.TestSupport.agentWith;
import static io.jenkins.plugins.runtasksonagent.TestSupport.post;
import static io.jenkins.plugins.runtasksonagent.TestSupport.projectOn;

import hudson.model.FreeStyleBuild;
import hudson.slaves.DumbSlave;
import io.jenkins.plugins.runtasksonagent.condition.NoCondition;
import java.time.Duration;
import jenkins.model.Jenkins;
import org.jenkinsci.plugins.scriptsecurity.scripts.ScriptApproval;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockAuthorizationStrategy;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class GroovyScriptActionTest {

    @AfterEach
    void restoreTimeout() {
        GroovyScriptAction.timeout = Duration.ofMinutes(60);
    }

    @Test
    void outputOfTheScriptGoesToTheBuildLog(JenkinsRule jenkins) throws Exception {
        DumbSlave agent =
                agentWith(jenkins, post(new NoCondition(), new GroovyScriptAction("println 'GROOVY_' + (40 + 2)")));

        FreeStyleBuild build = jenkins.buildAndAssertSuccess(projectOn(jenkins, agent, "echo hello"));

        jenkins.assertLogContains("GROOVY_42", build);
    }

    @Test
    void scriptThatRunsTooLongIsStopped(JenkinsRule jenkins) throws Exception {
        GroovyScriptAction.timeout = Duration.ofSeconds(2);
        DumbSlave agent = agentWith(
                jenkins,
                post(new NoCondition(), new GroovyScriptAction("Thread.sleep(120000); println 'GROOVY_LATE'")));

        FreeStyleBuild build = jenkins.buildAndAssertSuccess(projectOn(jenkins, agent, "echo hello"));

        jenkins.assertLogContains("did not finish within", build);
        jenkins.assertLogNotContains("GROOVY_LATE", build);
    }

    @Test
    void scriptRunsOnlyAfterApproval(JenkinsRule jenkins) throws Exception {
        jenkins.jenkins.setSecurityRealm(jenkins.createDummySecurityRealm());
        jenkins.jenkins.setAuthorizationStrategy(new MockAuthorizationStrategy()
                .grant(Jenkins.ADMINISTER)
                .everywhere()
                .to("admin"));
        DumbSlave agent = agentWith(jenkins, post(new NoCondition(), new GroovyScriptAction("println 'GROOVY_OK'")));
        var project = projectOn(jenkins, agent, "echo hello");

        FreeStyleBuild unapproved = jenkins.buildAndAssertSuccess(project);
        ScriptApproval.get().preapproveAll();
        FreeStyleBuild approved = jenkins.buildAndAssertSuccess(project);

        jenkins.assertLogContains("not approved yet", unapproved);
        jenkins.assertLogNotContains("GROOVY_OK", unapproved);
        jenkins.assertLogContains("GROOVY_OK", approved);
    }
}
