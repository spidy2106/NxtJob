package com.jobs.job.google;

import com.jobs.job.entity.*;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

class AlertParser {
    static final String QUERY="in:inbox newer_than:7d {from:jobalerts-noreply@linkedin.com from:jobs-noreply@linkedin.com}";
    private static final Set<String> SENDERS=Set.of("jobalerts-noreply@linkedin.com","jobs-noreply@linkedin.com");
    private static final Pattern LINK=Pattern.compile("^https://(?:[a-z]{2,3}\\.)?linkedin\\.com/(?:comm/)?jobs/view/(?:[^/?]*-)?(\\d+)(?:[/?#].*)?$",Pattern.CASE_INSENSITIVE);
    private static final Pattern TEXT=Pattern.compile("(?im)^([^\\n]{2,150})\\nCompany:[ \\t]*([^\\n]{1,180})\\nLocation:[ \\t]*([^\\n]{1,180})");
    record Listing(String key,String title,String company,String location,String description){}
    static List<Listing> parse(byte[] bytes)throws Exception {
        var m=new MimeMessage(Session.getInstance(new Properties()),new ByteArrayInputStream(bytes));
        if(m.getFrom()==null||m.getFrom().length!=1||!(m.getFrom()[0] instanceof InternetAddress a)
            ||!SENDERS.contains(a.getAddress().toLowerCase(Locale.ROOT)))return List.of();
        Map<String,Listing> result=new LinkedHashMap<>();
        inspect(m,result,0);
        return result.values().stream().limit(50).toList();
    }
    static void inspect(Part part,Map<String,Listing> result,int depth)throws Exception{
        if(depth>8||Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition()))return;
        if(part.isMimeType("multipart/*")){
            Multipart parts=(Multipart)part.getContent();
            for(int i=0;i<Math.min(50,parts.getCount());i++)inspect(parts.getBodyPart(i),result,depth+1);
        }else if(part.isMimeType("text/html")){
            var doc=Jsoup.parse((String)part.getContent());
            doc.select("script,style,footer").remove();
            for(var a:doc.select("a[href]")){
                Matcher match=LINK.matcher(a.attr("href"));
                String title=a.text().strip();
                if(!match.matches()||title.length()<3||title.length()>180||
                    title.matches("(?i)(view job|apply|apply now|see job|easy apply)"))continue;
                for(Element block=a.parent();block!=null;block=block.parent()){
                    if(block.text().length()>650)break;
                    String[] lines=block.wholeText().lines().map(String::strip)
                        .filter(x->!x.isBlank()&&!x.equals(title)).toArray(String[]::new);
                    if(lines.length==0)continue;
                    String[] fields=lines[0].split("\\s*[·•]\\s*",2);
                    String company=fields[0].strip();
                    String city=fields.length>1?fields[1]:lines.length>1?lines[1]:"";
                    if(company.isBlank()||company.length()>180||city.length()>180)continue;
                    String key=match.group(1);
                    result.putIfAbsent(key,new Listing(key,title,company,city,
                        "https://www.linkedin.com/jobs/view/"+key+"/"));
                    break;
                }
            }
        }else if(part.isMimeType("text/plain")){
            Matcher m=TEXT.matcher(((String)part.getContent()).replace("\r",""));
            while(m.find()){
                String key=m.group(1)+"|"+m.group(2)+"|"+m.group(3);
                result.putIfAbsent(key,new Listing(key,m.group(1).strip(),m.group(2).strip(),m.group(3).strip(),""));
            }
        }
    }
    private static double fit(String targets,String text){
        if(targets==null||targets.isBlank())return -1;
        return Arrays.stream(targets.toLowerCase(Locale.ROOT).split(","))
            .map(String::trim).filter(s->!s.isEmpty()).mapToDouble(s->{
                String[] words=s.split("\\s+");
                return (double)Arrays.stream(words).filter(text::contains).count()/words.length;
            }).max().orElse(-1);
    }
    static int score(Listing l,UserPreference pref){
        String title=l.title.toLowerCase(Locale.ROOT),location=l.location.toLowerCase(Locale.ROOT);
        if(pref.isRemoteOnly()&&!(location+" "+title).contains("remote"))return 0;
        double[] rates={fit(pref.getPreferredRoles(),title),fit(pref.getPreferredLocations(),location),fit(pref.getTechStack(),title)};
        int[] weights={45,25,30};
        double sum=0,weight=0;
        for(int i=0;i<3;i++)if(rates[i]>=0){sum+=rates[i]*weights[i];weight+=weights[i];}
        return weight==0?0:(int)Math.round(sum*100/weight);
    }
}
