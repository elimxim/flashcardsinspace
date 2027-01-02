package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.shared.mail.Mail
import com.github.elimxim.flashcardsinspace.shared.mail.MailClient
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

@Primary
@Component
class Mailbox : MailClient {
    override fun send(recipient: Recipient, mail: Mail) = Unit
}
