package com.pulse.app

import android.app.Application
import com.pulse.app.data.PulseRepositoryImpl
import com.pulse.app.domain.PulseRepository

class PulseApplication : Application() {
    val repository: PulseRepository = PulseRepositoryImpl(BuildConfig.API_BASE_URL)
}
