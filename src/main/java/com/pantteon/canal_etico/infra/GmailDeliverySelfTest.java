package com.pantteon.canal_etico.infra;

import com.pantteon.canal_etico.model.NotificacionDenuncia;
import com.pantteon.canal_etico.model.TipoDenuncia;
import com.pantteon.canal_etico.repository.NotificacionRepository;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Explicit self-only test. A committed unique claim prevents any automatic replay. */
@Component
@ConditionalOnProperty(name="app.notifications.transport",havingValue="gmail-api")
public class GmailDeliverySelfTest implements ApplicationRunner {
 private final GmailApiMailSender sender;
 private final NotificacionRepository repository;
 private final TransactionTemplate tx;
 private final String testId;
 private final String recipient;
 private final boolean deliveryEnabled;
 public GmailDeliverySelfTest(GmailApiMailSender sender,NotificacionRepository repository,PlatformTransactionManager manager,
   @Value("${app.notifications.gmail.self-test-id:}") String testId,
   @Value("${app.notifications.gmail.self-test-recipient:}") String recipient,
   @Value("${app.notifications.enabled:true}") boolean deliveryEnabled){
  this.sender=sender;this.repository=repository;this.testId=testId;this.recipient=recipient.trim();this.deliveryEnabled=deliveryEnabled;
  tx=new TransactionTemplate(manager);tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
 }
 String execute(){
  if(testId.isBlank())return "SELF_TEST_NOT_REQUESTED";
  if(deliveryEnabled)return "SELF_TEST_REQUIRES_DELIVERY_DISABLED";
  if(recipient.isBlank()||!recipient.equalsIgnoreCase(sender.getUsername()))return "SELF_TEST_RECIPIENT_MISMATCH";
  final UUID id;
  try{id=UUID.fromString(testId);}catch(IllegalArgumentException invalid){return "SELF_TEST_INVALID_ID";}
  String problem=sender.authorizationProblem();if(problem!=null)return problem;
  try{new jakarta.mail.internet.InternetAddress(sender.getUsername(),true).validate();}
  catch(Exception invalid){return "SELF_TEST_MAILBOX_INVALID";}
  try{
   boolean claimed=Boolean.TRUE.equals(tx.execute(status->{
    if(repository.existsByEvento("GMAIL_SELF_TEST:"+id))return false;
    var n=new NotificacionDenuncia();n.setId(id);n.setEvento("GMAIL_SELF_TEST:"+id);
    n.setEmpresa("WEBETIKO (prueba técnica)");n.setCodigo("GMAIL-DELIVERY-PROBE");n.setTipo(TipoDenuncia.GENERAL);
    n.setOcurridoAt(Instant.now());n.setProximoIntento(Instant.now());n.setIntentos(1);
    n.setEstado(NotificacionDenuncia.Estado.FALLIDA);n.setUltimoError("SELF_TEST_RESERVED_NO_RETRY");
    repository.saveAndFlush(n);return true;
   }));
   if(!claimed)return "SELF_TEST_ALREADY_CLAIMED";
  }catch(org.springframework.dao.DataIntegrityViolationException duplicate){return "SELF_TEST_ALREADY_CLAIMED";}
  catch(Exception unavailable){return "SELF_TEST_CLAIM_FAILED";}
  try{
   var message=sender.createMimeMessage();var helper=new MimeMessageHelper(message,false,"UTF-8");
   helper.setFrom(sender.getUsername());helper.setTo(sender.getUsername());
   helper.setSubject("WEBETIKO — Prueba de correo");
   helper.setText("Prueba técnica autorizada de WEBETIKO enviada desde el backend mediante Gmail API.\n\nEste mensaje contiene únicamente datos sintéticos. No se creó una denuncia ni se activaron avisos pendientes.");
   message.saveChanges();message.setHeader("Message-ID","<webetiko-self-test-"+id+"@canaletico.absoftwareworks.com>");
   message.setHeader("X-WEBETIKO-Self-Test",id.toString());sender.send(message);
  }catch(Exception failed){return "SELF_TEST_SEND_FAILED_NO_RETRY";}
  try{tx.executeWithoutResult(status->{var n=repository.findById(id).orElseThrow();
   n.setEstado(NotificacionDenuncia.Estado.ENVIADA);n.setEnviadoAt(Instant.now());n.setUltimoError(null);repository.saveAndFlush(n);
  });}catch(Exception journalFailure){return "SELF_TEST_ACCEPTED_JOURNAL_UPDATE_FAILED_NO_RETRY";}
  return "SELF_TEST_ACCEPTED";
 }
 @Override public void run(ApplicationArguments arguments){
  if(testId.isBlank())return;
  LoggerFactory.getLogger(GmailDeliverySelfTest.class).info("Mail self test (self recipient only, no queue processing): status={}",execute());
 }
}
