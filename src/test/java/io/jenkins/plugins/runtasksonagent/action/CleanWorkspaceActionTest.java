package io.jenkins.plugins.runtasksonagent.action;

import static io.jenkins.plugins.runtasksonagent.TestSupport.localContext;
import static io.jenkins.plugins.runtasksonagent.TestSupport.pre;
import static io.jenkins.plugins.runtasksonagent.TestSupport.projectOn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.slaves.DumbSlave;
import io.jenkins.plugins.runtasksonagent.NodePropertyImpl;
import io.jenkins.plugins.runtasksonagent.condition.NoCondition;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

class CleanWorkspaceActionTest {

    @TempDir
    Path workspace;

    @Test
    void deletesEverythingInTheWorkspaceButKeepsTheDirectory() throws Exception {
        Files.writeString(workspace.resolve("file.txt"), "x");
        Files.createDirectories(workspace.resolve("sub/dir"));

        new CleanWorkspaceAction().runAction(localContext(workspace, new ByteArrayOutputStream()));

        assertTrue(Files.isDirectory(workspace));
        try (var content = Files.list(workspace)) {
            assertEquals(0, content.count());
        }
    }

    @Test
    @WithJenkins
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "the build steps use sh")
    void cleansTheWorkspaceLeftByThePreviousBuildBeforeTheBuild(JenkinsRule jenkins) throws Exception {
        FreeStyleProject project =
                projectOn(jenkins, agentWithTwoExecutors(jenkins), "test ! -f leftover; touch leftover");

        jenkins.buildAndAssertSuccess(project);
        // fails if the leftover of the first build was not cleaned
        jenkins.buildAndAssertSuccess(project);
    }

    /** Concurrent builds of one job: the second must not clean the workspace the first is still using. */
    @Test
    @WithJenkins
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "the build steps use sh")
    void doesNotCleanTheWorkspaceOfARunningBuild(JenkinsRule jenkins) throws Exception {
        DumbSlave agent = agentWithTwoExecutors(jenkins);
        // The first build waits for the second one to start, then checks its file is still there.
        FreeStyleProject project = projectOn(
                jenkins,
                agent,
                "if [ \"$BUILD_NUMBER\" = 1 ]; then touch mine; while [ ! -f ../second-started ]; do"
                        + " sleep 0.2; done; test -f mine; fi; touch ../second-started");
        project.setConcurrentBuild(true);

        var first = project.scheduleBuild2(0);
        FreeStyleBuild firstBuild = first.waitForStart();
        while (!agent.getWorkspaceFor(project).child("mine").exists()) {
            TimeUnit.MILLISECONDS.sleep(100);
        }
        FreeStyleBuild second = jenkins.buildAndAssertSuccess(project);

        jenkins.assertBuildStatusSuccess(first);
        jenkins.assertLogContains("is in use by another build, it is not cleaned", second);
        assertEquals(
                agent.getWorkspaceFor(project).getRemote(),
                firstBuild.getWorkspace().getRemote());
    }

    private static DumbSlave agentWithTwoExecutors(JenkinsRule jenkins) throws Exception {
        DumbSlave agent =
                new DumbSlave("concurrent", jenkins.createTmpDir().getPath(), jenkins.createComputerLauncher(null));
        agent.setNumExecutors(2);
        agent.setNodeProperties(
                List.of(new NodePropertyImpl(List.of(pre(new NoCondition(), new CleanWorkspaceAction())))));
        jenkins.jenkins.addNode(agent);
        jenkins.waitOnline(agent);
        return agent;
    }
}
