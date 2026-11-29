package com.bilkil53.okeyskor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {
    private val good = """{"tag_name":"v1.2.0","assets":[{"name":"okey-skor.apk","browser_download_url":"https://github.com/bilkil53/okey-skor/releases/download/v1.2.0/okey-skor.apk"}]}"""

    @Test fun parsesGoodRelease() {
        assertEquals(
            Release("1.2.0", "https://github.com/bilkil53/okey-skor/releases/download/v1.2.0/okey-skor.apk"),
            parseRelease(good),
        )
    }

    @Test fun rejectsBadReleases() {
        assertNull(parseRelease(null))
        assertNull(parseRelease(""))
        assertNull(parseRelease("{}"))
        assertNull(parseRelease("""{"tag_name":"v1.2.0","assets":[]}"""))
        assertNull(parseRelease(good.replace("github.com/bilkil53", "evil.com/bilkil53")))
        assertNull(parseRelease(good.replace("okey-skor.apk\"}", "baska.apk\"}").replace("/v1.2.0/okey-skor.apk", "/v1.2.0/baska.apk")))
        assertNull(parseRelease("""{"tag_name":"v1.2.0","assets":[{"browser_download_url":"https://github.com/bilkil53/okey-skor/releases/download/v1.2.0/okey-skor.apk.exe"}]}"""))
    }

    @Test fun versionComparison() {
        assertTrue(isNewer("1.1.0", "1.2.0"))
        assertTrue(isNewer("1.0", "1.0.1"))
        assertTrue(isNewer("v1.0.0", "v1.0.1"))
        assertTrue(isNewer("1.9.0", "1.10.0"))
        assertFalse(isNewer("1.2.0", "1.2.0"))
        assertFalse(isNewer("1.10.0", "1.9.0"))
        assertFalse(isNewer("1.2.0", "1.1.9"))
    }

    @Test fun unparsableVersionsNeverUpdate() {
        assertFalse(isNewer("dev", "1.0.0"))
        assertFalse(isNewer("1.0.0", "abc"))
        assertFalse(isNewer("1.0.0", ""))
        assertFalse(isNewer("1.0.-1", "1.0.0"))
    }

    @Test fun rejectsPathTricks() {
        assertNull(parseRelease(good.replace("/v1.2.0/okey-skor.apk", "/../../x/y/okey-skor.apk")))
        assertNull(parseRelease(good.replace("/download/v1.2.0/okey-skor.apk", "/download/a/b/okey-skor.apk")))
    }

    @Test fun suffixedVersionsFailClosed() {
        assertFalse(isNewer("1.2.0-beta", "1.3.0"))
        assertFalse(isNewer("1.2.0", "1.3.0-beta"))
    }
}
