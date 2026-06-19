package com.nigehban.nigehban.network

import com.google.gson.annotations.SerializedName

// --- Auth Data Models ---
data class RegisterRequest(
    val phone: String,
    val cnic: String,
    val email: String,
    val password: String,
    val role: String = "User",
    val name: String,
    val address: String
)

data class LoginRequest(
    val phoneOrEmail: String,
    val password: String
)

data class AuthResponse(
    val success: Boolean,
    val message: String?,
    val accessToken: String?,
    val refreshToken: String?,
    val user: UserData?
)

data class UserData(
    @SerializedName("_id") val id: String,
    val phone: String,
    val cnic: String,
    val email: String,
    val role: String,
    val name: String? = null,
    val address: String? = null,
    val trustedContacts: List<ContactData>? = emptyList(),
    val trackingEnabled: Boolean? = false,
    val subscriptionTier: String? = "Free"
)

data class ContactData(
    @SerializedName("_id") val id: String,
    val phone: String,
    val cnic: String?,
    val email: String?,
    val role: String?,
    val name: String? = null,
    val address: String? = null
)

data class TokenRefreshRequest(
    val refreshToken: String
)

data class TokenRefreshResponse(
    val success: Boolean,
    val accessToken: String
)

data class LogoutRequest(
    val refreshToken: String
)

data class GenericResponse(
    val success: Boolean,
    val message: String
)

// --- Profile Data Models ---
data class ProfileResponse(
    val success: Boolean,
    val data: UserData
)

data class AddContactRequest(
    val contactInfo: String
)

data class AddContactResponse(
    val success: Boolean,
    val message: String,
    val data: UserData
)

// --- SOS Data Models ---
data class SosStartRequest(
    val longitude: Double,
    val latitude: Double
)

data class SosPingRequest(
    val longitude: Double,
    val latitude: Double
)

data class SosSessionResponse(
    val success: Boolean,
    val message: String?,
    val session: SosSession?
)

data class SosSession(
    @SerializedName("_id") val id: String,
    val user: String,
    val active: Boolean,
    val startTime: String?,
    val endTime: String?,
    val coordinates: List<SosCoordinate>?
)

data class SosCoordinate(
    val location: LocationPoint,
    val timestamp: String
)

data class LocationPoint(
    val type: String, // "Point"
    val coordinates: List<Double> // [lng, lat]
)

// --- Laws Data Models ---
data class LawResponse(
    val success: Boolean,
    val data: List<LawItem>
)

data class LawItem(
    val category: String,
    val title: String,
    val legalDescription: String,
    val survivalInstructions: List<String>,
    val precautions: List<String>
)

// --- Incidents Data Models ---
data class IncidentResponse(
    val success: Boolean,
    val message: String?,
    val incident: IncidentData?
)

data class IncidentsListResponse(
    val success: Boolean,
    val incidents: List<IncidentData>?,
    val total: Int?,
    val page: Int?,
    val limit: Int?
)

data class IncidentDetailsResponse(
    val success: Boolean,
    val data: IncidentData?
)

data class IncidentData(
    @SerializedName("_id") val id: String,
    val reporter: Any?, // String ID or UserData object depending on details endpoint
    val category: String,
    val location: LocationPoint?,
    val mediaUrls: List<String>? = emptyList(),
    val description: String,
    val status: String, // "pending", "in-progress", "resolved", "dismissed"
    val teamReply: String? = "",
    val action: String? = "",
    val timestamp: String?
)

// --- Route Mapper Data Models ---
data class RouteSafetyResponse(
    val success: Boolean,
    val data: List<RouteSafetyItem>
)

data class RouteSafetyItem(
    val routeIndex: Int,
    val summary: String,
    val distance: String,
    val duration: String,
    val safetyStatus: String, // "safe", "unsafe"
    val safetyAssessment: String,
    val nearbyIncidentsCount: Int,
    val nearbyIncidents: List<NearbyIncident>?,
    val steps: List<RouteStep>?
)

data class NearbyIncident(
    @SerializedName("_id") val id: String?,
    val category: String,
    val coordinates: List<Double>,
    val description: String?,
    val status: String?,
    val distanceMeters: Double?
)

data class RouteStep(
    val start_location: LatLngCoords,
    val end_location: LatLngCoords,
    val html_instructions: String
)

data class LatLngCoords(
    val lat: Double,
    val lng: Double
)

// --- Community Help Data Models ---
data class CommunityAlertRequest(
    val longitude: Double,
    val latitude: Double,
    val message: String
)

data class CommunityAlertResponse(
    val success: Boolean,
    val message: String?,
    val alert: AlertData?
)

data class AlertData(
    @SerializedName("_id") val id: String,
    val seeker: Any?, // String ID or UserData
    val location: LocationPoint,
    val message: String,
    val active: Boolean,
    val createdAt: String?,
    val updatedAt: String?
)

data class NearbyAlertsResponse(
    val success: Boolean,
    val data: List<AlertData>
)

data class RespondAlertResponse(
    val success: Boolean,
    val message: String,
    val chat: ChatRoomData?
)

data class ChatRoomData(
    @SerializedName("_id") val id: String,
    val alert: Any?, // Alert ID or AlertData object
    val seeker: Any?, // Seeker ID or UserData
    val helper: Any?, // Helper ID or UserData
    val messages: List<ChatMessageData>? = emptyList(),
    val updatedAt: String?
)

data class ChatMessageData(
    val sender: String, // senderId
    val content: String,
    val timestamp: String
)

data class ChatsListResponse(
    val success: Boolean,
    val data: List<ChatRoomData>
)

data class ChatDetailsResponse(
    val success: Boolean,
    val data: ChatRoomData
)

data class SendMessageRequest(
    val content: String
)

data class SendMessageResponse(
    val success: Boolean,
    val message: String,
    val data: ChatMessageData
)

// --- Emergency Contacts Models ---
data class EmergencyContactResponse(
    val success: Boolean,
    val data: List<EmergencyContactItem>
)

data class EmergencyContactItem(
    @SerializedName("_id") val id: String,
    val name: String,
    val phone: String,
    val description: String
)

// --- Profile Edit Models ---
data class UpdateProfileRequest(
    val name: String,
    val address: String
)

// --- Guardian Ward Tracking Models ---
data class GuardianAlertsResponse(
    val success: Boolean,
    val data: List<WardAlertData>
)

data class WardAlertData(
    @SerializedName("_id") val id: String,
    val user: UserData,
    val active: Boolean,
    val startTime: String?,
    val coordinates: List<List<Double>>? = null
)

data class GuardianWardsLocationsResponse(
    val success: Boolean,
    val data: List<WardLocationData>
)

data class WardLocationData(
    @SerializedName("_id") val id: String,
    val phone: String,
    val cnic: String,
    val email: String,
    val role: String,
    val name: String?,
    val address: String?,
    val lastLocation: LocationPoint?
)
