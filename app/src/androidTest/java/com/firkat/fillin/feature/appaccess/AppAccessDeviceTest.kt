package com.firkat.fillin.feature.appaccess

import androidx.test.core.app.ApplicationProvider
import com.firkat.fillin.FillinApplication
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.android.ext.android.getKoin

class AppAccessDeviceTest {
    @Test
    fun cloudAccessIsAvailableImmediately() {
        val application = ApplicationProvider.getApplicationContext<FillinApplication>()
        val access = application.getKoin().get<AppAccess>()

        assertTrue(access.initialized.value)
        assertTrue(access.cloudAllowed)
    }
}
