package com.schmitzplex.golangkanban.data.repository

import com.schmitzplex.golangkanban.data.SessionManager
import com.schmitzplex.golangkanban.data.api.RetrofitClient
import com.schmitzplex.golangkanban.data.model.Card
import com.schmitzplex.golangkanban.data.model.Category
import com.schmitzplex.golangkanban.data.model.Status
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KanbanRepository @Inject constructor(
    retrofitClient: RetrofitClient,
    private val sessionManager: SessionManager
) {
    private val api = retrofitClient.api

    suspend fun login(username: String, password: String): Result<Unit> {
        return try {
            val response = api.login(username, password)
            val finalUrl = response.raw().request.url.toString()
            if (response.isSuccessful && !finalUrl.contains("/login")) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Invalid username or password"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout(): Result<Unit> {
        return try {
            val response = api.logout()
            sessionManager.clearSession()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Logout failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            sessionManager.clearSession()
            Result.failure(e)
        }
    }

    fun clearSession() = sessionManager.clearSession()

    suspend fun getCategories(): Result<List<Category>> {
        return try {
            val response = api.getCategories()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Failed to get categories: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStatuses(): Result<List<Status>> {
        return try {
            val response = api.getStatuses()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Failed to get statuses: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCards(): Result<List<Card>> {
        return try {
            val response = api.getCards()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Failed to get cards: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createCard(
        title: String,
        description: String,
        subtasks: String,
        status: String,
        category: String
    ): Result<Card> {
        return try {
            val response = api.createCard(title, description, subtasks, status, category)
            if (response.isSuccessful) {
                Result.success(response.body() ?: throw Exception("Empty response"))
            } else {
                Result.failure(Exception("Failed to create card: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCard(
        id: Int,
        title: String,
        description: String,
        subtasks: String
    ): Result<Unit> {
        return try {
            val response = api.updateCard(id, title, description, subtasks)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to update card: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCard(id: Int): Result<Unit> {
        return try {
            val response = api.deleteCard(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete card: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun moveCard(
        id: Int,
        status: String,
        category: String,
        order: Int = 9999
    ): Result<Unit> {
        return try {
            val response = api.moveCard(id, status, category, order)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to move card: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleSubtask(id: Int, index: Int): Result<Unit> {
        return try {
            val response = api.toggleSubtask(id, index)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to toggle subtask: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
