package com.adeelit.pdf.di

import android.content.Context
import androidx.room.Room
import com.adeelit.pdf.data.local.AdeelPdfDatabase
import com.adeelit.pdf.data.local.MIGRATION_3_4
import com.adeelit.pdf.data.local.MIGRATION_4_5
import com.adeelit.pdf.data.local.MIGRATION_5_6
import com.adeelit.pdf.data.local.MIGRATION_6_7
import com.adeelit.pdf.data.local.dao.CloudDeletionDao
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AdeelPdfDatabase {
        return Room.databaseBuilder(
            context,
            AdeelPdfDatabase::class.java,
            "adeel_pdf_database"
        ).addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build()
    }

    @Provides
    fun provideCloudDeletionDao(database: AdeelPdfDatabase): CloudDeletionDao {
        return database.cloudDeletionDao()
    }

    @Provides
    fun provideHistoryDao(database: AdeelPdfDatabase): PdfHistoryDao {
        return database.historyDao()
    }

    @Provides
    fun provideTrashDao(database: AdeelPdfDatabase): TrashDao {
        return database.trashDao()
    }
}
