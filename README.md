# Workflow Engine

A small workflow automation engine in plain Java. You define rules such as
"when a sale is approved, create a build record and notify the manager", and the
engine runs them automatically when matching events happen.

Everything runs in memory. No framework, no database: just Java 21, Maven and JUnit 5.

## How it works

```
submit(event) ──► queue ──► worker threads ──► WorkflowEngine ──► matching rules ──► actions
                    ▲                                                                   │
                    └──────────────────── events emitted by actions ◄───────────────────┘
```

- **Records** (`DataRecord`) hold the data, for example a Sale or a Build. They live in a `RecordStore`.
- **Events** (`Event`) say that something happened to a record, for example `sale.approved` on `sale-1`.
- **Rules** (`Rule`) say which event they react to, which actions to run, and which events those actions may emit.
- **The engine** (`WorkflowEngine`) finds the rules that match an event and runs them. If one rule fails, the others still run.
- **The processor** (`EventProcessor`) puts events in a queue, and a fixed pool of worker threads processes them in parallel.
  Events emitted by actions go back into the queue, so one event can start a chain.

## Requirements

- Java 21
- Maven 3.9 or newer

## Running it

Run the tests:

```bash
mvn test
```

Run the demo:

```bash
mvn -q compile
java -cp target/classes com.philbert.workflow.Demo
```

Example output (worker names and line order change from run to run):

```
Rules: [create-build, notify-manager, count-payment]
Rejected: rule 'reapprove-sale' would create a cycle: sale.approved -> build.created -> sale.approved
worker-2: created build-for-sale-2
worker-4: created build-for-sale-1
worker-1: created build-for-sale-3
worker-4: notified manager about build-for-sale-2
worker-3: notified manager about build-for-sale-3
worker-2: notified manager about build-for-sale-1
Records in store: 6
Payments counted on sale-1: 1000
```

The last line shows that 1000 payment events, processed by 4 threads on the same
record, were all counted. Without per-record locking, some of them are lost.

## Project structure

```
src/main/java/com/philbert/workflow/
  DataRecord, RecordStore      records and the in-memory store
  Event, EventEmitter          events and how actions raise new ones
  Rule, Action                 what should happen when an event occurs
  WorkflowEngine               matches events to rules and runs them
  HandleResult, RuleFailure    what happened when an event was handled
  CycleDetector                finds loops in the rule graph
  EventProcessor               event queue and worker threads
  Demo                         runnable example
src/test/java/com/philbert/workflow/
  one test class per class, plus LostUpdateTest and DemoTest
```
