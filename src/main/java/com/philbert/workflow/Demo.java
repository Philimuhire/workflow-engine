package com.philbert.workflow;

import java.io.PrintStream;
import java.util.List;
import java.util.Set;

public class Demo {

    public static void main(String[] args) throws InterruptedException {
        run(System.out);
    }

    public static void run(PrintStream out) throws InterruptedException {
        RecordStore store = new RecordStore();
        for (String id : List.of("sale-1", "sale-2", "sale-3")) {
            DataRecord sale = new DataRecord(id, "Sale");
            sale.set("payments", 0);
            store.add(sale);
        }

        WorkflowEngine engine = new WorkflowEngine();
        engine.addRule(new Rule("create-build", "sale.approved", List.of((event, emitter) -> {
            String buildId = "build-for-" + event.recordId();
            store.add(new DataRecord(buildId, "Build"));
            out.println(Thread.currentThread().getName() + ": created " + buildId);
            emitter.emit("build.created", buildId);
        }), Set.of("build.created")));
        engine.addRule(new Rule("notify-manager", "build.created", List.of((event, emitter) ->
                out.println(Thread.currentThread().getName() + ": notified manager about " + event.recordId()))));
        engine.addRule(new Rule("count-payment", "sale.paid", List.of((event, emitter) ->
                store.update(event.recordId(), record ->
                        record.set("payments", (Integer) record.get("payments") + 1)))));

        out.println("Rules: " + engine.getRules().stream().map(Rule::name).toList());
        try {
            engine.addRule(new Rule("reapprove-sale", "build.created",
                    List.of((event, emitter) -> { }), Set.of("sale.approved")));
        } catch (IllegalArgumentException e) {
            out.println("Rejected: " + e.getMessage());
        }

        EventProcessor processor = new EventProcessor(engine, 4, result -> {
            for (RuleFailure failure : result.failures()) {
                out.println("Rule failed: " + failure.ruleName() + " - " + failure.error().getMessage());
            }
        });
        processor.start();
        for (String id : List.of("sale-1", "sale-2", "sale-3")) {
            processor.submit(new Event("sale.approved", id));
        }
        for (int i = 0; i < 1000; i++) {
            processor.submit(new Event("sale.paid", "sale-1"));
        }
        processor.shutdown();

        out.println("Records in store: " + store.size());
        out.println("Payments counted on sale-1: " + store.findById("sale-1").orElseThrow().get("payments"));
    }
}
