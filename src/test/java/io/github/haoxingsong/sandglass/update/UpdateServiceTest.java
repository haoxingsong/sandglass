package io.github.haoxingsong.sandglass.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateServiceTest {

    @Test
    void comparesVersionSegmentsNumerically() {
        assertTrue(UpdateService.compareVersions("1.1.10", "1.1.2") > 0);
        assertTrue(UpdateService.compareVersions("1.2.0", "1.1.9") > 0);
        assertTrue(UpdateService.compareVersions("1.1.2", "1.1.3") < 0);
        assertTrue(UpdateService.compareVersions("2.0", "1.9.9") > 0);
    }

    @Test
    void ignoresPrefixAndMissingSegments() {
        assertEquals(0, UpdateService.compareVersions("v1.1.3", "1.1.3"));
        assertEquals(0, UpdateService.compareVersions("1.1", "1.1.0"));
        assertEquals(0, UpdateService.compareVersions("1.1.3", "1.1.3-beta"));
    }
}
