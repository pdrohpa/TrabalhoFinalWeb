package com.ifsp.email.services;

import com.ifsp.email.enums.StatusEmail;
import com.ifsp.email.models.EmailModel;
import com.ifsp.email.repositories.EmailRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class EmailService {

    private final EmailRepository emailRepository;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String remetente;

    public EmailService(EmailRepository emailRepository, JavaMailSender mailSender) {
        this.emailRepository = emailRepository;
        this.mailSender = mailSender;
    }

    public EmailModel sendEmail(EmailModel emailModel) {
        try {
            emailModel.setSendDateEmail(LocalDateTime.now());
            emailModel.setEmailFrom(remetente);
            emailModel.setStatusEmail(StatusEmail.SENT);

            SimpleMailMessage mensagem = new SimpleMailMessage();
            mensagem.setTo(emailModel.getEmailTo());
            mensagem.setSubject(emailModel.getSubject());
            mensagem.setText(emailModel.getText());

            mailSender.send(mensagem);

        } catch (MailException e) {
            emailModel.setStatusEmail(StatusEmail.ERROR);
        } finally {
            return emailRepository.save(emailModel);
        }
    }
}
