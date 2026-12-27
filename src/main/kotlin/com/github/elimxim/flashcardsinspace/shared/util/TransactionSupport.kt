package com.github.elimxim.flashcardsinspace.shared.util

import org.springframework.transaction.support.TransactionCallback
import org.springframework.transaction.support.TransactionTemplate

fun <T> TransactionTemplate.executeNotNull(action: TransactionCallback<T>): T = checkNotNull(this.execute(action))
