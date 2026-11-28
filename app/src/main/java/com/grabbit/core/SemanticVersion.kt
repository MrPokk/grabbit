package com.grabbit.core

/** Semantic version `X.Y.Z` (canonical release format; optional leading `v`, pre-release/build suffixes ignored). */
data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int =
        compareValuesBy(this, other, SemanticVersion::major, SemanticVersion::minor, SemanticVersion::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        // Canonical releases are `vX.Y.Z`; tolerate a missing leading `v` and `-pre`/`+build` suffixes.
        private val PATTERN = Regex("""^\s*v?(\d+)\.(\d+)\.(\d+)(?:[-+].*)?\s*$""")

        fun parse(raw: String): SemanticVersion? {
            val match = PATTERN.matchEntire(raw.trim()) ?: return null
            val (major, minor, patch) = match.destructured
            return SemanticVersion(major.toInt(), minor.toInt(), patch.toInt())
        }

        /** True when [latest] parses to a version strictly greater than [current]. Unparseable input is not newer. */
        fun isNewer(
            latest: String,
            current: String,
        ): Boolean {
            val latestVersion = parse(latest) ?: return false
            val currentVersion = parse(current) ?: return false
            return latestVersion > currentVersion
        }
    }
}
