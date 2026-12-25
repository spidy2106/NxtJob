package com.jobs.job.google;

import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.*;

@Component
class GoogleClient {
    static final String GMAIL="https://www.googleapis.com/auth/gmail.readonly";
    static final String TOKEN="https://oauth2.googleapis.com/token";
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper json=new ObjectMapper();
    @Value("${google.client-id:}") String client;
    @Value("${google.client-secret:}") String secret;
    @Value("${google.redirect-uri}") String redirect;
    @Value("${google.token-key:}") String key;

    boolean enabled(){return !client.isBlank() && !secret.isBlank();}
    boolean canSync(){return enabled() && key.length()>=32;}

    static String random(){
        byte[] bytes=new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    static String encode(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
    static String form(Map<String,String> values){
        return values.entrySet().stream().map(e->encode(e.getKey())+"="+encode(e.getValue()))
                .collect(Collectors.joining("&"));
    }
    String authorization(String state,String verifier,boolean gmail) throws Exception {
        String challenge=Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        Map<String,String> fields=new HashMap<>(Map.of(
            "client_id",client,"redirect_uri",redirect,"response_type","code","state",state,
            "code_challenge",challenge,"code_challenge_method","S256",
            "scope","openid email"+(gmail?" "+GMAIL:""),
            "prompt",gmail?"consent select_account":"select_account"));
        if(gmail) fields.put("access_type","offline");
        return "https://accounts.google.com/o/oauth2/v2/auth?"+form(fields);
    }

    JsonNode exchange(String code,String verifier) throws Exception {
        return post(TOKEN,Map.of("client_id",client,"client_secret",secret,"code",code,
            "code_verifier",verifier,"redirect_uri",redirect,"grant_type","authorization_code"));
    }
    String seal(GoogleLink link,String refresh) {
        if(!canSync())throw new IllegalStateException();
        String salt=UUID.randomUUID().toString().replace("-","");
        return salt+"."+Encryptors.delux(key,salt).encrypt(link.subject+"|"+refresh);
    }
    String unseal(GoogleLink link){
        if(!canSync())throw new IllegalStateException();
        String[] parts=link.encryptedRefresh.split("[.]",2);
        String data=Encryptors.delux(key,parts[0]).decrypt(parts[1]);
        if(!data.startsWith(link.subject+"|"))throw new IllegalStateException();
        return data.substring(link.subject.length()+1);
    }
    String access(GoogleLink link) throws Exception {
        JsonNode tokens=post(TOKEN,Map.of("client_id",client,"client_secret",secret,
            "refresh_token",unseal(link),"grant_type","refresh_token"));
        return required(tokens,"access_token");
    }
    void revoke(GoogleLink link) throws Exception {
        post("https://oauth2.googleapis.com/revoke",Map.of("token",unseal(link)));
    }
    JsonNode identity(String access) throws Exception {
        JsonNode person=get("https://openidconnect.googleapis.com/v1/userinfo",access);
        if(!person.path("email_verified").asBoolean(false))throw new IllegalStateException();
        return person;
    }
    static String required(JsonNode n,String field){
        String s=n.path(field).asText("");
        if(s.isBlank())throw new IllegalStateException();
        return s;
    }
    JsonNode gmail(String path,String access) throws Exception {
        return get("https://gmail.googleapis.com/gmail/v1/users/me/"+path,access);
    }
    private JsonNode get(String url,String access) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(url)).header("Authorization","Bearer "+access).GET());
    }
    private JsonNode post(String url,Map<String,String> body) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(url)).header("Content-Type","application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form(body))));
    }
    private JsonNode send(HttpRequest.Builder request) throws Exception {
        var r=http.send(request.timeout(Duration.ofSeconds(20)).build(),HttpResponse.BodyHandlers.ofString());
        if(r.statusCode()/100!=2)throw new IllegalStateException("Provider HTTP "+r.statusCode());
        return json.readTree(r.body().isBlank()?"{}":r.body());
    }
}
