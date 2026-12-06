package com.aha.wealth.data.goal

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.aha.wealth.data.asset.AssetEntity

/** F-011: a goal. The target is a whole VND amount stored as text, the deadline a `yyyy-MM` month. */
@Entity(tableName = "goal", indices = [Index(value = ["name_key"])])
data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_key") val nameKey: String,
    @ColumnInfo(name = "target_amount") val targetAmount: String,
    val currency: String,
    @ColumnInfo(name = "target_month") val targetMonth: String?,
    val description: String?,
    val status: String,
    @ColumnInfo(name = "status_changed_at") val statusChangedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** F-012: a whole percent of one asset given to one goal. Deleting either side deletes the share. */
@Entity(
    tableName = "goal_allocation",
    primaryKeys = ["goal_id", "asset_id"],
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["asset_id"])],
)
data class GoalAllocationEntity(
    @ColumnInfo(name = "goal_id") val goalId: String,
    @ColumnInfo(name = "asset_id") val assetId: String,
    val percent: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
