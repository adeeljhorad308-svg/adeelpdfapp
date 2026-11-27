package com.adeelit.pdf.di

import com.adeelit.pdf.data.repository.AuthRepositoryImpl
import com.adeelit.pdf.data.repository.CloudSyncRepositoryImpl
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCloudSyncRepository(
        impl: CloudSyncRepositoryImpl
    ): CloudSyncRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository
}
