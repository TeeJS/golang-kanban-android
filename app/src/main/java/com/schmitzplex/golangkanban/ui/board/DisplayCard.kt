package com.schmitzplex.golangkanban.ui.board

import java.util.Date

data class DisplayCard(
    val id: Int,
    val title: String,
    val description: String?,
    val subtasks: String?,
    val status: String,
    val category: String,
    val cardOrder: Int,
    val createdAt: Date?,
    val updatedAt: String,
    val allSubtasksComplete: Boolean
)