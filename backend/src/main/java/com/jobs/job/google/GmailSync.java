package com.jobs.job.google;

import com.jobs.job.entity.*;
import com.jobs.job.repository.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
class GmailSync {
    private final GoogleClient google;
    private final Links links;
    private final Receipts receipts;
    private final UserRepository users;
    private final JobRepository jobs;
    private final UserPreferenceRepository prefs;
    private final MatchRepository matches;
    private final TransactionTemplate tx;

    @Scheduled(initialDelayString="${google.interval}",fixedDelayString="${google.interval}")
    void poll(){
        if(!google.canSync())return;
        tx.executeWithoutResult(t->receipts.deleteByProcessedAtBefore(Instant.now().minus(9,ChronoUnit.DAYS)));
        for(var link:links.findByEncryptedRefreshIsNotNull())run(link.ownerId);
    }
    synchronized boolean disconnect(Long id){
        var link=links.findById(id).orElse(null);
        if(link==null)return true;
        boolean revoked=false;
        if(link.encryptedRefresh!=null){
            try{google.revoke(link);revoked=true;}catch(Exception ignored){}
        }
        tx.executeWithoutResult(t->{
            receipts.deleteByReceiptIdStartingWith(id+":");
            for(var job:jobs.findBySource("GMAIL_"+id)){
                matches.deleteByOwner_IdAndJob_JobId(id,job.getJobId());
                matches.flush();
                jobs.delete(job);
            }
            links.delete(link);
        });
        return revoked;
    }
    synchronized void run(Long id){
        var link=links.findById(id).orElse(null);
        if(link==null||link.encryptedRefresh==null)return;
        var owner=users.findById(id).filter(u->Boolean.TRUE.equals(u.getActive()));
        if(owner.isEmpty())return;
        var pref=prefs.findByUser_Id(id);
        if(pref.isEmpty()){
            link.status="Save your preferences before syncing.";
            links.save(link);
            return;
        }
        int added=0,skipped=0;
        try{
            String access=google.access(link);
            String page="";
            int remaining=25;
            do{
                var list=google.gmail("messages?maxResults=100&q="+GoogleClient.encode(AlertParser.QUERY)+page,access);
                for(var m:list.path("messages")){
                    String messageId=GoogleClient.required(m,"id");
                    String key=id+":"+messageId;
                    if(receipts.existsById(key))continue;
                    if(remaining--<=0)break;
                    var data=google.gmail("messages/"+GoogleClient.encode(messageId)+"?format=raw",access);
                    String raw=GoogleClient.required(data,"raw");
                    List<AlertParser.Listing> rows;
                    try{
                        if(raw.length()>4_000_000)throw new IllegalArgumentException();
                        rows=AlertParser.parse(Base64.getUrlDecoder().decode(raw));
                    }catch(Exception badMessage){skipped++;continue;}
                    if(rows.isEmpty())skipped++;
                    added+=tx.execute(t->{
                        int count=0;
                        for(var row:rows){
                            String source="GMAIL_"+id;
                            String jobId=UUID.nameUUIDFromBytes((source+"|"+row.key()).getBytes(StandardCharsets.UTF_8)).toString();
                            if(jobs.existsById(jobId))continue;
                            var job=jobs.save(Job.builder().jobId(jobId).source(source).title(row.title())
                                .company(row.company()).location(row.location()).description(row.description()).build());
                            matches.save(new JobMatch(owner.get(),job,AlertParser.score(row,pref.get())));
                            count++;
                        }
                        receipts.save(new Receipt(key));
                        return count;
                    });
                }
                String next=list.path("nextPageToken").asText("");
                page=next.isBlank()?"":"&pageToken="+GoogleClient.encode(next);
            }while(!page.isEmpty()&&remaining>0);
            link.lastSync=Instant.now();
            link.status=added+" new jobs. "+skipped+" messages could not be parsed.";
        }catch(Exception failure){
            link.status="Sync incomplete. Retry or reconnect Gmail if access expired.";
        }
        links.save(link);
    }
}
