package com.jobs.job.google;

import com.jobs.job.repository.UserRepository;
import com.jobs.job.entity.User;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import java.util.*;
import java.time.Instant;
import java.security.Principal;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/google")
@RequiredArgsConstructor
public class GoogleController {
    private final UserRepository users;
    private final GoogleClient google;
    private final Links links;
    private final GmailSync sync;
    record Flow(String action,String state,String verifier,Long owner,Instant expires){}
    record Status(boolean enabled,boolean ready,String account,boolean connected,Instant lastSync,String message){}
    private User owner(Principal p){
        return users.findByEmailIgnoreCase(p.getName()).filter(u->Boolean.TRUE.equals(u.getActive()))
                .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
    @GetMapping("/status") Status status(Principal p){
        GoogleLink link=links.findById(owner(p).getId()).orElse(null);
        return new Status(google.enabled(),google.canSync(),link==null?null:link.email,
            link!=null && link.encryptedRefresh!=null,link==null?null:link.lastSync,link==null?null:link.status);
    }

    @PostMapping({"/login","/link","/gmail"})
    Map<String,String> start(HttpServletRequest req,Principal principal) throws Exception {
        String action=req.getRequestURI().substring(req.getRequestURI().lastIndexOf('/')+1);
        if(!google.enabled() || ("gmail".equals(action)&&!google.canSync()))
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        if("login".equals(action)!=(principal==null))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long id=principal==null?null:owner(principal).getId();
        if("gmail".equals(action)&&!links.existsById(id))throw new ResponseStatusException(HttpStatus.CONFLICT);
        var flow=new Flow(action,GoogleClient.random(),GoogleClient.random(),id,Instant.now().plusSeconds(600));
        req.getSession().setAttribute("google-flow",flow);
        return Map.of("url",google.authorization(flow.state(),flow.verifier(),"gmail".equals(action)));
    }

    @GetMapping("/callback")
    void callback(@RequestParam(required=false) String state,@RequestParam(required=false) String code,
                  Principal principal,HttpServletRequest req,HttpServletResponse res) throws java.io.IOException {
        var session=req.getSession(false);
        Flow flow=session==null?null:(Flow)session.getAttribute("google-flow");
        String outcome="expired";
        if(flow!=null && flow.state().equals(state) && flow.expires().isAfter(Instant.now())){
            session.removeAttribute("google-flow");
            try{
                outcome=code==null?"cancelled":finish(flow,code,principal,req,res);
            }catch(Exception failure){outcome="failed";}
        }
        res.setHeader("Referrer-Policy","no-referrer");
        res.setStatus(303);
        res.setHeader("Location","/?google="+outcome);
    }

    private String finish(Flow flow,String code,Principal p,HttpServletRequest req,HttpServletResponse res) throws Exception {
        if(!Objects.equals(flow.owner(),p==null?null:owner(p).getId()))return "expired";
        var tokens=google.exchange(code,flow.verifier());
        var identity=google.identity(GoogleClient.required(tokens,"access_token"));
        String sub=GoogleClient.required(identity,"sub");
        String email=GoogleClient.required(identity,"email");
        if("login".equals(flow.action())){
            var link=links.findBySubject(sub);
            if(link.isEmpty())return "unlinked";
            User u=users.findById(link.get().ownerId).orElseThrow();
            if(!Boolean.TRUE.equals(u.getActive()))return "failed";
            req.getSession().invalidate();
            req.getSession(true);
            var ctx=SecurityContextHolder.createEmptyContext();
            ctx.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                u.getEmail(),null,List.of(new SimpleGrantedAuthority("ROLE_USER"))));
            SecurityContextHolder.setContext(ctx);
            new HttpSessionSecurityContextRepository().saveContext(ctx,req,res);
            return "signed-in";
        }
        if("link".equals(flow.action())){
            if(links.existsById(flow.owner())||links.findBySubject(sub).isPresent())return "taken";
            links.save(new GoogleLink(flow.owner(),sub,email));
            return "linked";
        }
        var link=links.findById(flow.owner()).orElseThrow();
        if(!link.subject.equals(sub))return "wrong-account";
        if(!Arrays.asList(tokens.path("scope").asText("").split(" ")).contains(GoogleClient.GMAIL))
            return "denied";
        link.encryptedRefresh=google.seal(link,GoogleClient.required(tokens,"refresh_token"));
        link.status="Connected. Sync now or wait for automatic import.";
        links.save(link);
        return "connected";
    }

    @PostMapping("/sync") Status run(Principal p) {
        sync.run(owner(p).getId());
        return status(p);
    }
    @DeleteMapping("/link")
    Map<String,Boolean> disconnect(Principal p) {
        return Map.of("revoked",sync.disconnect(owner(p).getId()));
    }
}
