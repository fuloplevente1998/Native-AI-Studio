package com.repforge.shared

import org.junit.Assert.assertEquals
import org.junit.Test

class WearRemoteLinksTest {
    @Test fun sandboxRemoteActivitiesDoNotResolveToThePlayInstall() {
        assertEquals("trainpilot", WearRemoteLinks.scheme("com.TrainPilot.com"))
        assertEquals("trainpilot-test", WearRemoteLinks.scheme("com.TrainPilot.com.sandbox"))
    }
}
