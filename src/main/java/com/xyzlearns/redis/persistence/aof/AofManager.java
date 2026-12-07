package com.xyzlearns.redis.persistence.aof;

import com.xyzlearns.redis.config.RedisConfig;
import com.xyzlearns.redis.command.CommandDispatcher;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class AofManager {

    private final RedisConfig config;
    private final AofWriter writer;
    private final AofRecovery recovery;

    public AofManager(RedisConfig config) {
        this.config = config;
        AofManifest manifest = new AofManifest();
        this.writer = new AofWriter(manifest);
        this.recovery = new AofRecovery(manifest);
    }

    public void aofWrite(List<String> command) throws IOException {
        if (!isEnabled()) return;

        writer.append(getManifestPath(), command);
    }

    public void executeCommands(CommandDispatcher dispatcher) throws IOException {
        if (!isEnabled()) return;

        recovery.recover(getManifestPath(), dispatcher);
    }

    private boolean isEnabled() {
        return "yes".equalsIgnoreCase(config.getConfig("appendonly"));
    }

    private Path getManifestPath() {
        return config.getAofDirectory().resolve(config.getConfig("appendfilename") + ".manifest");
    }
}