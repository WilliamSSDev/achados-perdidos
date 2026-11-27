package com.academic.lostandfound;
import static org.junit.jupiter.api.Assertions.*;
import java.net.URI;
import java.net.http.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT) @ActiveProfiles("test")
class PresentationFlowTest {
 @LocalServerPort int port;
 final HttpClient client=HttpClient.newHttpClient(); final JsonMapper json=JsonMapper.builder().build();
 record Result(int status,JsonNode body) {}
 Result call(String method,String path,String token,Object body) throws Exception {
  var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).header("Content-Type","application/json");
  if(token!=null) request.header("Authorization","Bearer "+token);
  request.method(method,body==null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
  var response=client.send(request.build(),HttpResponse.BodyHandlers.ofString());
  return new Result(response.statusCode(),response.body().isBlank()?json.nullNode():json.readTree(response.body()));
 }
 JsonNode register(String who,String phone) throws Exception {
  assertEquals(200,call("POST","/auth/register",null,Map.of("email",who+"@example.invalid","password","Password123!","name",who,"city","São Paulo","phoneString",phone,"role","ADMIN")).status());
  var login=call("POST","/auth/login",null,Map.of("email",who+"@example.invalid","password","Password123!"));assertEquals(200,login.status());return login.body();
 }
 @Test void twoUsersCanPublishDiscoverChatAndRecoverWithoutLeakingOrChangingOtherAccounts() throws Exception {
  assertEquals(401,call("GET","/items",null,null).status());
  assertEquals(401,call("GET","/items","invalid-token",null).status());
  var a=register("owner","11911111111");var b=register("finder","11922222222");var c=register("outsider","11933333333");
  String ta=a.get("token").asText(),tb=b.get("token").asText(),tc=c.get("token").asText();long aid=a.get("userId").asLong(),bid=b.get("userId").asLong(),cid=c.get("userId").asLong();
  assertEquals("owner",call("GET","/users/me",ta,null).body().get("name").asText());
  var profile=call("GET","/users/"+aid,tb,null).body();assertFalse(profile.has("email"));assertFalse(profile.has("phoneString"));assertFalse(profile.has("password"));
  assertEquals(400,call("POST","/auth/register",null,Map.of("email","bad","password","x","name","","city","","phoneString","")).status());
  long local=call("POST","/locals/ensure",ta,Map.of("name","Biblioteca de testes")).body().get("id").asLong();
  var payload=new java.util.HashMap<String,Object>(Map.of("title","Carteira de teste","description","Carteira marrom encontrada na biblioteca","category","ACCESSORIES","status","FOUND","registeredAt","2026-11-18T10:00:00","localId",local,"userId",aid));
  assertEquals(403,call("POST","/items/create",tb,payload).status());
  payload.put("title","");assertEquals(400,call("POST","/items/create",ta,payload).status());payload.put("title","Carteira de teste");
  payload.put("registeredAt","31/04/2026 10:00");assertEquals(400,call("POST","/items/create",ta,payload).status());payload.put("registeredAt","2026-11-18T10:00:00");
  var created=call("POST","/items/create",ta,payload);assertEquals(201,created.status());assertEquals("ENCONTRADO",created.body().get("status").asText());long id=created.body().get("id").asLong();
  assertTrue(call("GET","/items",tb,null).body().toString().contains("Carteira De Teste"));
  assertEquals(aid,call("GET","/items/"+id,tb,null).body().get("user").get("id").asLong());
  assertEquals(403,call("PUT","/items/"+id,tb,payload).status());
  payload.put("description","Descrição editada");assertEquals(200,call("PUT","/items/"+id,ta,payload).status());
  assertEquals("Descrição editada",call("GET","/items/"+id,tb,null).body().get("description").asText());
  assertEquals(403,call("POST","/messages",tb,Map.of("itemId",id,"recipientId",cid,"content","indevida")).status());
  assertEquals(400,call("POST","/messages",tb,Map.of("itemId",id,"recipientId",aid,"content"," ")).status());
  assertEquals(201,call("POST","/messages",tb,Map.of("itemId",id,"recipientId",aid,"content","Acho que é minha carteira.")).status());
  assertEquals(1,call("GET","/messages/inbox",ta,null).body().get(0).get("unread").asInt());
  assertEquals(0,call("GET","/messages?itemId="+id+"&peerId="+aid,tc,null).body().size());
  assertEquals(403,call("GET","/messages?itemId="+id+"&peerId="+bid,tc,null).status());
  assertEquals(1,call("GET","/messages?itemId="+id+"&peerId="+bid,ta,null).body().size());
  assertEquals(0,call("GET","/messages/inbox",ta,null).body().get(0).get("unread").asInt());
  assertEquals(201,call("POST","/messages",ta,Map.of("itemId",id,"recipientId",bid,"content","Vamos combinar na recepção.")).status());
  assertEquals(2,call("GET","/messages?itemId="+id+"&peerId="+aid,tb,null).body().size());
  assertEquals(403,call("PATCH","/items/"+id+"/recover",tb,null).status());
  assertEquals("RECUPERADO",call("PATCH","/items/"+id+"/recover",ta,null).body().get("status").asText());
  assertEquals(200,call("PATCH","/items/"+id+"/recover",ta,null).status());
  assertEquals(409,call("PUT","/items/"+id,ta,payload).status());
  assertEquals(200,call("PUT","/users/me",ta,Map.of("name","William de teste","city","São Paulo")).status());
  assertEquals("William de teste",call("GET","/users/me",ta,null).body().get("name").asText());
  assertEquals(404,call("GET","/items/999999",ta,null).status());
 }
}
