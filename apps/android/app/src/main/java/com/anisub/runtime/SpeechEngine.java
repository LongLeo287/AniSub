package com.anisub.runtime;

interface SpeechEngine {
    interface Listener { void started(String id); void finished(String id); void failed(String id); }
    boolean ready();
    String state();
    boolean speak(String text, String id);
    /** True when the provider has actually emitted its start callback for this id. */
    default boolean started(String id) { return false; }
    /** Retire output and report provider start state as one control operation when supported. */
    default boolean stopAndReportStarted(String id) { boolean started = started(id); stop(); return started; }
    void stop();
    void release();
}
