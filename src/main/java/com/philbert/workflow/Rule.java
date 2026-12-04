package com.philbert.workflow;

import java.util.List;
import java.util.Set;

public record Rule(String name, String triggerEventType, List<Action> actions, Set<String> emittedEventTypes) {

    public Rule {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (triggerEventType == null || triggerEventType.isBlank()) {
            throw new IllegalArgumentException("triggerEventType must not be blank");
        }
        if (actions == null || actions.isEmpty()) {
            throw new IllegalArgumentException("a rule needs at least one action");
        }
        if (emittedEventTypes == null) {
            throw new IllegalArgumentException("emittedEventTypes must not be null");
        }
        // Rules are shared by worker threads, so the caller must not be able to change these collections later.
        actions = List.copyOf(actions);
        emittedEventTypes = Set.copyOf(emittedEventTypes);
    }

    public Rule(String name, String triggerEventType, List<Action> actions) {
        this(name, triggerEventType, actions, Set.of());
    }

    public boolean matches(Event event) {
        return triggerEventType.equals(event.type());
    }

    public void run(Event event, EventEmitter emitter) {
        for (Action action : actions) {
            action.execute(event, emitter);
        }
    }
}
