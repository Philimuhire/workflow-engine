package com.philbert.workflow;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class CycleDetector {

    private CycleDetector() {
    }

    public static Optional<List<String>> findCycle(Collection<Rule> rules) {
        Map<String, Set<String>> graph = buildGraph(rules);
        Set<String> finished = new HashSet<>();
        for (String eventType : graph.keySet()) {
            Optional<List<String>> cycle = visit(eventType, graph, new ArrayList<>(), finished);
            if (cycle.isPresent()) {
                return cycle;
            }
        }
        return Optional.empty();
    }

    private static Map<String, Set<String>> buildGraph(Collection<Rule> rules) {
        Map<String, Set<String>> graph = new LinkedHashMap<>();
        for (Rule rule : rules) {
            graph.computeIfAbsent(rule.triggerEventType(), type -> new LinkedHashSet<>())
                    .addAll(rule.emittedEventTypes());
        }
        return graph;
    }

    private static Optional<List<String>> visit(String eventType, Map<String, Set<String>> graph,
                                                List<String> path, Set<String> finished) {
        if (finished.contains(eventType)) {
            return Optional.empty();
        }
        int seenAt = path.indexOf(eventType);
        if (seenAt >= 0) {
            List<String> cycle = new ArrayList<>(path.subList(seenAt, path.size()));
            cycle.add(eventType);
            return Optional.of(cycle);
        }
        path.add(eventType);
        for (String next : graph.getOrDefault(eventType, Set.of())) {
            Optional<List<String>> cycle = visit(next, graph, path, finished);
            if (cycle.isPresent()) {
                return cycle;
            }
        }
        path.remove(path.size() - 1);
        finished.add(eventType);
        return Optional.empty();
    }
}
