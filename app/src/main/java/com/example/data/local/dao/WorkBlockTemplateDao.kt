package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.model.TemplateCycle
import com.example.data.local.model.TemplateWithCycles
import com.example.data.local.model.WorkBlockTemplate
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Work Block Templates and their 5 constituent cycles.
 */
@Dao
interface WorkBlockTemplateDao {

    @Transaction
    @Query("SELECT * FROM work_block_templates ORDER BY isDefault DESC, createdAt ASC")
    fun getAllTemplatesWithCycles(): Flow<List<TemplateWithCycles>>

    @Transaction
    @Query("SELECT * FROM work_block_templates WHERE id = :id")
    fun getTemplateWithCycles(id: Long): Flow<TemplateWithCycles?>

    @Transaction
    @Query("SELECT * FROM work_block_templates WHERE id = :id")
    suspend fun getTemplateWithCyclesOnce(id: Long): TemplateWithCycles?

    @Transaction
    @Query("SELECT * FROM work_block_templates WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultTemplateWithCycles(): TemplateWithCycles?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WorkBlockTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycles(cycles: List<TemplateCycle>)

    @Update
    suspend fun updateTemplate(template: WorkBlockTemplate)

    @Query("DELETE FROM template_cycles WHERE templateId = :templateId")
    suspend fun deleteCyclesForTemplate(templateId: Long)

    @Query("DELETE FROM work_block_templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)
}
