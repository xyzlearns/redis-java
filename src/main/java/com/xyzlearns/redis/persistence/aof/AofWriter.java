package com.xyzlearns.redis.persistence.aof;

import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class AofWriter {

    private final AofManifest aofManifest;

    public AofWriter(AofManifest aofManifest) {
        this.aofManifest = aofManifest;
    }

    public void append(Path manifestPath, List<String> command) throws IOException {
        String activeFile = aofManifest.getActiveAofFile(manifestPath);
        Path aofFile = manifestPath.getParent().resolve(activeFile);

        RespSerializer respSerializer = new RespSerializer();
        String serializedCommand = respSerializer.serialize(command);

        try (FileChannel channel = FileChannel.open(
                aofFile,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                StandardOpenOption.APPEND
        )) {
            channel.write(java.nio.ByteBuffer.wrap(serializedCommand.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            channel.force(true);
        }
    }
}