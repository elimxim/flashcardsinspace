package com.github.elimxim.flashcardsinspace.shared.security

import org.apache.commons.text.StringEscapeUtils

fun String.escapeHtml(): String = StringEscapeUtils.escapeHtml4(this)
fun String.escapeJava(): String = StringEscapeUtils.escapeJava(this)
fun String.normalize(): String = this.trim()
fun Secret.normalize(): Secret = Secret(this.unmasked().normalize())
fun Password.normalize(): Password = Password(this.unmasked().normalize())
