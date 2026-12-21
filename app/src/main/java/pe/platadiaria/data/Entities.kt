package pe.platadiaria.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsRow(
    @PrimaryKey val id: Int = 1,
    val onboarded: Boolean, val name: String, val freq: String, val income: Double, val profile: String,
    val currency: String, val hasSav: Boolean, val savings: Double, val carry: Double, val pctMode: Boolean,
    val remindersOn: Boolean, val sharedOn: Boolean,
    val qaNotif: Boolean, val qaHour: Int, val qaMode: String, val qaPick: String,
    val periodStart: Long, val periodCutoff: Long, val periodSeq: Int,
)

@Entity(tableName = "envelopes")
data class EnvelopeRow(
    @PrimaryKey val id: String, val name: String, val assigned: Double, val color: Long, val icon: String, val position: Int,
    val fixed: Boolean, val payDay: Int, val paid: Boolean, val hist: String, val cov: Double, val archived: Boolean,
)

@Entity(tableName = "txs")
data class TxRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val type: String, val cat: String, val amount: Double, val note: String, val epochDay: Long,
    val fromTotal: Boolean = false, val distributed: Boolean = false)

@Entity(tableName = "goals")
data class GoalRow(@PrimaryKey val id: String, val name: String, val amount: Double, val target: Double, val color: Long, val position: Int)

@Entity(tableName = "contributions")
data class ContributionRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val goalId: String, val amount: Double, val epochDay: Long)

@Entity(tableName = "closes")
data class CloseRow(@PrimaryKey val key: String, val startDay: Long, val label: String, val saved: Double, val result: String, val summary: String)

/** Categorías auxiliares: kind = "retired" (gasto eliminado, solo para mostrar) o "income" (ingreso creado por el usuario). */
@Entity(tableName = "side_cats")
data class SideCatRow(@PrimaryKey val key: String, val kind: String, val catId: String, val name: String, val color: Long, val icon: String, val position: Int = 0)
