package com.philbert.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;

class DemoTest {

    @Test
    void demoRunsTheFullWorkflow() throws InterruptedException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        Demo.run(new PrintStream(buffer, true));

        String output = buffer.toString();
        assertTrue(output.contains("Rejected: rule 'reapprove-sale' would create a cycle"));
        assertEquals(3, output.lines().filter(line -> line.contains("notified manager")).count());
        assertTrue(output.contains("Records in store: 6"));
        assertTrue(output.contains("Payments counted on sale-1: 1000"));
        assertFalse(output.contains("Rule failed"));
    }
}
