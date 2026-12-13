package com.example.dhikrreminder

import android.content.Context

class DhikrRepository(context: Context) {

    private val prefs = context.getSharedPreferences("dhikr_prefs", Context.MODE_PRIVATE)

    fun getAllDhikr(): List<DhikrItem> = listOf(
        DhikrItem(1, "أذكار", "سُبْحَانَ اللَّهِ"),
        DhikrItem(2, "أذكار", "الْحَمْدُ لِلَّهِ"),
        DhikrItem(3, "الصلاة على النبي", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ"),
        DhikrItem(4, "آيات قرآنية", "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾"),
        DhikrItem(5, "أذكار", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ")
    )

    fun getFilteredDhikr(category: String): List<DhikrItem> {
        val all = getAllDhikr()
        return if (category == "الكل") all else all.filter { it.category == category }
    }

    fun getState(): ReminderState {
        val intervalName = prefs.getString("interval", RepeatInterval.EVERY_1_HOUR.name)
            ?: RepeatInterval.EVERY_1_HOUR.name
        val interval = runCatching { RepeatInterval.valueOf(intervalName) }
            .getOrDefault(RepeatInterval.EVERY_1_HOUR)

        return ReminderState(
            currentIndex = prefs.getInt("current_index", 1).coerceAtLeast(1),
            cycleCount = prefs.getInt("cycle_count", 1).coerceAtLeast(1),
            interval = interval,
            selectedCategory = prefs.getString("category", "الكل") ?: "الكل"
        )
    }

    fun saveSettings(category: String, interval: RepeatInterval) {
        val prevCategory = prefs.getString("category", "الكل")
        prefs.edit()
            .putString("category", category)
            .putString("interval", interval.name)
            .apply()

        if (prevCategory != category) {
            prefs.edit()
                .putInt("current_index", 1)
                .putInt("cycle_count", 1)
                .apply()
        }
    }

    fun consumeNextDhikr(): Pair<DhikrItem?, ReminderState> {
        val state = getState()
        val list = getFilteredDhikr(state.selectedCategory)
        if (list.isEmpty()) return null to state

        val safeIndex = state.currentIndex.coerceIn(1, list.size)
        val currentItem = list[safeIndex - 1]

        val nextIndex: Int
        val nextCycle: Int
        if (safeIndex < list.size) {
            nextIndex = safeIndex + 1
            nextCycle = state.cycleCount
        } else {
            nextIndex = 1
            nextCycle = state.cycleCount + 1
        }

        prefs.edit()
            .putInt("current_index", nextIndex)
            .putInt("cycle_count", nextCycle)
            .apply()

        val updatedState = state.copy(currentIndex = nextIndex, cycleCount = nextCycle)
        return currentItem to updatedState
    }
}
