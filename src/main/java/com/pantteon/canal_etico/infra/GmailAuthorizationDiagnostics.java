package com.pantteon.canal_etico.infra;

import com.pantteon.canal_etico.service.EmailService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Opt-in startup diagnostic with no API endpoint, message sends, or queue processing. */
@Component
@ConditionalOnProperty(name="app.notifications.gmail.validate-on-start",havingValue="true")
public class GmailAuthorizationDiagnostics implements ApplicationRunner {
 private final EmailService email;
 private final org.springframework.beans.factory.ObjectProvider<GmailApiMailSender> senders;
 private final boolean deliveryEnabled;
 public GmailAuthorizationDiagnostics(EmailService email,
   org.springframework.beans.factory.ObjectProvider<GmailApiMailSender> senders,
   @Value("${app.notifications.enabled:true}") boolean deliveryEnabled){
  this.email=email;this.senders=senders;this.deliveryEnabled=deliveryEnabled;
 }
 public record Result(boolean deliveryEnabled,int recipientCount,String status){}
 Result inspect(){
  var sender=senders.getIfAvailable();
  if(sender==null)return new Result(deliveryEnabled,email.cantidadDestinatarios(),"GMAIL_API_TRANSPORT_NOT_SELECTED");
  String problem=email.problemaConfiguracion();
  if(problem==null)problem=sender.authorizationProblem();
  return new Result(deliveryEnabled,email.cantidadDestinatarios(),problem==null?"GMAIL_API_AUTHORIZATION_OK":problem);
 }
 @Override public void run(ApplicationArguments arguments){
  var result=inspect();
  LoggerFactory.getLogger(GmailAuthorizationDiagnostics.class).info(
   "Mail authorization check (no messages sent): status={}, deliveryEnabled={}, recipientCount={}",
   result.status(),result.deliveryEnabled(),result.recipientCount());
 }
}
