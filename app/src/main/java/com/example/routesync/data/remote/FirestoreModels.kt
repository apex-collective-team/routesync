package com.example.routesync.data.remote

import com.example.routesync.core.config.TransitConfig
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.ActiveDriverAlert
import com.google.firebase.firestore.PropertyName

data class ScheduleMetaDto(
    val scheduleVersion: Long = 0L,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = ""
)

data class DriverAlertDto(
    val busId: String = "",
    val busNumber: String = "",
    val busDisplayName: String = "",
    val routeId: String = "",
    val alertType: String = "",
    val label: String = "",
    val createdAtMs: Long = 0L,
    val expiresAtMs: Long = 0L
) {
    fun toDomain(): ActiveDriverAlert = ActiveDriverAlert(
        busId = busId,
        busNumber = busNumber,
        busDisplayName = busDisplayName,
        routeId = routeId,
        alertType = alertType,
        label = label,
        createdAtMs = createdAtMs,
        expiresAtMs = if (expiresAtMs > 0L) expiresAtMs else createdAtMs + TransitConfig.DRIVER_ALERT_EXPIRY_MS
    )

    companion object {
        fun fromDomain(alert: ActiveDriverAlert): DriverAlertDto = DriverAlertDto(
            busId = alert.busId,
            busNumber = alert.busNumber,
            busDisplayName = alert.busDisplayName,
            routeId = alert.routeId,
            alertType = alert.alertType,
            label = alert.label,
            createdAtMs = alert.createdAtMs,
            expiresAtMs = alert.expiresAtMs
        )
    }
}

data class RouteDto(
    val routeId: String = "",
    val routeCode: String = "",
    val name: String = "",
    val outboundLabel: String = "",
    val inboundLabel: String = "",
    val corridorTag: String = "",
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true
) {
    fun toEntity(): RouteEntity = RouteEntity(
        routeId = routeId,
        routeCode = routeCode,
        name = name,
        outboundLabel = outboundLabel,
        inboundLabel = inboundLabel,
        corridorTag = corridorTag,
        isActive = isActive
    )

    companion object {
        fun fromEntity(entity: RouteEntity): RouteDto = RouteDto(
            routeId = entity.routeId,
            routeCode = entity.routeCode,
            name = entity.name,
            outboundLabel = entity.outboundLabel,
            inboundLabel = entity.inboundLabel,
            corridorTag = entity.corridorTag,
            isActive = entity.isActive
        )
    }
}

data class StopDto(
    val stopId: String = "",
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val landmark: String = ""
) {
    fun toEntity(): StopEntity = StopEntity(
        stopId = stopId,
        name = name,
        latitude = latitude,
        longitude = longitude,
        landmark = landmark
    )

    companion object {
        fun fromEntity(entity: StopEntity): StopDto = StopDto(
            stopId = entity.stopId,
            name = entity.name,
            latitude = entity.latitude,
            longitude = entity.longitude,
            landmark = entity.landmark
        )
    }
}

data class BusDto(
    val busId: String = "",
    val busNumber: String = "",
    val displayName: String = "",
    val trackerHashId: String = "",
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true
) {
    fun toEntity(): BusEntity = BusEntity(
        busId = busId,
        busNumber = busNumber,
        displayName = displayName,
        trackerHashId = trackerHashId,
        isActive = isActive
    )

    companion object {
        fun fromEntity(entity: BusEntity): BusDto = BusDto(
            busId = entity.busId,
            busNumber = entity.busNumber,
            displayName = entity.displayName,
            trackerHashId = entity.trackerHashId,
            isActive = entity.isActive
        )
    }
}

data class StopTimeEmbeddedDto(
    val stopId: String = "",
    val stopOrder: Int = 0,
    val arrivalMinutes: Int = 0
) {
    fun toEntity(tripId: String): StopTimeEntity = StopTimeEntity(
        tripId = tripId,
        stopId = stopId,
        stopOrder = stopOrder,
        arrivalMinutes = arrivalMinutes
    )

    companion object {
        fun fromEntity(entity: StopTimeEntity): StopTimeEmbeddedDto = StopTimeEmbeddedDto(
            stopId = entity.stopId,
            stopOrder = entity.stopOrder,
            arrivalMinutes = entity.arrivalMinutes
        )
    }
}

data class TripDto(
    val tripId: String = "",
    val busId: String = "",
    val routeId: String = "",
    val direction: String = "",
    val departureMinutes: Int = 0,
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val stopTimes: List<StopTimeEmbeddedDto> = emptyList()
) {
    fun toTripEntity(): TripEntity = TripEntity(
        tripId = tripId,
        busId = busId,
        routeId = routeId,
        direction = direction,
        departureMinutes = departureMinutes,
        isActive = isActive
    )

    fun toStopTimeEntities(): List<StopTimeEntity> = stopTimes.map { it.toEntity(tripId) }

    companion object {
        fun fromEntity(trip: TripEntity, stopTimes: List<StopTimeEntity>): TripDto = TripDto(
            tripId = trip.tripId,
            busId = trip.busId,
            routeId = trip.routeId,
            direction = trip.direction,
            departureMinutes = trip.departureMinutes,
            isActive = trip.isActive,
            stopTimes = stopTimes.sortedBy { it.stopOrder }.map { StopTimeEmbeddedDto.fromEntity(it) }
        )
    }
}

data class StaffAccountDto(
    val staffId: String = "",
    val pin: String = "",
    val role: String = "",
    val assignedBusId: String? = null,
    val displayName: String = "",
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true
) {
    fun toEntity(): StaffAccountEntity = StaffAccountEntity(
        staffId = staffId,
        pin = pin,
        role = role,
        assignedBusId = assignedBusId,
        displayName = displayName,
        isActive = isActive
    )

    companion object {
        fun fromEntity(entity: StaffAccountEntity): StaffAccountDto = StaffAccountDto(
            staffId = entity.staffId,
            pin = entity.pin,
            role = entity.role,
            assignedBusId = entity.assignedBusId,
            displayName = entity.displayName,
            isActive = entity.isActive
        )
    }
}
