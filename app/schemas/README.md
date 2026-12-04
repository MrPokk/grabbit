# Room schemas

KSP exports one JSON per database version through `room.schemaLocation` in `app/build.gradle.kts`.

Room fixes both names, so they cannot be made descriptive:

- the directory is the fully qualified `@Database` class;
- the file is `<version>.json`, matching `@Database(version = N)`.

| Path | Database | Holds |
| --- | --- | --- |
| `com.grabbit.data.db.AppDatabase/1.json` | `AppDatabase` (`grabbit.db`) | download history |
| `com.grabbit.data.ytdlp.FetchCacheDatabase/1.json` | `FetchCacheDatabase` (`fetch_cache.db`) | metadata fetch cache |

Commit a new numbered file together with its `Migration` in `data/db/Migrations.kt`. Never rename or hand-edit an exported schema: Room and migration tests resolve it by version.
