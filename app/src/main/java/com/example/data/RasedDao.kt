package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RasedDao {
    // Sources
    @Query("SELECT * FROM sources ORDER BY createdAt DESC")
    fun observeSources(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE isEnabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledSources(): List<SourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSources(sources: List<SourceEntity>)

    @Update
    suspend fun updateSource(source: SourceEntity)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun deleteSourceById(id: Long)

    @Query("UPDATE sources SET unreadMentions = 0 WHERE id = :id")
    suspend fun clearSourceUnread(id: Long)

    @Query("UPDATE sources SET unreadMentions = 0")
    suspend fun clearAllSourceUnread()

    // Alert Rules
    @Query("SELECT * FROM alert_rules ORDER BY createdAt DESC")
    fun observeAlertRules(): Flow<List<AlertRuleEntity>>

    @Query("SELECT * FROM alert_rules WHERE isEnabled = 1")
    suspend fun getEnabledAlertRules(): List<AlertRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: AlertRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<AlertRuleEntity>)

    @Update
    suspend fun updateRule(rule: AlertRuleEntity)

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    // Alert Events
    @Query("SELECT * FROM alert_events ORDER BY detectedAt DESC")
    fun observeAlertEvents(): Flow<List<AlertEventEntity>>

    @Query("SELECT * FROM alert_events WHERE url = :url AND matchedKeyword = :keyword ORDER BY detectedAt DESC LIMIT 1")
    suspend fun findRecentDuplicateAlert(url: String, keyword: String): AlertEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: AlertEventEntity): Long

    @Query("UPDATE alert_events SET isRead = 1 WHERE id = :id")
    suspend fun markAlertRead(id: Long)

    @Query("UPDATE alert_events SET isRead = 1")
    suspend fun markAllAlertsRead()

    @Query("DELETE FROM alert_events WHERE id = :id")
    suspend fun deleteAlertById(id: Long)

    // Business Summaries
    @Query("SELECT * FROM business_summaries ORDER BY createdAt DESC")
    fun observeSummaries(): Flow<List<BusinessSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummary(summary: BusinessSummaryEntity): Long

    @Query("DELETE FROM business_summaries WHERE id = :id")
    suspend fun deleteSummaryById(id: Long)

    // Chat Messages
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()
}
