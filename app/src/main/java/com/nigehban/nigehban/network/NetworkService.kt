package com.nigehban.nigehban.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import io.socket.client.IO
import io.socket.client.Socket
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkService {
    private const val TAG = "NetworkService"
    private const val PREFS_NAME = "NigehbanPrefs"
    private const val KEY_ACCESS_TOKEN = "accessToken"
    private const val KEY_REFRESH_TOKEN = "refreshToken"
    private const val KEY_SERVER_IP = "serverIp"
    private const val KEY_USER_ID = "userId"
    private const val KEY_USER_PHONE = "userPhone"
    private const val KEY_USER_CNIC = "userCnic"
    private const val KEY_USER_EMAIL = "userEmail"
    private const val KEY_USER_NAME = "userName"
    private const val KEY_USER_ADDRESS = "userAddress"

    private lateinit var prefs: SharedPreferences
    private var retrofit: Retrofit? = null
    var api: ApiService? = null
        private set

    var socket: Socket? = null
        private set

    // Current config
    var serverIp: String = ""
        private set

    var accessToken: String? = null
        private set
    var refreshToken: String? = null
        private set
    var userId: String? = null
        private set
    var userPhone: String? = null
        private set
    var userCnic: String? = null
        private set
    var userEmail: String? = null
        private set
    var userName: String? = null
        private set
    var userAddress: String? = null
        private set

    fun initialize(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaultIp = context.getString(com.nigehban.nigehban.R.string.default_server_ip)
        accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null)
        // Permanent server IP (bypassing SharedPreferences key check)
        serverIp = defaultIp
        userId = prefs.getString(KEY_USER_ID, null)
        userPhone = prefs.getString(KEY_USER_PHONE, null)
        userCnic = prefs.getString(KEY_USER_CNIC, null)
        userEmail = prefs.getString(KEY_USER_EMAIL, null)
        userName = prefs.getString(KEY_USER_NAME, null)
        userAddress = prefs.getString(KEY_USER_ADDRESS, null)

        buildClient()
        connectSocket()
    }

    fun updateServerIp(ip: String) {
        serverIp = ip
        // Permanent server IP (do not store updated local IP in SharedPreferences key)
        buildClient()
        connectSocket()
    }

    fun saveAuth(token: String, refresh: String, user: UserData) {
        accessToken = token
        refreshToken = refresh
        userId = user.id
        userPhone = user.phone
        userCnic = user.cnic
        userEmail = user.email
        userName = user.name
        userAddress = user.address

        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, token)
            putString(KEY_REFRESH_TOKEN, refresh)
            putString(KEY_USER_ID, user.id)
            putString(KEY_USER_PHONE, user.phone)
            putString(KEY_USER_CNIC, user.cnic)
            putString(KEY_USER_EMAIL, user.email)
            putString(KEY_USER_NAME, user.name)
            putString(KEY_USER_ADDRESS, user.address)
            apply()
        }

        buildClient()
        connectSocket()
    }

    fun updateCachedProfile(name: String, address: String) {
        userName = name
        userAddress = address
        prefs.edit().apply {
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_ADDRESS, address)
            apply()
        }
    }

    fun clearAuth() {
        accessToken = null
        refreshToken = null
        userId = null
        userPhone = null
        userCnic = null
        userEmail = null
        userName = null
        userAddress = null

        prefs.edit().apply {
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_USER_ID)
            remove(KEY_USER_PHONE)
            remove(KEY_USER_CNIC)
            remove(KEY_USER_EMAIL)
            remove(KEY_USER_NAME)
            remove(KEY_USER_ADDRESS)
            apply()
        }

        disconnectSocket()
        buildClient()
    }

    val isLoggedIn: Boolean
        get() = accessToken != null

    fun saveTokensOnly(token: String) {
        accessToken = token
        prefs.edit().putString(KEY_ACCESS_TOKEN, token).apply()
        connectSocket()
    }

    private fun getRefreshUrl(): String {
        var base = serverIp
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            base = "http://$base"
        }
        return if (base.endsWith("/")) "${base}api/auth/refresh" else "$base/api/auth/refresh"
    }

    private fun buildClient() {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor())
            .build()

        var baseUrlString = serverIp
        if (!baseUrlString.startsWith("http://") && !baseUrlString.startsWith("https://")) {
            baseUrlString = "http://$baseUrlString"
        }
        if (!baseUrlString.endsWith("/api/")) {
            if (baseUrlString.endsWith("/")) {
                baseUrlString = "${baseUrlString}api/"
            } else {
                baseUrlString = "$baseUrlString/api/"
            }
        }

        try {
            retrofit = Retrofit.Builder()
                .baseUrl(baseUrlString)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            api = retrofit?.create(ApiService::class.java)
            Log.d(TAG, "Retrofit initialized with baseUrl: $baseUrlString")
        } catch (e: Exception) {
            Log.e(TAG, "Error building Retrofit client", e)
        }
    }

    private class AuthInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val original = chain.request()
            val builder = original.newBuilder()

            accessToken?.let {
                builder.addHeader("Authorization", "Bearer $it")
            }

            val response = chain.proceed(builder.build())

            if (response.code == 401) {
                val refresh = refreshToken
                if (refresh != null) {
                    synchronized(this) {
                        val currentToken = accessToken
                        if (currentToken != accessToken) {
                            val newRequest = original.newBuilder()
                                .header("Authorization", "Bearer $accessToken")
                                .build()
                            response.close()
                            return chain.proceed(newRequest)
                        }

                        val refreshClient = OkHttpClient.Builder()
                            .connectTimeout(10, TimeUnit.SECONDS)
                            .readTimeout(10, TimeUnit.SECONDS)
                            .build()

                        val refreshBody = JSONObject().apply {
                            put("refreshToken", refresh)
                        }.toString()

                        val refreshRequest = okhttp3.Request.Builder()
                            .url(getRefreshUrl())
                            .post(refreshBody.toRequestBody("application/json".toMediaTypeOrNull()))
                            .build()

                        try {
                            val refreshResponse = refreshClient.newCall(refreshRequest).execute()
                            if (refreshResponse.isSuccessful) {
                                val bodyStr = refreshResponse.body?.string()
                                if (bodyStr != null) {
                                    val json = JSONObject(bodyStr)
                                    if (json.optBoolean("success")) {
                                        val newAccess = json.getString("accessToken")
                                        saveTokensOnly(newAccess)

                                        response.close()
                                        val newRequest = original.newBuilder()
                                            .header("Authorization", "Bearer $newAccess")
                                            .build()
                                        return chain.proceed(newRequest)
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed auto-refresh token", e)
                        }
                    }
                }
            }

            return response
        }
    }

    // --- Socket.io Handlers ---
    fun connectSocket() {
        disconnectSocket()

        val token = accessToken ?: return
        val baseUrl = if (serverIp.startsWith("http://") || serverIp.startsWith("https://")) {
            serverIp
        } else {
            "http://$serverIp"
        }

        try {
            val opts = IO.Options().apply {
                auth = mapOf("token" to token)
                transports = arrayOf("websocket") // Force WebSocket for efficiency
            }

            socket = IO.socket(baseUrl, opts)
            socket?.on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "Socket connected to $baseUrl")
            }
            socket?.on(Socket.EVENT_CONNECT_ERROR) { args ->
                Log.e(TAG, "Socket connection error: ${args.getOrNull(0)}")
            }
            socket?.on(Socket.EVENT_DISCONNECT) {
                Log.d(TAG, "Socket disconnected")
            }

            socket?.connect()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing socket", e)
        }
    }

    fun disconnectSocket() {
        socket?.disconnect()
        socket?.off()
        socket = null
    }
}
