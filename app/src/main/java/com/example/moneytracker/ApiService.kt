package com.example.moneytracker

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

// ---------- 通用 ----------
data class PingResponse(val code: Int, val msg: String)

data class UserDto(
    val id: Int,
    val username: String?,
    val nickname: String,
    val avatar: String
)

// ---------- 登录/注册 ----------
data class RegisterRequest(
    val username: String,
    val password: String,
    val nickname: String = ""
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class AuthResponse(
    val code: Int,
    val token: String,
    val user: UserDto
)

// ---------- /api/me ----------
data class MeResponse(
    val code: Int,
    val user: UserDto
)

// ---------- /api/test-db ----------
data class TestDbResponse(
    val code: Int,
    val count: Int,
    val users: List<TestUser>
)

data class TestUser(
    val id: Int,
    val openid: String,
    val nickname: String
)

interface ApiService {
    @GET("/api/ping")
    suspend fun ping(): PingResponse

    @GET("/api/test-db")
    suspend fun testDb(): TestDbResponse

    @POST("/api/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("/api/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("/api/me")
    suspend fun me(): MeResponse
}