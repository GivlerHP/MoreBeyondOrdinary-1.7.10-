package ru.givler.mbo.integration.nei;

import codechicken.lib.config.ConfigFile;
import java.io.File;
import ru.givler.mbo.core.EntryPacketTimer;

public final class TimedConfigFile extends ConfigFile {
    public TimedConfigFile(File file) { super(file); }

    @Override public void saveConfig() {
        if (isLoading()) {
            super.saveConfig();
            return;
        }
        EntryPacketTimer.configStart();
        try {
            super.saveConfig();
        } finally {
            EntryPacketTimer.configEnd();
        }
    }
}
