package com.aha.wealth.domain.backup

/**
 * B11 of F-017: of the files in the folder the user chose, only `aha-auto-yyyy-MM-dd-HHmm.aha` files are Aha's to
 * prune. The newest [KEEP] stay; every other name, including the manual `aha-backup-*` files, is left alone.
 */
object BackupRetention {
    const val KEEP = 5

    private val autoName = Regex("""aha-auto-\d{4}-\d{2}-\d{2}-\d{4}\.aha""")

    fun isAutoBackup(name: String): Boolean = autoName.matches(name)

    /** Names to delete: the automatic backups beyond the newest [KEEP], oldest first. The name sorts like the date. */
    fun toDelete(names: List<String>): List<String> =
        names
            .filter(::isAutoBackup)
            .sorted()
            .dropLast(KEEP)
}
