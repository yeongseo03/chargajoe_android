package org.chargajoe.chajajwo;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Native port of PR #14 Core/DirectionsURL.swift. No external-app URL is accepted. */
final class DirectionsURL {
    enum Transport {
        WALK("walk","도보"),TRAFFIC("traffic","대중교통"),CAR("car","자동차");
        final String value,title;Transport(String value,String title){this.value=value;this.title=title;}
    }
    static final class Endpoint {
        final String name;final double lat,lng;
        Endpoint(String name,double lat,double lng){this.name=name;this.lat=lat;this.lng=lng;}
        static Endpoint building(JSONObject b){return b==null?null:new Endpoint(BuildingCatalog.title(b),b.optDouble("latitude"),b.optDouble("longitude"));}
        String path(){return name==null||name.trim().isEmpty()||!BuildingCatalog.validCoordinate(lat,lng)?null:encode(name)+","+lat+","+lng;}
    }
    static String encode(String value){
        StringBuilder out=new StringBuilder();
        for(byte item:value.getBytes(StandardCharsets.UTF_8)){int c=item&255;
            if(c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='-'||c=='.'||c=='_'||c=='~')out.append((char)c);
            else out.append('%').append("0123456789ABCDEF".charAt(c>>4)).append("0123456789ABCDEF".charAt(c&15));
        }return out.toString();
    }
    static String destination(String name,double lat,double lng){String path=new Endpoint(name,lat,lng).path();return path==null?null:"https://map.kakao.com/link/to/"+path;}
    static String map(JSONObject b){Endpoint endpoint=Endpoint.building(b);String path=endpoint==null?null:endpoint.path();return path==null?null:"https://map.kakao.com/link/map/"+path;}
    static String route(Endpoint start,Endpoint end,Transport mode){
        if(start==null||end==null||mode==null||start.lat==end.lat&&start.lng==end.lng)return null;
        String from=start.path(),to=end.path();return from==null||to==null?null:"https://map.kakao.com/link/by/"+mode.value+"/"+from+"/"+to;
    }
    static String inApp(String address){
        try{
            URI url=new URI(address);String scheme=url.getScheme(),host=url.getHost();
            if(scheme==null||host==null)return null;scheme=scheme.toLowerCase(java.util.Locale.ROOT);host=host.toLowerCase(java.util.Locale.ROOT);
            if(!scheme.equals("https")&&!scheme.equals("http")||url.getRawUserInfo()!=null
                    ||!(host.equals("map.kakao.com")||host.endsWith(".map.kakao.com")||host.equals("map.daum.net")||host.endsWith(".map.daum.net"))
                    ||url.getPort()!=-1&&url.getPort()!=443&&!(scheme.equals("http")&&url.getPort()==80))return null;
            // Preserve already-encoded names, route parameters and client-side history fragments.
            return "https://"+host+(url.getRawPath()==null?"":url.getRawPath())+(url.getRawQuery()==null?"":"?"+url.getRawQuery())+(url.getRawFragment()==null?"":"#"+url.getRawFragment());
        }catch(Exception e){return null;}
    }
}
