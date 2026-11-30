package com.pantteon.canal_etico.infra;

import com.pantteon.canal_etico.model.NotificacionDenuncia.Estado;
import com.pantteon.canal_etico.repository.NotificacionRepository;
import com.pantteon.canal_etico.service.EmailService;
import java.time.Instant;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Sanitized activation summary. No case contents, mail addresses, sends or retries. */
@Component
@ConditionalOnProperty(name="app.notifications.enabled",havingValue="true",matchIfMissing=true)
public class NotificationActivationReport implements ApplicationRunner {
 private final NotificacionRepository repository;
 private final EmailService email;
 private final Instant sendSince;
 public NotificationActivationReport(NotificacionRepository repository,EmailService email,
   @Value("${app.notifications.send-since:1970-01-01T00:00:00Z}") Instant sendSince){
  this.repository=repository;this.email=email;this.sendSince=sendSince;
 }
 @Override public void run(ApplicationArguments arguments){
  long pending=repository.countByEstado(Estado.PENDIENTE);
  long held=repository.countByEstadoAndOcurridoAtLessThan(Estado.PENDIENTE,sendSince);
  LoggerFactory.getLogger(NotificationActivationReport.class).info(
   "Notification delivery enabled: configured={}, recipientCount={}, sendSince={}, pendingFromCutoff={}, olderPendingHeld={}",
   email.configurada(),email.cantidadDestinatarios(),sendSince,pending-held,held);
 }
}
