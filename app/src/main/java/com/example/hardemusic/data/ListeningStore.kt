package com.example.hardemusic.data

import android.content.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.database.sqlite.*
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.*

internal data class Count(val plays: Long, val last: Long)

internal class ListeningStore(context: Context) : SQLiteOpenHelper(context, "listening.db", null, 2) {
    private val prefs = context.getSharedPreferences("library_options", Context.MODE_PRIVATE)
    private val favoritesState = MutableStateFlow(prefs.getStringSet("hearts", null)?.toSet().orEmpty())
    val favorites = favoritesState.asStateFlow()
    private val countsState = MutableStateFlow<Map<String, Count>>(emptyMap())
    val counts = countsState.asStateFlow()
    var sort by androidx.compose.runtime.mutableStateOf(prefs.getInt("order", 0).coerceIn(0, 5))
        private set
    var reverse by androidx.compose.runtime.mutableStateOf(prefs.getBoolean("reverse", false))
        private set
    @OptIn(ExperimentalCoroutinesApi::class)
    private val serial = Dispatchers.IO.limitedParallelism(1)
    private val writer = CoroutineScope(SupervisorJob() + serial + CoroutineExceptionHandler { _, error ->
        android.util.Log.e("HardMusic", "Statistics write failed", error)
    })
    private var start = -1L
    private var pending = 0L
    private var elapsed = 0L
    private var counted = false
    private var length = 0
    private var song: Song? = null

    init {
        writer.launch { refresh() }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE listens(id TEXT, title TEXT, artist TEXT, album TEXT,
            day TEXT, hour INTEGER, plays INTEGER, ms INTEGER, last INTEGER, skips INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id, day, hour))""")
        db.execSQL("CREATE INDEX listens_day ON listens(day)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        if (old < 2) db.execSQL("ALTER TABLE listens ADD COLUMN skips INTEGER NOT NULL DEFAULT 0")
    }

    fun order(index: Int, descending: Boolean) {
        sort = index
        reverse = descending
        prefs.edit().putInt("order", index).putBoolean("reverse", descending).apply()
    }

    fun toggle(id: String) {
        val old = favorites.value
        hearts(if (id in old) old - id else old + id)
    }
    fun remove(ids: Set<String>) = hearts(favorites.value - ids)
    private fun hearts(next: Set<String>) {
        favoritesState.value = next
        prefs.edit().putStringSet("hearts", next).apply()
    }

    fun begin(track: Song) {
        finish()
        song = track
        counted = false
        elapsed = 0
        length = 0
    }

    // Only advancing audio counts. Seeking does not add the distance jumped.
    fun skip() = tick(false, length, flush = true, skipped = true)

    fun tick(playing: Boolean, duration: Int, flush: Boolean = false, skipped: Boolean = false) {
        val track = song ?: return
        if (duration > 0) length = duration
        val now = SystemClock.elapsedRealtime()
        if (start >= 0) {
            val diff = now - start
            pending += diff
            elapsed += diff
        }
        start = if (playing) now else -1
        val play = !counted && elapsed >= ListeningRules.threshold(length)
        if (!skipped && ((!flush && playing && pending < 15000 && !play) || pending == 0L)) return
        if (play) counted = true
        val time = System.currentTimeMillis()
        val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault())
        val amount = pending
        pending = 0
        val id = track.uri.toString()
        writer.launch {
            val db = writableDatabase
            db.beginTransaction()
            try {
                val key = arrayOf(id, at.toLocalDate().toString(), at.hour.toString())
                db.execSQL("INSERT OR IGNORE INTO listens(id,title,artist,album,day,hour,plays,ms,last) VALUES(?,?,?,?,?,?,0,0,0)",
                    arrayOf(id, track.title, track.artist, track.albumName.orEmpty(), key[1], key[2]))
                db.execSQL("UPDATE listens SET ms=ms+?, plays=plays+?, skips=skips+?, last=? WHERE id=? AND day=? AND hour=?",
                    arrayOf(amount, if (play) 1 else 0, if (skipped) 1 else 0, time, *key))
                db.setTransactionSuccessful()
            } finally { db.endTransaction() }
            if (play) {
                val before = counts.value[id]?.plays ?: 0
                countsState.value = counts.value + (id to Count(before + 1, time))
            }
        }
    }

    fun finish() {
        tick(false, length, true)
        song = null
        start = -1
    }
    fun shutdown() {
        finish()
        writer.launch { close(); writer.cancel() }
    }
    private fun refresh() {
        countsState.value = readableDatabase.rawQuery(
            "SELECT id,SUM(plays),MAX(last) FROM listens GROUP BY id HAVING SUM(plays)>0", null
        ).use { c -> buildMap {
            while (c.moveToNext()) put(c.getString(0), Count(c.getLong(1), c.getLong(2)))
        } }
    }
    suspend fun report(from: LocalDate, until: LocalDate): List<Listen> {
        tick(start >= 0, length, true)
        return withContext(serial) {
            readableDatabase.rawQuery("SELECT id,title,artist,album,day,hour,plays,ms,skips FROM listens WHERE day>=? AND day<?",
                arrayOf(from.toString(), until.toString())).use { c -> buildList {
                while (c.moveToNext()) add(Listen(c.getString(0), c.getString(1), c.getString(2),
                    c.getString(3), LocalDate.parse(c.getString(4)), c.getInt(5), c.getLong(6), c.getLong(7), c.getLong(8)))
            } }
        }
    }
}
