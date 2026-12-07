
package com.xyzlearns.redis.persistence.aof;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class AofManifest {

    public String getActiveAofFile(Path manifest) throws IOException {

        List<String> lines = Files.readAllLines(manifest);

        for (String line : lines) {

            String[] parts = line.trim().split("\\s+");

            if (parts.length >= 6 && parts[0].equals("file") && parts[5].equals("i")) {
                return parts[1];
            }
        }

        throw new IOException("No incremental AOF file found");
    }
}
