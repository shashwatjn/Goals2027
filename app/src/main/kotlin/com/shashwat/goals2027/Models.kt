package com.shashwat.goals2027

enum class GType { NUMBER, MILESTONES, STREAK, COUNTER, MONTHLY }

data class Entry(val date: String, val value: Double)

data class Milestone(
    val title: String,
    val due: String,
    val done: Boolean = false,
    val doneOn: String = ""
)

data class Win(val date: String, val text: String)

data class Review(
    val week: String,
    val date: String,
    val moved: String,
    val didnt: String,
    val fix: String,
    val energy: Int,
    val rest: Boolean
)

data class Goal(
    val id: String,
    val title: String,
    val emoji: String,
    val type: GType,
    val start: Double = 0.0,
    val target: Double = 0.0,
    val unit: String = "",
    val lowerIsBetter: Boolean = false,
    val deadline: String = "",
    val entries: List<Entry> = emptyList(),
    val milestones: List<Milestone> = emptyList(),
    val days: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val accent: Long = 0xFFF5A524
)

data class Status(val label: String, val kind: Int) // 0 neutral, 1 on track, 2 behind, 3 done

data class Quote(val text: String, val author: String, val rest: Boolean)
