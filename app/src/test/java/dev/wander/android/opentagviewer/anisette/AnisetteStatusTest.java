package dev.wander.android.opentagviewer.anisette;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Classification only, with the source faked: no download, no device (AGENTS.md rule 13).
 *
 * <p>The 32-bit reason must not fall through to "needs CoreADI". That state offers a file the
 * user cannot use to add a missing x86_64 emulator, and lets the login screen show a server as
 * the way out - which signs in and then fails every report fetch.
 */
public class AnisetteStatusTest {

    @Test
    public void anArm32BuildIsItsOwnState() {
        final String reason = EmulatedMacAnisette.ARM32_UNSUPPORTED_REASON;
        final AnisetteStatus status = AnisetteStatus.of(unavailable(reason));

        assertEquals(AnisetteStatus.State.UNSUPPORTED_ABI, status.state());
        assertEquals(reason, status.detail());
        assertTrue("a failed source is a failed status", status.failed());
        assertFalse("supplying CoreADI cannot add the emulator", status.needsCoreAdi());
        assertFalse("supplying an APK cannot add the emulator", status.needsOwnApk());
    }

    private static AnisetteSource unavailable(final String reason) {
        return new AnisetteSource() {
            @Override
            public boolean ensureReady() {
                return false;
            }

            @Override
            public String unavailableReason() {
                return reason;
            }

            @Override
            public boolean isChangingMachineIdentity() {
                return false;
            }

            @Override
            public String otp() {
                return "";
            }

            @Override
            public String machine() {
                return "";
            }

            @Override
            public void recordSessionProvenance(final boolean establishedLocally) {
            }

            @Override
            public boolean wasSessionEstablishedLocally() {
                return false;
            }

            @Override
            public String hardwareProfileJson() {
                return "{}";
            }

            @Override
            public String deviceIdsJson() {
                return "{}";
            }

            @Override
            public String serial() {
                return "";
            }

            @Override
            public String describe() {
                return "unavailable";
            }
        };
    }
}
