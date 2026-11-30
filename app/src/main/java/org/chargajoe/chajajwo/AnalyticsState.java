package org.chargajoe.chajajwo;

import java.time.Instant;
import java.util.*;
import org.json.*;

/** Platform-free state machine. Timestamps are captured at lifecycle delivery. */
final class AnalyticsState {
    static final long SESSION_GAP=30*60_000L, MAX_AGE=24*60*60_000L;
    static final Set<String> SCREENS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "home","dining","dining_detail","cafes","cafe_detail","building","facilities","shuttle",
        "search","directions","studyrooms","treasure","settings","profile","auth","other")));
    static final class Event {
        final String id,visitor,session,owner,name,screen,platform,version,environment;
        final long wall; final int seconds;
        Event(String id,String visitor,String session,String owner,String name,String screen,String platform,String version,String environment,long wall,int seconds){
            this.id=id;this.visitor=visitor;this.session=session;this.owner=owner;this.name=name;this.screen=screen;this.platform=platform;this.version=version;this.environment=environment;this.wall=wall;this.seconds=seconds;
        }
        JSONObject payload()throws JSONException{return new JSONObject().put("id",id).put("visitor_id",visitor).put("session_id",session).put("name",name).put("screen",screen).put("platform",platform).put("app_version",version).put("environment",environment).put("active_seconds",seconds).put("occurred_at",Instant.ofEpochMilli(wall).toString());}
    }
    private final String platform,version,environment;
    private final ArrayList<Event> queue=new ArrayList<>();
    boolean consent,foreground; String visitor="",session="",owner="",screen="home";
    private long anchor,backgroundAt=-1;
    AnalyticsState(String platform,String version,String environment){this.platform=platform;this.version=version.substring(0,Math.min(32,version.length()));this.environment=environment;}
    void consent(boolean value,long elapsed,long wall){
        if(consent==value)return;
        consent=value;queue.clear();session="";visitor=value?UUID.randomUUID().toString():"";anchor=elapsed;
        if(value&&foreground)enter(screen,elapsed,wall);
    }
    void identity(String next,long elapsed,long wall){
        next=next==null?"":next;
        if(next.equals(owner))return;
        // Never send an old account's persisted queue under a new access token.
        queue.clear();owner=next;session="";visitor=consent?UUID.randomUUID().toString():"";anchor=elapsed;
        if(consent&&foreground)enter(screen,elapsed,wall);
    }
    void resume(String next,long elapsed,long wall){
        if(!SCREENS.contains(next))next="other";
        if(foreground){screen(next,elapsed,wall);return;}
        foreground=true;
        if(backgroundAt>=0&&(elapsed<backgroundAt||elapsed-backgroundAt>=SESSION_GAP))session="";
        anchor=elapsed;enter(next,elapsed,wall);
    }
    void pause(long elapsed,long wall){if(!foreground)return;tick(elapsed,wall);foreground=false;backgroundAt=elapsed;anchor=elapsed;}
    void screen(String next,long elapsed,long wall){
        if(!SCREENS.contains(next))throw new IllegalArgumentException("Unknown analytics screen");
        if(next.equals(screen))return;
        if(foreground)tick(elapsed,wall);
        screen=next;anchor=elapsed;if(foreground&&consent){ensureSession(wall);add("screen_view",wall,0);}
    }
    private void enter(String next,long elapsed,long wall){screen=next;anchor=elapsed;if(consent){ensureSession(wall);add("screen_view",wall,0);}}
    private void ensureSession(long wall){if(session.isEmpty()){session=UUID.randomUUID().toString();add("session_start",wall,0);}}
    void tick(long elapsed,long wall){
        if(!foreground||!consent){anchor=elapsed;return;}
        long delta=Math.max(0,elapsed-anchor);int seconds=(int)Math.min(60,delta/1000);
        if(seconds>0){add("engagement",wall,seconds);anchor=delta>60_000?elapsed:anchor+seconds*1000L;}
    }
    private void add(String name,long wall,int seconds){
        queue.add(new Event(UUID.randomUUID().toString(),visitor,session,owner,name,screen,platform,version,environment,wall,seconds));
        while(queue.size()>200)queue.remove(0);
    }
    List<Event> batch(long wall){queue.removeIf(e->!e.owner.equals(owner)||wall-e.wall>MAX_AGE||e.wall>wall+120_000);return new ArrayList<>(queue.subList(0,Math.min(50,queue.size())));}
    void acknowledge(Collection<String> ids){Set<String> sent=new HashSet<>(ids);queue.removeIf(e->sent.contains(e.id));}
    int queued(){return queue.size();}
    JSONObject persisted()throws JSONException{
        JSONArray events=new JSONArray();for(Event e:queue)events.put(new JSONObject().put("payload",e.payload()).put("owner",e.owner));
        return new JSONObject().put("visitor",visitor).put("owner",owner).put("environment",environment).put("events",events);
    }
    void restore(JSONObject saved,long wall){
        if(!consent||saved==null||!environment.equals(saved.optString("environment"))||!owner.equals(saved.optString("owner")))return;
        try{String v=saved.getString("visitor");UUID.fromString(v);visitor=v;JSONArray list=saved.getJSONArray("events");
            for(int i=0;i<Math.min(200,list.length());i++){JSONObject record=list.getJSONObject(i),p=record.getJSONObject("payload");long t=Instant.parse(p.getString("occurred_at")).toEpochMilli();String s=p.getString("screen");if(!SCREENS.contains(s))continue;
                queue.add(new Event(p.getString("id"),p.getString("visitor_id"),p.getString("session_id"),record.getString("owner"),p.getString("name"),s,platform,p.getString("app_version"),environment,t,p.optInt("active_seconds")));
            }batch(wall);
        }catch(Exception ignored){queue.clear();}
    }
}
