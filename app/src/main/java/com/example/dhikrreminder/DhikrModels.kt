package com.example.dhikrreminder

enum class RepeatInterval(val hours: Long, val labelAr: String) {
    EVERY_1_HOUR(1, "كل ساعة"),
    EVERY_2_HOURS(2, "كل ساعتين"),
    EVERY_3_HOURS(3, "كل 3 ساعات"),
    EVERY_24_HOURS(24, "كل يوم")
}

data class DhikrItem(
    val id: Int,
    val category: String,
    val text: String
)

data class ReminderState(
    val currentIndex: Int = 1,
    val cycleCount: Int = 1,
    val interval: RepeatInterval = RepeatInterval.EVERY_1_HOUR,
    val selectedCategory: String = "الكل"
)
