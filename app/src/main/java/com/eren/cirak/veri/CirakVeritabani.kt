package com.eren.cirak.veri

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [
        PaketEntity::class,
        ModulEntity::class,
        YildizEntity::class,
        CizgiEntity::class,
        GorevEntity::class,
        IlerlemeEntity::class,
        EnerjiKaydiEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class CirakVeritabani : RoomDatabase() {
    abstract fun dao(): CirakDao

    companion object {
        const val DOSYA_ADI = "cirak.db"

        /**
         * fallbackToDestructiveMigration BİLEREK kullanılmaz: kullanıcının defteri asla silinmemeli.
         * Eksik bir migration varsa uygulama veriyi silmek yerine çöker; bu, sürüm çıkmadan yakalanır.
         */
        fun olustur(context: Context): CirakVeritabani =
            Room.databaseBuilder(context, CirakVeritabani::class.java, DOSYA_ADI)
                .addMigrations(*Gocler.TUMU)
                .build()
    }
}

/**
 * Şema sürümleri arasındaki migration'lar. Her şema değişikliğinde:
 * 1. `@Database(version)` bir artırılır,
 * 2. buraya `Migration(eski, yeni)` eklenir,
 * 3. `app/schemas` altındaki yeni şema JSON'u commit edilir.
 */
object Gocler {
    val TUMU: Array<Migration> = arrayOf()
}
