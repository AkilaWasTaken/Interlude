package dev.glacierlabs.interlude.api;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiVersionTest {
    @Test
    void pomApiVersionMatchesTheInterfaceConstant() throws Exception {
        assertTrue(Files.readString(Path.of("pom.xml"))
                .contains("<interlude.api.version>" + InterludeApi.API_VERSION + "</interlude.api.version>"));
    }
}
