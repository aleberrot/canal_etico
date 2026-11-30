package com.pantteon.canal_etico.infra;

import com.pantteon.canal_etico.model.NotificacionDenuncia;
import com.pantteon.canal_etico.repository.NotificacionRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataJpaTest(properties={"spring.sql.init.mode=never","spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.show-sql=false"})
@Transactional(propagation=Propagation.NOT_SUPPORTED)
class GmailDeliverySelfTestTest {
 @Autowired NotificacionRepository repository;
 @Autowired PlatformTransactionManager manager;
 private GmailApiMailSender sender(){
  var sender=mock(GmailApiMailSender.class);when(sender.getUsername()).thenReturn("sender@example.invalid");
  when(sender.createMimeMessage()).thenAnswer(i->new MimeMessage(Session.getInstance(new Properties())));return sender;
 }
 @Test void durableClaimAllowsOneSelfOnlyMessageAcrossRestarts() throws Exception {
  String id=UUID.randomUUID().toString();var sender=sender();
  assertEquals("SELF_TEST_ACCEPTED",new GmailDeliverySelfTest(sender,repository,manager,id,"sender@example.invalid",false).execute());
  assertEquals("SELF_TEST_ALREADY_CLAIMED",new GmailDeliverySelfTest(sender,repository,manager,id,"sender@example.invalid",false).execute());
  var captured=org.mockito.ArgumentCaptor.forClass(MimeMessage.class);verify(sender,times(1)).send(captured.capture());
  assertEquals("WEBETIKO — Prueba de correo",captured.getValue().getSubject());
  assertEquals(1,captured.getValue().getAllRecipients().length);
  assertEquals("sender@example.invalid",captured.getValue().getAllRecipients()[0].toString());
  assertEquals(NotificacionDenuncia.Estado.ENVIADA,repository.findById(UUID.fromString(id)).orElseThrow().getEstado());
 }
 @Test void failureIsNeverAutomaticallyRetried(){
  String id=UUID.randomUUID().toString();var sender=sender();
  doThrow(new org.springframework.mail.MailSendException("synthetic failure")).when(sender).send(any(MimeMessage.class));
  var probe=new GmailDeliverySelfTest(sender,repository,manager,id,"sender@example.invalid",false);
  assertEquals("SELF_TEST_SEND_FAILED_NO_RETRY",probe.execute());assertEquals("SELF_TEST_ALREADY_CLAIMED",probe.execute());
  verify(sender,times(1)).send(any(MimeMessage.class));
  assertEquals(NotificacionDenuncia.Estado.FALLIDA,repository.findById(UUID.fromString(id)).orElseThrow().getEstado());
 }
 @Test void absentIdAndEnabledBusinessDeliveryNeverSend(){
  var sender=sender();
  assertEquals("SELF_TEST_NOT_REQUESTED",new GmailDeliverySelfTest(sender,repository,manager,"","sender@example.invalid",false).execute());
  assertEquals("SELF_TEST_REQUIRES_DELIVERY_DISABLED",new GmailDeliverySelfTest(sender,repository,manager,UUID.randomUUID().toString(),"sender@example.invalid",true).execute());
  assertEquals("SELF_TEST_RECIPIENT_MISMATCH",new GmailDeliverySelfTest(sender,repository,manager,UUID.randomUUID().toString(),"other@example.invalid",false).execute());
  verify(sender,never()).send(any(MimeMessage.class));
 }
 @Test @Transactional void pendingQueryPreservesOldEventsAndSelectsOnlyNewDueEvents(){
  var cutoff=java.time.Instant.parse("2030-01-01T00:00:00Z");
  for(int offset:new int[]{-1,0,1}){
   var n=new NotificacionDenuncia();n.setEvento("NUEVA:"+UUID.randomUUID());n.setEmpresa("Empresa sintética");
   n.setCodigo("DEN-SYNTHETIC");n.setTipo(com.pantteon.canal_etico.model.TipoDenuncia.GENERAL);
   n.setOcurridoAt(cutoff.plusSeconds(offset));n.setProximoIntento(cutoff.plusSeconds(offset));repository.saveAndFlush(n);
  }
  var selected=repository.pendientesDesde(NotificacionDenuncia.Estado.PENDIENTE,cutoff,cutoff,org.springframework.data.domain.PageRequest.of(0,10));
  assertEquals(1,selected.size());assertEquals(cutoff,selected.get(0).getOcurridoAt());
  assertTrue(repository.countByEstadoAndOcurridoAtLessThan(NotificacionDenuncia.Estado.PENDIENTE,cutoff)>=1);
 }
}
