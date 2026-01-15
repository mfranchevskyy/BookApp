package com.example.bookapptest.model

import kotlin.math.roundToInt

data class ReadingSession(
    val date: String? = null,
    val durationMillis: Long = 0L,
    val pagesRead: Int = 0,
    val readingSpeed: Int = 0, // Pages per hour
    val timestamp: Long = 0L, // Unix timestamp for sorting
    val endPage: Int = 0 // The ending page for the session
) {
    companion object {
        fun createSession(
            startPage: Int,
            endPage: Int,
            durationMillis: Long,
            date: String
        ): ReadingSession {
            val pagesRead = calculatePagesRead(startPage, endPage)
            val readingSpeed = calculateReadingSpeed(pagesRead, durationMillis)
            return ReadingSession(
                date = date,
                durationMillis = durationMillis,
                pagesRead = pagesRead,
                readingSpeed = readingSpeed,
                timestamp = System.currentTimeMillis(),
                endPage = endPage
            )
        }

        private fun calculatePagesRead(startPage: Int, endPage: Int): Int {
            return (endPage - startPage).coerceAtLeast(0)
        }

        private fun calculateReadingSpeed(pagesRead: Int, durationMillis: Long): Int {
            if (durationMillis <= 0 || pagesRead <= 0) return 0
            val hours = durationMillis / (1000.0 * 60 * 60)
            return (pagesRead / hours).roundToInt()
        }

        fun calculateAverageSpeed(sessions: List<ReadingSession>): Int {
            if (sessions.isEmpty()) return 0

            val totalPagesRead = sessions.sumOf { it.pagesRead }
            val totalDurationMillis = sessions.sumOf { it.durationMillis }

            return calculateReadingSpeed(totalPagesRead, totalDurationMillis)
        }

        fun estimateRemainingTime(
            bookPageCount: Int,
            currentProgressPages: Int,
            sessions: List<ReadingSession>
        ): String {
            val averageSpeed = calculateAverageSpeed(sessions)
            if (averageSpeed <= 0) return "N/A"

            val remainingPages = bookPageCount - currentProgressPages

            if (remainingPages <= 0) {
                // Calculate total time spent reading the book
                val totalDurationMillis = sessions.sumOf { it.durationMillis }

                val totalHours = totalDurationMillis / (1000.0 * 60 * 60) // Convert to hours
                val hours = totalHours.toInt()
                val minutes = ((totalHours - hours) * 60).toInt()

                val hourText = if (hours == 1) "hour" else "hours"
                val minuteText = if (minutes == 1) "minute" else "minutes"

                return when {
                    hours > 0 && minutes > 0 -> "Finished in $hours $hourText and $minutes $minuteText"
                    hours > 0 -> "Finished in $hours $hourText"
                    minutes > 0 -> "Finished in $minutes $minuteText"
                    else -> "Finished!"
                }
            }

            val estimatedHours = remainingPages / averageSpeed.toDouble()
            val hours = estimatedHours.toInt()
            val minutes = ((estimatedHours - hours) * 60).toInt()

            val hourText = if (hours == 1) "hour" else "hours"
            val minuteText = if (minutes == 1) "minute" else "minutes"

            return when {
                hours > 0 && minutes > 0 -> "$hours $hourText and $minutes $minuteText left"
                hours > 0 -> "$hours $hourText left"
                minutes > 0 -> "$minutes $minuteText left"
                else -> "Almost done!"
            }
        }

        fun getCurrentProgressPages(
            memorySessions: List<ReadingSession>,
            savedProgressPages: Int
        ): Int {
            val sessionProgressPages = memorySessions.maxByOrNull { it.timestamp }?.endPage ?: 0
            return maxOf(sessionProgressPages, savedProgressPages)
        }

        // Calculate overall progress percentage (integer)
        fun calculateProgressPercentage(currentProgressPages: Int, bookPageCount: Int): Int {
            if (bookPageCount <= 0) return 0
            return ((currentProgressPages.toDouble() / bookPageCount) * 100).toInt()
        }

        // Calculate session-specific progress percentage (double)
        fun calculateSessionProgressPercentage(pagesRead: Int, bookPageCount: Int): Double {
            if (bookPageCount <= 0) return 0.0
            return (pagesRead.toDouble() / bookPageCount) * 100
        }
    }
}
