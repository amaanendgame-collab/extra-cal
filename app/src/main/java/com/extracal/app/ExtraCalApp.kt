package com.extracal.app

import android.app.Application
import com.extracal.app.alarm.AlarmService
import com.extracal.app.alarm.Water
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.steps.StepService

class ExtraCalApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Steps.init(this)
        AlarmService.channel(this)
        Water.channel(this)
        StepService.channels(this)
    }
}
