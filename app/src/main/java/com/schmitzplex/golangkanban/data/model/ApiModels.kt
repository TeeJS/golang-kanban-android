package com.schmitzplex.golangkanban.data.model

import com.google.gson.annotations.SerializedName

data class DueOn(
    @SerializedName("Time") val time: String?,
    @SerializedName("Valid") val valid: Boolean
)

data class Card(
    @SerializedName("ID") val id: Int,
    @SerializedName("Title") val title: String,
    @SerializedName("Description") val description: String?,
    @SerializedName("Subtasks") val subtasks: String?,
    @SerializedName("Status") val status: String,
    @SerializedName("Category") val category: String,
    @SerializedName("CardOrder") val cardOrder: Int,
    @SerializedName("CreatedAt") val createdAt: String,
    @SerializedName("UpdatedAt") val updatedAt: String,
    @SerializedName("DueOn") val dueOn: DueOn?
)

data class Category(
    @SerializedName(value = "ID", alternate = ["id", "Id"])
    val id: Int,
    @SerializedName(value = "Name", alternate = ["name"])
    val name: String,
    @SerializedName(value = "Slug", alternate = ["slug"])
    val slug: String,
    @SerializedName(value = "RowOrder", alternate = ["row_order", "rowOrder"])
    val rowOrder: Int,
    @SerializedName(value = "Locked", alternate = ["locked"])
    val locked: Boolean
)

data class Status(
    @SerializedName(value = "ID", alternate = ["id", "Id"])
    val id: Int,
    @SerializedName(value = "Name", alternate = ["name"])
    val name: String,
    @SerializedName(value = "Slug", alternate = ["slug"])
    val slug: String,
    @SerializedName(value = "ColOrder", alternate = ["col_order", "colOrder"])
    val colOrder: Int,
    @SerializedName(value = "Locked", alternate = ["locked"])
    val locked: Boolean
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val error: String?
)

data class OrderUpdatePayload(
    val category: String,
    val status: String,
    val order: List<Int>
)
