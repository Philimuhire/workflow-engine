package com.philbert.workflow;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public class WorkflowEngine {

    private final List<Rule> rules = new CopyOnWriteArrayList<>();

    public synchronized void addRule(Rule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("rule must not be null");
        }
        List<Rule> withNewRule = new ArrayList<>(rules);
        withNewRule.add(rule);
        Optional<List<String>> cycle = CycleDetector.findCycle(withNewRule);
        if (cycle.isPresent()) {
            throw new IllegalArgumentException("rule '" + rule.name() + "' would create a cycle: "
                    + String.join(" -> ", cycle.get()));
        }
        rules.add(rule);
    }

    public List<Rule> getRules() {
        return List.copyOf(rules);
    }

    public HandleResult handle(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("event must not be null");
        }
        List<String> succeeded = new ArrayList<>();
        List<RuleFailure> failures = new ArrayList<>();
        List<Event> emitted = new ArrayList<>();
        for (Rule rule : rules) {
            if (!rule.matches(event)) {
                continue;
            }
            List<Event> emittedByRule = new ArrayList<>();
            try {
                rule.run(event, emitterFor(rule, emittedByRule));
                succeeded.add(rule.name());
                emitted.addAll(emittedByRule);
            } catch (RuntimeException e) {
                failures.add(new RuleFailure(rule.name(), e));
            }
        }
        return new HandleResult(succeeded, failures, emitted);
    }

    private static EventEmitter emitterFor(Rule rule, List<Event> collected) {
        return (eventType, recordId) -> {
            if (!rule.emittedEventTypes().contains(eventType)) {
                throw new IllegalStateException("rule '" + rule.name()
                        + "' emitted undeclared event type: " + eventType);
            }
            collected.add(new Event(eventType, recordId));
        };
    }
}
