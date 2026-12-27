package dev.abdulsamad.unbutton.update

/** A release version such as 1.2.3. No Android types, so it is unit testable. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

    override fun toString() = "$major.$minor.$patch"

    companion object {
        private val PATTERN = Regex("""(\d{1,2})\.(\d{1,2})\.(\d{1,2})""")

        fun parse(text: String): AppVersion? =
            PATTERN.matchEntire(text)?.destructured?.let { (a, b, c) -> AppVersion(a.toInt(), b.toInt(), c.toInt()) }
    }
}

/** Decides when to look for an update. No Android types, so it is unit testable. */
object UpdatePolicy {
    private const val WEEK_MS = 7 * 24 * 60 * 60 * 1000L

    /** Also true when the clock moved back, which happens on old phones after an empty battery. */
    fun isDue(lastCheckMs: Long, nowMs: Long): Boolean = nowMs - lastCheckMs !in 0 until WEEK_MS
}
