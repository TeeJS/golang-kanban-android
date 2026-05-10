package com.schmitzplex.golangkanban.data.api

import com.schmitzplex.golangkanban.data.model.Card
import com.schmitzplex.golangkanban.data.model.Category
import com.schmitzplex.golangkanban.data.model.Status
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface KanbanApi {
    @GET("api/categories")
    suspend fun getCategories(): Response<List<Category>>

    @GET("api/statuses")
    suspend fun getStatuses(): Response<List<Status>>

    @GET("api/cards")
    suspend fun getCards(): Response<List<Card>>

    @FormUrlEncoded
    @POST("login")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<Unit>

    @POST("logout")
    suspend fun logout(): Response<Unit>

    @FormUrlEncoded
    @POST("card")
    suspend fun createCard(
        @Field("title") title: String,
        @Field("description") description: String?,
        @Field("subtasks") subtasks: String?,
        @Field("status") status: String?,
        @Field("category") category: String?
    ): Response<Card>

    @FormUrlEncoded
    @POST("card/{id}/update")
    suspend fun updateCard(
        @Path("id") id: Int,
        @Field("title") title: String,
        @Field("description") description: String?,
        @Field("subtasks") subtasks: String?
    ): Response<Unit>

    @POST("card/{id}/delete")
    suspend fun deleteCard(@Path("id") id: Int): Response<Unit>

    @FormUrlEncoded
    @POST("card/{id}/move")
    suspend fun moveCard(
        @Path("id") id: Int,
        @Field("status") status: String,
        @Field("category") category: String,
        @Field("order") order: Int
    ): Response<Unit>

    @POST("card/{id}/subtask/{index}")
    suspend fun toggleSubtask(
        @Path("id") id: Int,
        @Path("index") index: Int
    ): Response<Unit>
}
