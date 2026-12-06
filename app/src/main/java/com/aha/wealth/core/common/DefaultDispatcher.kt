package com.aha.wealth.core.common

import javax.inject.Qualifier

/** The background dispatcher for work that adds numbers up away from the UI thread (D6 of F-007). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
