package com.eren.cirak.veri

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CirakDao {
    // Paketler
    @Query("SELECT * FROM paket ORDER BY eklenme, id")
    fun paketlerAkis(): Flow<List<PaketEntity>>

    @Query("SELECT * FROM paket ORDER BY eklenme, id")
    suspend fun paketler(): List<PaketEntity>

    @Query("SELECT * FROM paket WHERE id = :id")
    suspend fun paket(id: String): PaketEntity?

    @Query("SELECT COUNT(*) FROM paket")
    suspend fun paketSayisi(): Int

    @Upsert
    suspend fun paketYaz(paket: PaketEntity)

    // Modüller ve takımyıldızlar
    @Query("SELECT * FROM modul")
    fun modullerAkis(): Flow<List<ModulEntity>>

    @Query("SELECT * FROM modul")
    suspend fun moduller(): List<ModulEntity>

    @Upsert
    suspend fun modullerYaz(moduller: List<ModulEntity>)

    @Query("SELECT * FROM yildiz")
    fun yildizlarAkis(): Flow<List<YildizEntity>>

    @Upsert
    suspend fun yildizlarYaz(yildizlar: List<YildizEntity>)

    @Query("SELECT * FROM cizgi")
    fun cizgilerAkis(): Flow<List<CizgiEntity>>

    @Upsert
    suspend fun cizgilerYaz(cizgiler: List<CizgiEntity>)

    // Görevler
    @Query("SELECT * FROM gorev WHERE arsiv = 0")
    fun aktifGorevlerAkis(): Flow<List<GorevEntity>>

    @Query("SELECT * FROM gorev WHERE arsiv = 0")
    suspend fun aktifGorevler(): List<GorevEntity>

    @Query("SELECT * FROM gorev")
    fun tumGorevlerAkis(): Flow<List<GorevEntity>>

    @Query("SELECT * FROM gorev")
    suspend fun tumGorevler(): List<GorevEntity>

    @Query("SELECT * FROM gorev WHERE `key` = :key")
    suspend fun gorev(key: String): GorevEntity?

    @Query("SELECT * FROM gorev WHERE `key` = :key")
    fun gorevAkis(key: String): Flow<GorevEntity?>

    @Query("SELECT * FROM gorev WHERE paketId = :paketId")
    suspend fun paketGorevleri(paketId: String): List<GorevEntity>

    @Upsert
    suspend fun gorevlerYaz(gorevler: List<GorevEntity>)

    @Query("UPDATE gorev SET arsiv = 1 WHERE `key` IN (:keys)")
    suspend fun arsivle(keys: List<String>)

    // İlerleme
    @Query("SELECT * FROM ilerleme")
    fun ilerlemelerAkis(): Flow<List<IlerlemeEntity>>

    @Query("SELECT * FROM ilerleme")
    suspend fun ilerlemeler(): List<IlerlemeEntity>

    @Query("SELECT * FROM ilerleme WHERE gorevKey = :key")
    suspend fun ilerleme(key: String): IlerlemeEntity?

    @Query("SELECT * FROM ilerleme WHERE gorevKey = :key")
    fun ilerlemeAkis(key: String): Flow<IlerlemeEntity?>

    @Upsert
    suspend fun ilerlemeYaz(ilerleme: IlerlemeEntity)

    // Enerji kayıtları
    @Upsert
    suspend fun enerjiYaz(kayit: EnerjiKaydiEntity)

    @Query("SELECT * FROM enerji_kaydi ORDER BY tarih")
    fun enerjiKayitlariAkis(): Flow<List<EnerjiKaydiEntity>>

    @Query("SELECT * FROM enerji_kaydi ORDER BY tarih")
    suspend fun enerjiKayitlari(): List<EnerjiKaydiEntity>

    @Query("SELECT * FROM enerji_kaydi WHERE tarih = :tarih")
    suspend fun enerjiKaydi(tarih: String): EnerjiKaydiEntity?
}
