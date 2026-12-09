package com.skywhisper.weather.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.skywhisper.weather.data.local.entity.SavedCityEntity
import kotlinx.coroutines.flow.Flow

/**
 * 管理关注城市、列表排序与首页默认城市的本地数据访问对象。
 */
@Dao
abstract class CityDao {
    /**
     * 持续观察所有关注城市，排序序号相同时按城市 ID 排序。
     *
     * @return 按 sortOrder 升序排列的城市列表数据流。
     */
    @Query("SELECT * FROM saved_cities ORDER BY sort_order ASC, city_id ASC")
    abstract fun observeAll(): Flow<List<SavedCityEntity>>

    /**
     * 按城市 ID 查询一条关注记录。
     *
     * @param cityId 要查询的城市 ID。
     * @return 对应的城市记录，城市未保存时为 null。
     */
    @Query("SELECT * FROM saved_cities WHERE city_id = :cityId")
    abstract suspend fun getById(cityId: String): SavedCityEntity?

    /**
     * 统计本地关注城市数。
     *
     * @return 已保存的城市总数。
     */
    @Query("SELECT COUNT(*) FROM saved_cities")
    abstract suspend fun count(): Int

    /**
     * 添加关注城市，忽略重复城市，并将首个城市设为默认。
     *
     * @param city 要添加的城市记录。
     * @return 新增记录的 SQLite 行 ID，城市已存在时为 -1。
     */
    @Transaction
    open suspend fun insert(city: SavedCityEntity): Long {
        // 在同一事务中判断首个城市和写入，避免并发添加时重复设置默认城市。
        val makeDefault = city.isDefault || count() == 0
        val rowId = insertRow(city.copy(isDefault = false))
        if (rowId != -1L && makeDefault) {
            markAsOnlyDefault(city.cityId)
        }
        return rowId
    }

    /**
     * 更新已保存的城市资料，设为默认时同步清除其他城市的默认标记。
     *
     * @param city 更新后的完整城市记录，原添加时间应继续传入。
     * @return 受影响的行数，城市未保存时为 0。
     */
    @Transaction
    open suspend fun update(city: SavedCityEntity): Int {
        val rows = updateRow(city)
        if (rows > 0 && city.isDefault) {
            markAsOnlyDefault(city.cityId)
        }
        return rows
    }

    /**
     * 删除关注城市，关联的天气和 AI 建议缓存由 SQLite 级联删除。
     *
     * @param cityId 要删除的城市 ID。
     * @return 删除的城市行数，城市未保存时为 0。
     */
    @Query("DELETE FROM saved_cities WHERE city_id = :cityId")
    abstract suspend fun deleteById(cityId: String): Int

    /**
     * 清除关注列表中所有城市的默认标记。
     *
     * @return 清除的标记数。
     */
    @Query("UPDATE saved_cities SET is_default = 0 WHERE is_default = 1")
    abstract suspend fun clearDefaults(): Int

    /**
     * 原子地将指定城市设为唯一默认城市。
     *
     * @param cityId 要设为默认的城市 ID。
     * @return 城市存在并完成设置时为 true，城市不存在时为 false。
     */
    @Transaction
    open suspend fun setDefault(cityId: String): Boolean {
        // 先确认目标存在，避免过期的城市 ID 清空当前默认设置。
        if (getById(cityId) == null) return false
        markAsOnlyDefault(cityId)
        return true
    }

    /**
     * 插入一条城市记录，主键重复时保留原记录及其缓存。
     *
     * @param city 要插入的城市记录。
     * @return 新增记录的 SQLite 行 ID，主键已存在时为 -1。
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertRow(city: SavedCityEntity): Long

    /**
     * 就地更新城市记录，保留其外键关联的缓存。
     *
     * @param city 要更新的城市记录。
     * @return 受影响的行数。
     */
    @Update
    protected abstract suspend fun updateRow(city: SavedCityEntity): Int

    /**
     * 在同一条 SQL 中设置目标标记并清除原标记，调用方须确保目标城市存在。
     *
     * @param cityId 要设为默认的已保存城市 ID。
     * @return 完成后返回 Unit。
     */
    @Query(
        """
        UPDATE saved_cities
        SET is_default = CASE WHEN city_id = :cityId THEN 1 ELSE 0 END
        WHERE is_default = 1 OR city_id = :cityId
        """
    )
    protected abstract suspend fun markAsOnlyDefault(cityId: String)
}
