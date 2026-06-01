package com.ifsp.email.consumers;

import com.ifsp.email.dtos.EmailDto;
import com.ifsp.email.models.EmailModel;
import com.ifsp.email.services.EmailService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class EmailConsumer {

    @Autowired
    private EmailService emailService;

    @RabbitListener(queues = "${broker.queue.email.name}")
    public void listenEmailQueue(@Payload EmailDto emailDto) {
        EmailModel emailModel = new EmailModel();
        emailModel.setUserId(emailDto.userId());
        emailModel.setEmailTo(emailDto.emailTo());
        emailModel.setSubject(emailDto.subject());
        emailModel.setText(emailDto.text());

        emailService.sendEmail(emailModel);
    }
}
