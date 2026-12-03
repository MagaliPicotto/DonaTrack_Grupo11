package com.notificaciones.servicioNotificaciones.notificadores;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class NotificadorMail extends Notificador {

    private static final Logger log = LoggerFactory.getLogger(NotificadorMail.class);

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    @Override
    public void enviarNotificacion(Notificacion notificacion) {
        String detalleContacto = notificacion.getContacto().getDetalle();
        String textoNotificacion = notificacion.getMensaje();
        
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            Context context = new Context();
            context.setVariable("mensaje", textoNotificacion);

            String htmlContent = templateEngine.process("notificadorMail", context);

            helper.setTo(detalleContacto);
            helper.setSubject("Donatrack - Notificación");
            helper.setText(htmlContent, true);
            helper.addInline("logoDonatrack", new ClassPathResource("static/logo.png"));

            mailSender.send(message);

            notificacion.setEstado(EstadoNotificacion.ENVIADA);
        } 
        catch (MessagingException e) {
            log.error("Error al armar o enviar el mail de la notificación {}: {}", notificacion.getId(), e.getClass().getSimpleName());
            notificacion.setEstado(EstadoNotificacion.FALLIDA);
            throw new RuntimeException("No se pudo enviar el correo", e);
        }
    }
}
