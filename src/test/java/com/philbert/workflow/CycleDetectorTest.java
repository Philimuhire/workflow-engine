package com.philbert.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CycleDetectorTest {

    private static Rule rule(String trigger, String... emits) {
        return new Rule("on-" + trigger, trigger, List.of((event, emitter) -> { }), Set.of(emits));
    }

    @Test
    void noRulesMeansNoCycle() {
        assertTrue(CycleDetector.findCycle(List.of()).isEmpty());
    }

    @Test
    void straightChainHasNoCycle() {
        List<Rule> rules = List.of(
                rule("sale.approved", "build.created"),
                rule("build.created", "manager.notified"));

        assertTrue(CycleDetector.findCycle(rules).isEmpty());
    }

    @Test
    void twoPathsMeetingAtSameEventIsNotACycle() {
        List<Rule> rules = List.of(
                rule("sale.approved", "build.created", "invoice.created"),
                rule("build.created", "manager.notified"),
                rule("invoice.created", "manager.notified"));

        assertTrue(CycleDetector.findCycle(rules).isEmpty());
    }

    @Test
    void ruleThatTriggersItselfIsACycle() {
        List<Rule> rules = List.of(rule("sale.updated", "sale.updated"));

        assertEquals(List.of("sale.updated", "sale.updated"), CycleDetector.findCycle(rules).orElseThrow());
    }

    @Test
    void twoRulesTriggeringEachOtherIsACycle() {
        List<Rule> rules = List.of(
                rule("sale.approved", "build.created"),
                rule("build.created", "sale.approved"));

        assertEquals(List.of("sale.approved", "build.created", "sale.approved"),
                CycleDetector.findCycle(rules).orElseThrow());
    }

    @Test
    void findsLongerCycleAfterASafeStart() {
        List<Rule> rules = List.of(
                rule("sale.created", "sale.approved"),
                rule("sale.approved", "build.created"),
                rule("build.created", "build.finished"),
                rule("build.finished", "sale.approved"));

        assertEquals(List.of("sale.approved", "build.created", "build.finished", "sale.approved"),
                CycleDetector.findCycle(rules).orElseThrow());
    }
}
