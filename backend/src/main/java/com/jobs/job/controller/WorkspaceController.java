package com.jobs.job.controller;

import com.jobs.job.entity.*;
import com.jobs.job.repository.*;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorkspaceController {
    private final UserRepository users;
    private final UserPreferenceRepository preferences;
    private final MatchRepository matches;
    private final BCryptPasswordEncoder encoder;
    @Value("${nxt.invite}") private String invite;

    record Signup(String email,String password,String code) {}
    record Profile(String email,String currentRole,double experienceYears) {}
    record Settings(String preferredRoles,String preferredLocations,String techStack,
                    int minMatchScore,int maxAlertsPerDay,boolean remoteOnly) {}
    record Item(Long id,String company,String title,String location,String description,
                int score,boolean saved,Instant matchedAt,boolean gmail) {}
    record Bookmark(boolean saved) {}

    @GetMapping("/options")
    public Map<String,Boolean> options(
            @Value("${google.client-id:}") String googleClient,
            @Value("${google.client-secret:}") String googleSecret) {
        return Map.of("google", !googleClient.isBlank() && !googleSecret.isBlank(),
                      "registration", !invite.isBlank());
    }

    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token) {
        return Map.of("token",token.getToken());
    }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public void register(@RequestBody Signup s) {
        if(invite.isBlank() || s.code()==null || !MessageDigest.isEqual(
                invite.getBytes(StandardCharsets.UTF_8),s.code().getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        String email=Objects.toString(s.email(),"").trim().toLowerCase(Locale.ROOT);
        if(email.length()>254 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") ||
           s.password()==null || s.password().isBlank() || s.password().length()<12 ||
           s.password().getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if(users.findByEmailIgnoreCase(email).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        var u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(s.password()));
        u.setActive(true);
        try { users.saveAndFlush(u); }
        catch(DataIntegrityViolationException e) { throw new ResponseStatusException(HttpStatus.CONFLICT); }
    }

    private User current(Principal principal) {
        return users.findByEmailIgnoreCase(principal.getName())
                .filter(u -> Boolean.TRUE.equals(u.getActive()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @GetMapping("/me") public Profile me(Principal p) {
        User u=current(p);
        return new Profile(u.getEmail(),u.getCurrentRole(),u.getExperienceYears());
    }

    @GetMapping("/preferences") public Settings settings(Principal p) {
        return preferences.findByUser_Id(current(p).getId())
            .map(v -> new Settings(v.getPreferredRoles(),v.getPreferredLocations(),v.getTechStack(),
                    v.getMinMatchScore(),v.getMaxAlertsPerDay(),v.isRemoteOnly()))
            .orElse(new Settings("","","",75,5,false));
    }

    @PutMapping("/preferences") @Transactional
    public Settings update(Principal p,@RequestBody Settings s) {
        if(s.minMatchScore()<0 || s.minMatchScore()>100 || s.maxAlertsPerDay()<1 ||
           s.maxAlertsPerDay()>100 || s.preferredRoles()==null || s.preferredRoles().isBlank() ||
           Arrays.asList(s.preferredRoles(),s.preferredLocations(),s.techStack()).stream()
                .anyMatch(x -> x==null || x.length()>255))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var u=current(p);
        var v=preferences.findByUser_Id(u.getId()).orElseGet(UserPreference::new);
        v.setUser(u);
        v.setPreferredRoles(s.preferredRoles());
        v.setPreferredLocations(s.preferredLocations());
        v.setTechStack(s.techStack());
        v.setMinMatchScore(s.minMatchScore());
        v.setMaxAlertsPerDay(s.maxAlertsPerDay());
        v.setRemoteOnly(s.remoteOnly());
        preferences.save(v);
        return s;
    }

    @GetMapping("/matches") public List<Item> feed(Principal p) {
        return matches.findByOwner_IdOrderByMatchedAtDesc(current(p).getId()).stream()
            .map(m -> new Item(m.getId(),m.getJob().getCompany(),m.getJob().getTitle(),
                m.getJob().getLocation(),m.getJob().getDescription(),m.getScore(),
                m.isSaved(),m.getMatchedAt(),m.getJob().getSource()!=null && m.getJob().getSource().startsWith("GMAIL_"))).toList();
    }

    @PutMapping("/matches/{id}") @Transactional
    public Bookmark save(Principal p,@PathVariable Long id,@RequestBody Bookmark value) {
        var item=matches.findByIdAndOwner_Id(id,current(p).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        item.setSaved(value.saved());
        return value;
    }
}
