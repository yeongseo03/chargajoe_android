package org.chargajoe.chajajwo;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Links published by SNU Library. No credentials or inferred availability. */
final class StudyRoomSources {
    static final String GUIDE="https://lib.snu.ac.kr/using/facility/?libcode=&type=F002";
    static final class Source {
        final String id,name,location,hours,access,detail,status,url,phone;
        final boolean login;
        Source(String id,String name,String location,String hours,String access,String detail,
               String status,String url,String phone,boolean login){
            this.id=id;this.name=name;this.location=location;this.hours=hours;this.access=access;
            this.detail=detail;this.status=status;this.url=url;this.phone=phone;this.login=login;
        }
    }
    static final List<Source> ALL=Collections.unmodifiableList(Arrays.asList(
        new Source("kwanjeong","관정도서관","62-1동 · 2층, 4층","매일 09:00–23:00",
            "서울대 재학생 · 학교 로그인 필요",
            "공식 예약 시스템에 로그인한 뒤 그룹스터디룸과 날짜를 선택하면 호실별 예약 시간을 볼 수 있어요. 3일 전부터 최대 3시간 예약할 수 있어요. G431은 예약 없이 선착순으로 이용해요.",
            "학교 로그인 후 시간표 확인","https://k-rsv.snu.ac.kr/NEW_SNU_BOOKING/LibLogin1.jsp","02-880-5295",true),
        new Source("dental","치의학도서관","치의학도서관 · 2층","평일 09:00–18:00",
            "치의학대학원 소속 교수·학생",
            "도서관에서 공개한 공동학습실 신청 캘린더예요. 날짜를 선택해 등록된 예약 시간을 확인하세요. 캘린더에 일정이 없더라도 이용 가능 여부는 도서관에 확인해 주세요.",
            "공개 신청 캘린더","https://calendar.google.com/calendar/embed?src=jqae22130lgsuifl9mj552usvo%40group.calendar.google.com&ctz=Asia%2FSeoul&mode=WEEK","02-740-8621",false),
        new Source("vet","수의학도서관","81동 · 공동학습실 G1–G5","평일 09:00–18:00",
            "수의과대학 소속 교수·학생 · 3명 이상",
            "공식 안내에 연결된 신청 현황 페이지예요. 현재 공개 페이지에서 시간표를 확인하지 못했어요. 예약 가능 시간을 전화로 확인해 주세요. 각 실은 3–10명, 하루 1회 최대 3시간 이용 안내가 있어요.",
            "시간표 제공 여부 확인 필요","https://libguide.snu.ac.kr/c.php?g=473443&p=4490399","02-880-1218",false),
        new Source("agriculture","농학도서관","농학도서관 · 지하 1층 · Ⅰ·Ⅱ실","평일 09:00–18:00",
            "농업생명과학대학 소속 학생",
            "각 실 최대 6명, 최대 3시간 이용할 수 있어요. 공개 예약 시간표는 제공되지 않아 도서관에 문의해야 해요.",
            "전화로 예약 시간 확인",GUIDE,"02-880-9040",false)
    ));
    static Source find(String id){for(Source s:ALL)if(s.id.equals(id))return s;return ALL.get(0);}
    static String forBuilding(String number){
        if("62".equals(number)||"62-1".equals(number))return "kwanjeong";
        if("81".equals(number))return "vet";
        if("200".equals(number))return "agriculture";
        return null;
    }
    static boolean matches(String query){
        String q=query.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s","");
        return !q.isEmpty()&&(q.contains("스터디")||q.contains("공동학습")||q.contains("관정")||q.contains("study"));
    }
    /** SNU login redirects stay on HTTPS SNU origins; Google hosts are calendar-only. */
    static boolean allowed(String address){
        if(address==null)return false;
        try{
            URI u=new URI(address);String h=u.getHost(),p=u.getPath();
            if(!"https".equalsIgnoreCase(u.getScheme())||h==null||u.getRawUserInfo()!=null
                ||(u.getPort()!=-1&&u.getPort()!=443))return false;
            h=h.toLowerCase(java.util.Locale.ROOT);
            if(h.equals("snu.ac.kr")||h.endsWith(".snu.ac.kr"))return true;
            return h.equals("calendar.google.com")&&p!=null&&p.startsWith("/calendar/");
        }catch(Exception ignored){return false;}
    }
    static boolean schoolBrowser(String address){
        if(!allowed(address))return false;
        String host=URI.create(address).getHost();
        return "k-rsv.snu.ac.kr".equalsIgnoreCase(host)||"nsso.snu.ac.kr".equalsIgnoreCase(host);
    }
}
