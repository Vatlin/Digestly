package com.intolerance.tracker.ui.locale

import androidx.appcompat.app.AppCompatActivity
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityRecreator @Inject constructor() {
    private var activityRef: WeakReference<AppCompatActivity>? = null

    fun register(activity: AppCompatActivity) {
        activityRef = WeakReference(activity)
    }

    fun unregister(activity: AppCompatActivity) {
        if (activityRef?.get() === activity) {
            activityRef = null
        }
    }

    fun recreate() {
        activityRef?.get()?.recreate()
    }
}
