package com.xyzlearns.redis.persistence.aof;

import com.xyzlearns.redis.command.CommandDispatcher;
import com.xyzlearns.redis.utils.RespParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class AofRecovery {

    private final AofManifest aofManifest;

    public AofRecovery(AofManifest aofManifest) {
        this.aofManifest = aofManifest;
    }

    public void recover(Path manifestPath, CommandDispatcher dispatcher) throws IOException {

        String activeFile = aofManifest.getActiveAofFile(manifestPath);
        Path aofFile = manifestPath.getParent().resolve(activeFile);

        if (Files.notExists(aofFile)) {
            return;
        }

        try (InputStream inputStream = Files.newInputStream(aofFile)) {
            RespParser parser = new RespParser();

            while (true) {
                List<String> command = parser.respParser(inputStream);

                if (command == null) {
                    break;
                }
                dispatcher.execute(command, OutputStream.nullOutputStream(), null, false);
            }
        }
    }
}