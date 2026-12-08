package com.aha.wealth.data.backup

import android.content.Context
import com.aha.wealth.core.database.AHA_DATABASE_NAME
import com.aha.wealth.core.database.AHA_DATABASE_VERSION
import com.aha.wealth.data.backup.work.WorkManagerAutoBackupScheduler
import com.aha.wealth.domain.backup.AppRestarter
import com.aha.wealth.domain.backup.AutoBackupScheduler
import com.aha.wealth.domain.backup.BackupFolder
import com.aha.wealth.domain.backup.BackupStorage
import com.aha.wealth.domain.backup.PasswordVault
import com.aha.wealth.domain.backup.SchemaVersionProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class BackupDataModule {
    @Binds
    abstract fun bindBackupStorage(storage: DocumentStorage): BackupStorage

    @Binds
    abstract fun bindAutoBackupScheduler(scheduler: WorkManagerAutoBackupScheduler): AutoBackupScheduler

    @Binds
    abstract fun bindBackupFolder(folder: DocumentFolder): BackupFolder

    @Binds
    abstract fun bindPasswordVault(vault: KeystorePasswordVault): PasswordVault

    @Binds
    abstract fun bindVaultKey(key: AndroidKeystoreKey): VaultKey

    @Binds
    abstract fun bindAppRestarter(restarter: RestartApp): AppRestarter

    companion object {
        @Provides
        fun provideBackupCipher(): BackupCipher = BackupCipher()

        @Provides
        fun provideBackupPaths(
            @ApplicationContext context: Context,
        ): BackupPaths = BackupPaths(context.getDatabasePath(AHA_DATABASE_NAME), context.cacheDir, context.filesDir)

        @Provides
        fun provideDatabaseSwapper(paths: BackupPaths): DatabaseSwapper = DatabaseSwapper(paths.databaseFile)

        @Provides
        fun provideSchemaVersionProvider(): SchemaVersionProvider = SchemaVersionProvider { AHA_DATABASE_VERSION }
    }
}
