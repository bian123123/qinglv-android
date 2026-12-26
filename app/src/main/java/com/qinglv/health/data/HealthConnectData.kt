package com.qinglv.health.data

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Read-only, on-demand data; not persisted into the manual record database. */
data class HealthConnectSnapshot(
    val date: LocalDate,
    val grantedPermissions: Set<String>,
    val steps: Long? = null,
    val sleepMinutes: Long? = null,
    val latestWeightKg: Float? = null,
    val hasReadError: Boolean = false
)

object HealthConnectData {
    private const val PREFS = "qinglv_health_connect"
    private const val KEY_ENABLED = "reader_enabled"

    val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
    val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val weightPermission = HealthPermission.getReadPermission(WeightRecord::class)
    val permissions = setOf(stepsPermission, sleepPermission, weightPermission)

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun sdkStatus(context: Context): Int = runCatching {
        HealthConnectClient.getSdkStatus(context)
    }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)

    /** Aggregate cumulative metrics so overlapping provider records aren't counted twice. */
    suspend fun readDate(context: Context, date: LocalDate): HealthConnectSnapshot =
        withContext(Dispatchers.IO) {
            if (!isEnabled(context) || sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
                return@withContext HealthConnectSnapshot(date, emptySet())
            }
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            // Local-day boundaries account for DST/zone changes. Limit future days to no data.
            val interval = HealthConnectTimeRange.forDate(date)
                ?: return@withContext HealthConnectSnapshot(date, granted)
            val filter = TimeRangeFilter.between(interval.first, interval.second)
            var readError = false
            suspend fun <T> readOrNull(block: suspend () -> T?): T? =
                try {
                    block()
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    readError = true
                    null
                }

            val steps = if (stepsPermission in granted) readOrNull {
                val result = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), filter))
                result[StepsRecord.COUNT_TOTAL]
            } else null
            val sleep = if (sleepPermission in granted) readOrNull {
                val result = client.aggregate(AggregateRequest(setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL), filter))
                result[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.toMinutes()
            } else null
            val weight = if (weightPermission in granted) readOrNull {
                client.readRecords(
                    ReadRecordsRequest<WeightRecord>(
                        timeRangeFilter = filter, ascendingOrder = false, pageSize = 1
                    )
                ).records.firstOrNull()?.weight?.inKilograms?.toFloat()
            } else null

            HealthConnectSnapshot(date, granted, steps, sleep, weight, readError)
        }

    suspend fun disconnect(context: Context): Unit = withContext(Dispatchers.IO) {
        // Stop all in-app reads even if the device provider can't be reached to revoke access.
        setEnabled(context, false)
        if (sdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(context).permissionController.revokeAllPermissions()
        }
    }

    fun openSettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)
}
