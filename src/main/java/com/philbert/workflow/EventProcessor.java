package com.philbert.workflow;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

public class EventProcessor {

    private static final Event STOP = new Event("stop", "stop");

    private final BlockingQueue<Event> queue = new LinkedBlockingQueue<>();
    private final List<Thread> workers = new ArrayList<>();
    private final WorkflowEngine engine;
    private final Consumer<HandleResult> resultListener;
    private boolean started = false;
    private boolean accepting = true;
    private int pending = 0;

    public EventProcessor(WorkflowEngine engine, int workerCount, Consumer<HandleResult> resultListener) {
        if (engine == null || resultListener == null) {
            throw new IllegalArgumentException("engine and resultListener must not be null");
        }
        if (workerCount < 1) {
            throw new IllegalArgumentException("workerCount must be at least 1");
        }
        this.engine = engine;
        this.resultListener = resultListener;
        for (int i = 1; i <= workerCount; i++) {
            workers.add(new Thread(this::workLoop, "worker-" + i));
        }
    }

    public synchronized void start() {
        if (started) {
            throw new IllegalStateException("already started");
        }
        started = true;
        for (Thread worker : workers) {
            worker.start();
        }
    }

    public synchronized void submit(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("event must not be null");
        }
        if (!accepting) {
            throw new IllegalStateException("processor is shut down");
        }
        enqueue(event);
    }

    private synchronized void enqueue(Event event) {
        pending++;
        queue.add(event);
    }

    private synchronized void finished() {
        pending--;
        if (pending == 0) {
            notifyAll();
        }
    }

    public void shutdown() throws InterruptedException {
        synchronized (this) {
            if (!accepting) {
                return;
            }
            accepting = false;
            while (started && pending > 0) {
                wait();
            }
            for (int i = 0; i < workers.size(); i++) {
                queue.add(STOP);
            }
        }
        for (Thread worker : workers) {
            worker.join();
        }
    }

    private void workLoop() {
        while (true) {
            Event event;
            try {
                event = queue.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (event == STOP) {
                return;
            }
            try {
                HandleResult result = engine.handle(event);
                for (Event next : result.emittedEvents()) {
                    enqueue(next);
                }
                notifyListener(result);
            } finally {
                finished();
            }
        }
    }

    private void notifyListener(HandleResult result) {
        try {
            resultListener.accept(result);
        } catch (RuntimeException e) {
            System.err.println(Thread.currentThread().getName() + ": result listener failed: " + e);
        }
    }
}
