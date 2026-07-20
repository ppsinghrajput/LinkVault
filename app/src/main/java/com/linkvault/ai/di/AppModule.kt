package com.linkvault.ai.di

import android.content.Context
import androidx.room.Room
import com.linkvault.ai.data.local.BookmarkDao
import com.linkvault.ai.data.local.CollectionDao
import com.linkvault.ai.data.local.LinkVaultDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LinkVaultDatabase =
        Room.databaseBuilder(context, LinkVaultDatabase::class.java, "linkvault.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideBookmarkDao(db: LinkVaultDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    fun provideCollectionDao(db: LinkVaultDatabase): CollectionDao = db.collectionDao()
}
