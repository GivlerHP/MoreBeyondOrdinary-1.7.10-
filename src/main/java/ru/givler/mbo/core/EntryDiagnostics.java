package ru.givler.mbo.core;

/** The transformers decide which probes to install before the game config loads. */
public final class EntryDiagnostics {
    public static final boolean ENABLED = Boolean.getBoolean("mbo.entryTrace");

    private EntryDiagnostics() {}
}
