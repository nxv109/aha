package com.aha.wealth.presentation.transaction

/** The steps of a new transaction (F-013 rev 3) before it is saved; an edit is only [DETAILS]. */
enum class RecordStep { CHOOSE, DETAILS, PREVIEW }
