package pe.platadiaria.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsRow(
    @PrimaryKey val id: Int = 1,
    val onboarded: Boolean, val name: String, val freq: String, val income: Double, val profile: String,
    val currency: String, val dests: String, val openingBalance: Double, val remindersOn: Boolean, val sharedOn: Boolean,
)

@Entity(tableName = "envelopes")
data class EnvelopeRow(@PrimaryKey val id: String, val name: String, val assigned: Double, val color: Long, val icon: String, val position: Int)

@Entity(tableName = "txs")
data class TxRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val type: String, val cat: String, val amount: Double, val note: String, val epochDay: Long)

@Entity(tableName = "goals")
data class GoalRow(@PrimaryKey val id: String, val name: String, val amount: Double, val target: Double, val color: Long, val position: Int)

@Entity(tableName = "contributions")
data class ContributionRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val goalId: String, val amount: Double, val epochDay: Long)

@Entity(tableName = "closes")
data class CloseRow(@PrimaryKey val key: String, val startDay: Long, val label: String, val saved: Double, val result: String, val summary: String)
