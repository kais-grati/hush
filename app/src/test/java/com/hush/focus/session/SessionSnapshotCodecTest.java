package com.hush.focus.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * Tests for session snapshot codec behavior.
 */
public class SessionSnapshotCodecTest {



    /**
     * Tests encode matches expected shape.
     */
    @Test
    public void encodeMatchesExpectedShape() {
        SessionSnapshot snapshot = new SessionSnapshot(
                1_700_000_000_000L,
                1500,
                12L,
                true,
                10
        );
        assertEquals(
                "{\"startedAt\":1700000000000,\"plannedSec\":1500,\"soundId\":12,"
                        + "\"strict\":true,\"graceSec\":10}",
                SessionSnapshotCodec.encode(snapshot)
        );
    }



    /**
     * Tests encode keeps explicit null sound.
     */
    @Test
    public void encodeKeepsExplicitNullSound() {
        SessionSnapshot snapshot = new SessionSnapshot(42L, 60, null, false, 5);
        assertEquals(
                "{\"startedAt\":42,\"plannedSec\":60,\"soundId\":null,"
                        + "\"strict\":false,\"graceSec\":5}",
                SessionSnapshotCodec.encode(snapshot)
        );
    }



    /**
     * Tests decode round trips and ignores unknown keys.
     */
    @Test
    public void decodeRoundTripsAndIgnoresUnknownKeys() {
        SessionSnapshot decoded = SessionSnapshotCodec.decode(
                "{\"startedAt\":7,\"plannedSec\":600,\"soundId\":null,"
                        + "\"strict\":false,\"graceSec\":15,\"future\":true}"
        );
        assertNotNull(decoded);
        assertEquals(7L, decoded.getStartedAt());
        assertEquals(600, decoded.getPlannedSec());
        assertNull(decoded.getSoundId());
        assertEquals(15, decoded.getGraceSec());
    }



    /**
     * Tests decode rejects missing required field.
     */
    @Test
    public void decodeRejectsMissingRequiredField() {
        assertNull(SessionSnapshotCodec.decode(
                "{\"startedAt\":7,\"plannedSec\":600,\"strict\":false,\"graceSec\":15}"
        ));
        assertNull(SessionSnapshotCodec.decode("not json"));
    }

}
