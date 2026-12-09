package com.skywhisper.weather.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.skywhisper.weather.data.local.dao.AiAdviceDao
import com.skywhisper.weather.data.local.dao.CityDao
import com.skywhisper.weather.data.local.dao.WeatherDao
import com.skywhisper.weather.data.local.entity.AiAdviceCacheEntity
import com.skywhisper.weather.data.local.entity.DailyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.HourlyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.SavedCityEntity
import com.skywhisper.weather.data.local.entity.WeatherNowCacheEntity

/**
 * 晴语天气的本地数据库，持久化关注城市、天气预报及 AI 建议。
 */
@Database(
    entities = [
        SavedCityEntity::class,
        WeatherNowCacheEntity::class,
        HourlyForecastCacheEntity::class,
        DailyForecastCacheEntity::class,
        AiAdviceCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    /**
     * 获取关注城市的数据访问对象。
     *
     * @return 城市 DAO。
     */
    abstract fun cityDao(): CityDao

    /**
     * 获取天气缓存的数据访问对象。
     *
     * @return 天气 DAO。
     */
    abstract fun weatherDao(): WeatherDao

    /**
     * 获取 AI 建议缓存的数据访问对象。
     *
     * @return AI 建议 DAO。
     */
    abstract fun aiAdviceDao(): AiAdviceDao

    /**
     * 管理进程内共享的数据库实例及数据库文件名。
     */
    companion object {
        /** Room 持久化数据库文件名。 */
        const val DATABASE_NAME = "skywhisper_local.db"

        /** 为旧版缓存补齐预警正文和类型，保留已关注城市与所有已有缓存。 */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            /**
             * 为实时天气缓存加上可空的预警详情列。
             *
             * @param database 正在升级的本地 SQLite 数据库。
             * @return 完成后返回 Unit。
             */
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE weather_now_cache ADD COLUMN warning_type_name TEXT")
                database.execSQL("ALTER TABLE weather_now_cache ADD COLUMN warning_text TEXT")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        /**
         * 获取或首次构建线程安全的数据库单例。
         *
         * @param context 用于取得应用级 Context 的 Android 上下文。
         * @return 当前进程共享的本地数据库实例。
         */
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                // 持锁后再次检查实例，只保留生命周期与进程一致的应用级 Context。
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
