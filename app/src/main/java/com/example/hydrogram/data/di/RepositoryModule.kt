package com.example.hydrogram.data.di

import com.example.hydrogram.data.repository.AuthRepositoryImpl
import com.example.hydrogram.data.repository.ChatRepositoryImpl
import com.example.hydrogram.data.repository.ImageSaverRepositoryImpl
import com.example.hydrogram.data.repository.InboxRepositoryImpl
import com.example.hydrogram.data.repository.LocationRepositoryImpl
import com.example.hydrogram.data.repository.NotificationRepositoryImpl
import com.example.hydrogram.data.repository.PresenceRepositoryImpl
import com.example.hydrogram.data.repository.StorageRepositoryImpl
import com.example.hydrogram.data.repository.UserRepositoryImpl
import com.example.hydrogram.domain.repository.AuthRepository
import com.example.hydrogram.domain.repository.ChatRepository
import com.example.hydrogram.domain.repository.ImageSaverRepository
import com.example.hydrogram.domain.repository.InboxRepository
import com.example.hydrogram.domain.repository.LocationRepository
import com.example.hydrogram.domain.repository.NotificationRepository
import com.example.hydrogram.domain.repository.PresenceRepository
import com.example.hydrogram.domain.repository.StorageRepository
import com.example.hydrogram.domain.repository.UserRepository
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
    abstract fun bindChatRepository(
        chatImpl: ChatRepositoryImpl,
    ): ChatRepository

    @Binds
    @Singleton
    abstract fun bindInboxRepository(
        inboxImpl: InboxRepositoryImpl,
    ): InboxRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userImpl: UserRepositoryImpl,
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authImpl: AuthRepositoryImpl,
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bingPresenceRepository(
        presenceImpl: PresenceRepositoryImpl
    ): PresenceRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        notificationImpl: NotificationRepositoryImpl
    ): NotificationRepository

     @Binds
     @Singleton
     abstract fun bindStorageRepository(
         storageImpl: StorageRepositoryImpl,
     ) : StorageRepository

    @Binds
    @Singleton
    abstract fun bindImageSaverRepository(
        imageSaverImpl: ImageSaverRepositoryImpl,
    ) : ImageSaverRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        locationRepositoryImpl: LocationRepositoryImpl,
    ) : LocationRepository

}