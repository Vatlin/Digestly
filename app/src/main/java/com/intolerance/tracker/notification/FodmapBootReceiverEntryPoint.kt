package com.intolerance.tracker.notification

import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface FodmapBootReceiverEntryPoint {
    fun notificationScheduler(): FodmapNotificationScheduler
}
