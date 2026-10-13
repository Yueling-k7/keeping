package com.example.moneytracker

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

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

// ---------- 账户 ----------
data class AccountDto(
    val id: Int,
    val name: String,
    val type: String,
    val initial_balance: Double,
    val icon: String
)

data class AccountListResponse(
    val code: Int,
    val data: List<AccountDto>
)

data class AccountCreateRequest(
    val name: String,
    val type: String,
    val initial_balance: Double = 0.0,
    val icon: String = ""
)

data class AccountCreateResponse(
    val code: Int,
    val data: AccountDto
)

data class SimpleResponse(
    val code: Int,
    val msg: String
)

// ---------- 交易 ----------
data class TransactionDto(
    val id: Int,
    val type: Int,
    val amount: Double,
    val account_id: Int,
    val to_account_id: Int?,
    val category: String,
    val remark: String,
    val trans_date: String
)

data class TransactionListResponse(
    val code: Int,
    val data: List<TransactionDto>
)

data class TransactionCreateRequest(
    val type: Int,
    val amount: Double,
    val account_id: Int,
    val to_account_id: Int? = null,
    val category: String,
    val remark: String = "",
    val trans_date: String
)

data class TransactionCreateResponse(
    val code: Int,
    val data: TransactionDto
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

    // 账户
    @GET("/api/accounts")
    suspend fun listAccounts(): AccountListResponse

    @POST("/api/accounts")
    suspend fun createAccount(@Body body: AccountCreateRequest): AccountCreateResponse

    @DELETE("/api/accounts/{id}")
    suspend fun deleteAccount(@Path("id") id: Int): SimpleResponse

    // 交易
    @GET("/api/transactions")
    suspend fun listTransactions(
        @Query("account_id") accountId: Int? = null
    ): TransactionListResponse

    @POST("/api/transactions")
    suspend fun createTransaction(
        @Body body: TransactionCreateRequest
    ): TransactionCreateResponse

    @DELETE("/api/transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: Int): SimpleResponse

    // 统计
    @GET("/api/stats/summary")
    suspend fun statsSummary(@Query("month") month: String): SummaryResponse

    @GET("/api/stats/by-category")
    suspend fun statsByCategory(
        @Query("month") month: String,
        @Query("type") type: Int = 1
    ): CategoryStatResponse

    @GET("/api/stats/trend")
    suspend fun statsTrend(@Query("months") months: Int = 6): TrendResponse
}
// ---------- 统计 ----------
data class SummaryDto(
    val month: String,
    val income: Double,
    val expense: Double,
    val balance: Double
)

data class SummaryResponse(
    val code: Int,
    val data: SummaryDto
)

data class CategoryStatDto(
    val category: String,
    val amount: Double
)

data class CategoryStatResponse(
    val code: Int,
    val data: List<CategoryStatDto>
)

data class TrendItemDto(
    val month: String,
    val income: Double,
    val expense: Double
)

data class TrendResponse(
    val code: Int,
    val data: List<TrendItemDto>
)