package com.philbert.workflow;

@FunctionalInterface
public interface EventEmitter {

    void emit(String eventType, String recordId);
}
