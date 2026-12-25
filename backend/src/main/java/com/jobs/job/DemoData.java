package com.jobs.job;
import com.jobs.job.entity.*;
import com.jobs.job.repository.*;
import org.springframework.context.annotation.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.Instant;

@Configuration
@Profile("demo")
public class DemoData {
 @Bean CommandLineRunner seed(UserRepository users, JobRepository jobs, MatchRepository matches,
         UserPreferenceRepository prefs, BCryptPasswordEncoder encoder) {
    return args -> {
      var user=users.save(User.builder().email("suvam@example.test").currentRole("Java Backend Developer")
          .experienceYears(4).active(true).passwordHash(encoder.encode("NxtJob-Demo-2026")).build());
      prefs.save(UserPreference.builder().user(user).preferredRoles("Java Backend Developer")
          .preferredLocations("Bengaluru, Kolkata").techStack("Java, Spring Boot, Kafka")
          .minMatchScore(80).maxAlertsPerDay(5).build());
      add(jobs,matches,user,0,"Google","Senior Java Developer","Bengaluru \u00b7 Hybrid","Java, Spring Boot, Kafka\nBuild event-driven services for a distributed payments platform. Improve reliability and monitor latency across services.",96,2);
      add(jobs,matches,user,1,"Microsoft","Backend Engineer II","Kolkata \u00b7 Remote","Java, Microservices, Azure\nDesign cloud APIs and own deployment, monitoring and performance tuning.",94,3);
      add(jobs,matches,user,2,"Spotify","Backend Engineer","Bengaluru \u00b7 Hybrid","Java, Kafka, GCP\nBuild streaming infrastructure for listener events and maintain high-throughput data pipelines.",92,5);
      add(jobs,matches,user,3,"Atlassian","Java Platform Engineer","Bengaluru \u00b7 Remote","Java, AWS, Docker\nDevelop shared platform services and developer tools for product teams.",89,1);
      add(jobs,matches,user,4,"Amazon","Software Engineer II","Hyderabad \u00b7 On-site","Java, Spring Boot, AWS\nDesign order processing and inventory APIs with resilient message delivery.",86,6);
      add(jobs,matches,user,5,"Uber","Backend Developer","Bengaluru \u00b7 Hybrid","Java, Redis, Kafka\nScale trip management services and tune geospatial caching.",84,4);
      add(jobs,matches,user,6,"Microsoft","Cloud Software Engineer","Hyderabad \u00b7 Hybrid","Azure, Java, SQL\nAutomate cloud capacity and cost reporting.",82,7);
      add(jobs,matches,user,7,"Amazon","Java API Developer","Kolkata \u00b7 Remote","Java, SQL, REST\nDevelop and test API integrations for customer returns.",79,9);
      add(jobs,matches,user,8,"Google","Data Platform Engineer","Pune \u00b7 On-site","Python, SQL, Spark\nMaintain analytics pipelines and validate data quality.",75,8);

    };
 }
 private void add(JobRepository jobs, MatchRepository matches, User user,int i,String company,
     String title,String location,String description,int score,int hours) {
    Job j=jobs.save(Job.builder().jobId("sample-"+i).company(company).title(title)
        .location(location).description(description).source("DEMO").build());
    JobMatch match=new JobMatch(user,j,score);
    match.setMatchedAt(Instant.now().minusSeconds(hours*3600L));
    match.setSaved(i==1 || i==3);
    matches.save(match);
 }
}
