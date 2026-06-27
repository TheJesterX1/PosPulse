package com.pospulse.core.di

import android.content.Context
import androidx.room.Room
import com.pospulse.core.data.db.*
import com.pospulse.core.data.repository.*
import dagger.Binds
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
    fun provideDatabase(@ApplicationContext ctx: Context): PosPulseDatabase =
        Room.databaseBuilder(ctx, PosPulseDatabase::class.java, PosPulseDatabase.DB_NAME)
            .addCallback(DatabaseSeeder(ctx))
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideStoreConfigDao(db: PosPulseDatabase) = db.storeConfigDao()
    @Provides fun provideStaffDao(db: PosPulseDatabase)       = db.staffDao()
    @Provides fun provideCategoryDao(db: PosPulseDatabase)    = db.categoryDao()
    @Provides fun provideProductDao(db: PosPulseDatabase)     = db.productDao()
    @Provides fun provideSaleDao(db: PosPulseDatabase)        = db.saleDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindProductRepo(impl: ProductRepositoryImpl): ProductRepository
    @Binds @Singleton abstract fun bindSaleRepo(impl: SaleRepositoryImpl)      : SaleRepository
    @Binds @Singleton abstract fun bindStoreRepo(impl: StoreRepositoryImpl)    : StoreRepository
    @Binds @Singleton abstract fun bindStaffRepo(impl: StaffRepositoryImpl)    : StaffRepository
}
