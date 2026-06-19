package com.nigehban.nigehban.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface ApiService {

    // --- Auth Endpoints ---
    @POST("auth/register")
    fun register(@Body request: RegisterRequest): Call<AuthResponse>

    @POST("auth/login")
    fun login(@Body request: LoginRequest): Call<AuthResponse>

    @POST("auth/refresh")
    fun refresh(@Body request: TokenRefreshRequest): Call<TokenRefreshResponse>

    @POST("auth/logout")
    fun logout(@Body request: LogoutRequest): Call<GenericResponse>

    // --- Profile Endpoints ---
    @GET("profile")
    fun getProfile(): Call<ProfileResponse>

    @POST("profile/contacts")
    fun addContact(@Body request: AddContactRequest): Call<AddContactResponse>

    @DELETE("profile/contacts/{contactId}")
    fun removeContact(@Path("contactId") contactId: String): Call<GenericResponse>

    // --- SOS Endpoints ---
    @POST("sos/start")
    fun startSos(@Body request: SosStartRequest): Call<SosSessionResponse>

    @POST("sos/ping")
    fun pingSos(@Body request: SosPingRequest): Call<SosSessionResponse>

    @POST("sos/close")
    fun closeSos(): Call<SosSessionResponse>

    // --- Laws Endpoints ---
    @GET("laws")
    fun getLaws(): Call<LawResponse>

    // --- Incidents Endpoints ---
    @Multipart
    @POST("incidents")
    fun reportIncident(
        @Part("category") category: RequestBody,
        @Part("description") description: RequestBody,
        @Part("longitude") longitude: RequestBody,
        @Part("latitude") latitude: RequestBody,
        @Part media: List<MultipartBody.Part>?
    ): Call<IncidentResponse>

    @GET("incidents/my")
    fun getMyIncidents(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Call<IncidentsListResponse>

    @GET("incidents/{id}")
    fun getIncidentDetails(@Path("id") incidentId: String): Call<IncidentDetailsResponse>

    // --- Routes Safety Endpoints ---
    @GET("routes/safety")
    fun getRouteSafety(
        @Query("origin") origin: String,
        @Query("destination") destination: String
    ): Call<RouteSafetyResponse>

    // --- Community Help Endpoints ---
    @POST("community/alert")
    fun createCommunityAlert(@Body request: CommunityAlertRequest): Call<CommunityAlertResponse>

    @POST("community/alert/{alertId}/close")
    fun closeCommunityAlert(@Path("alertId") alertId: String): Call<CommunityAlertResponse>

    @GET("community/alerts/nearby")
    fun getNearbyAlerts(
        @Query("longitude") longitude: Double,
        @Query("latitude") latitude: Double,
        @Query("radius") radius: Int = 2000
    ): Call<NearbyAlertsResponse>

    @POST("community/alert/{alertId}/respond")
    fun respondToAlert(@Path("alertId") alertId: String): Call<RespondAlertResponse>

    @GET("community/chats")
    fun getChats(): Call<ChatsListResponse>

    @GET("community/chats/{chatId}")
    fun getChatDetails(@Path("chatId") chatId: String): Call<ChatDetailsResponse>

    @POST("community/chats/{chatId}/message")
    fun sendChatMessage(
        @Path("chatId") chatId: String,
        @Body request: SendMessageRequest
    ): Call<SendMessageResponse>

    // --- Safety Resources & Helplines ---
    @GET("emergency-contacts")
    fun getEmergencyContacts(): Call<EmergencyContactResponse>

    // --- Profile Updates ---
    @PATCH("profile")
    fun updateProfile(@Body request: UpdateProfileRequest): Call<ProfileResponse>

    // --- Guardian Safety Endpoints ---
    @GET("profile/guardian/alerts")
    fun getWardAlerts(): Call<GuardianAlertsResponse>

    @GET("profile/guardian/locations")
    fun getWardLocations(): Call<GuardianWardsLocationsResponse>

    @POST("profile/guardian/trigger-alert/{userId}")
    fun triggerSosForWard(@Path("userId") userId: String): Call<GenericResponse>

    @POST("profile/guardian/request-location/{userId}")
    fun requestLocationForWard(@Path("userId") userId: String): Call<GenericResponse>
}
