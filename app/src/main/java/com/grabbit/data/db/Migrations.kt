package com.grabbit.data.db

import androidx.room.migration.Migration

object Migrations {
    val ALL: Array<Migration> = emptyArray()

    /** Migrations for the fetch cache database; add one for every version bump. */
    val CACHE: Array<Migration> = emptyArray()
}
