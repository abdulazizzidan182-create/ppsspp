package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.GameEntry
import com.example.data.model.SaveStateSlot

@Database(
    entities = [GameEntry::class, SaveStateSlot::class],
    version = 1,
    exportSchema = false
)
abstract class PpssppDatabase : RoomDatabase() {
    abstract fun ppssppDao(): PpssppDao

    companion object {
        @Volatile
        private var INSTANCE: PpssppDatabase? = null

        fun getInstance(context: Context): PpssppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PpssppDatabase::class.java,
                    "ppsspp_hub.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
