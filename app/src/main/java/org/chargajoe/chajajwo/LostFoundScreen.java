package org.chargajoe.chajajwo;

import android.app.*;
import android.widget.*;
import android.view.*;
import java.time.*;
import java.util.*;
import org.json.*;

final class LostFoundScreen {
    final MainActivity a;final ScrollView view;final LinearLayout content;
    JSONArray centers,found=new JSONArray(),lost=new JSONArray(),inbox=new JSONArray(),claims=new JSONArray(),leads=new JSONArray();
    String error="";int section,epoch;long loaded;boolean loading;
    static final String[] KINDS={"지갑","전자기기","학생증","우산","의류","가방","열쇠","기타"};
    LostFoundScreen(MainActivity a){this.a=a;centers=a.campus.fallbackCenters;content=a.page();view=a.scroll(content);render();}
    void clearPrivate(){epoch++;loading=false;loaded=0;found=new JSONArray();lost=new JSONArray();inbox=new JSONArray();claims=new JSONArray();leads=new JSONArray();render();a.home.refreshMarkers();}
    void refresh(boolean force){
        if(loading||!force&&System.currentTimeMillis()-loaded<60000)return;
        loading=true;int generation=epoch;
        a.async(()->{
            JSONObject result=new JSONObject();
            try{result.put("centers",a.service.array("lf_centers_list",new JSONObject(),false));}catch(Exception e){result.put("error","센터 정보를 불러오지 못해 확인된 기본 정보를 표시합니다. "+e.getMessage());}
            if(a.service.signedIn()){
                try{
                    result.put("found",a.service.array("lf_found_list",new JSONObject(),true));
                    result.put("lost",a.service.array("lf_lost_list",new JSONObject(),true));
                    result.put("inbox",a.service.array("lf_my_claims_inbox",new JSONObject(),true));
                    result.put("claims",a.service.array("lf_my_claims",new JSONObject(),true));
                    result.put("leads",a.service.array("lf_my_leads",new JSONObject(),true));
                }catch(Exception e){result.put("error","습득물·분실 의뢰를 불러오지 못했습니다: "+e.getMessage());}
            }return result;
        },r->{if(generation!=epoch)return;loading=false;error=r.optString("error");
            centers=r.optJSONArray("centers")==null?a.campus.fallbackCenters:r.optJSONArray("centers");
            found=arr(r,"found");lost=arr(r,"lost");inbox=arr(r,"inbox");claims=arr(r,"claims");leads=arr(r,"leads");
            if(error.isEmpty())loaded=System.currentTimeMillis();render();a.home.refreshMarkers();
        },message->{if(generation!=epoch)return;loading=false;error=message;render();});
    }
    static JSONArray arr(JSONObject r,String key){JSONArray a=r.optJSONArray(key);return a==null?new JSONArray():a;}
    void render(){
        content.removeAllViews();content.setPadding(a.dp(16),0,a.dp(16),a.dp(24));a.largeHeader(content,"분실물",a.iconButton(R.drawable.ic_refresh_cw,"새로고침",UiActivity.TEAL,()->refresh(true)));a.gap(content,16);content.addView(a.text("학교 안에서 발견하거나 잃어버린 물건을 공유해요.",15,UiActivity.SUB,false));a.gap(content,16);
        LinearLayout actions=a.row();actions.addView(reportAction("분실물을 발견했어요",R.drawable.ic_package,()->a.requireAccount(()->editor(true))),new LinearLayout.LayoutParams(0,a.dp(100),1));
        LinearLayout.LayoutParams lostButton=new LinearLayout.LayoutParams(0,a.dp(100),1);lostButton.leftMargin=a.dp(12);actions.addView(reportAction("물건을 잃어버렸어요",R.drawable.ic_search,()->a.requireAccount(()->editor(false))),lostButton);content.addView(actions);a.gap(content,16);
        a.segments(content,new String[]{"분실물센터","발견된 물건","찾는 물건"},section,i->{section=i;render();});a.gap(content,4);if(!error.isEmpty())a.note(content,error);
        if(section==0)for(int i=0;i<centers.length();i++)center(content,centers.optJSONObject(i));
        else if(!a.service.signedIn())a.note(content,"게시물 조회는 로그인 후 이용할 수 있어요.");
        else{JSONArray rows=section==1?found:lost;if(rows.length()==0)a.note(content,"등록된 물건이 없어요. 첫 신고를 등록해 주세요.");
            for(int i=0;i<rows.length();i++){JSONObject item=rows.optJSONObject(i);LinearLayout c=a.card(content);a.section(c,item.optString("title"));a.note(c,item.optString("category")+" · "+item.optString("location_name"));a.note(c,section==1?"회원이 등록한 습득 정보":"회원이 등록한 분실 추정 장소");c.setOnClickListener(v->detail(item,section==1));}}
        if(a.service.signedIn())responses();else a.action(content,"로그인하고 습득물·분실 의뢰 보기",()->a.auth(()->refresh(true)));
    }
    View reportAction(String label,int icon,Runnable run){LinearLayout c=a.column();c.setPadding(a.dp(14),a.dp(14),a.dp(14),a.dp(14));c.setBackground(a.shape(UiActivity.WHITE,14));c.addView(a.image(icon,24,UiActivity.TEAL),new LinearLayout.LayoutParams(a.dp(24),a.dp(24)));a.gap(c,8);c.addView(a.text(label,15,UiActivity.TEAL,true));c.setContentDescription(label.replace('\n',' '));c.setFocusable(true);c.setOnClickListener(v->run.run());return c;}
    void center(LinearLayout parent,JSONObject c){
        LinearLayout card=a.card(parent);card.setPadding(a.dp(15),a.dp(15),a.dp(15),a.dp(15));card.setBackground(a.shape(UiActivity.WHITE,13));card.addView(a.text(c.optString("name"),17,UiActivity.INK,true));a.gap(card,8);card.addView(a.text(c.optString("building")+" · "+c.optString("room"),15,UiActivity.INK,false));a.gap(card,8);
        card.addView(a.text(c.isNull("weekday_hours")||c.optString("weekday_hours").isEmpty()?"운영시간 미확인":c.optString("weekday_hours"),15,UiActivity.TEAL,false));a.gap(card,8);
        card.addView(a.text(c.optString("weekend_holiday_note"),12,UiActivity.SUB,false));a.gap(card,8);card.addView(a.text(c.optString("custody_note"),12,UiActivity.INK,false));a.gap(card,8);
        LinearLayout actions=a.row();smallLink(actions,"지도에서 보기",R.drawable.ic_map,()->focus("center:"+c.optString("id"),c));
        if(!c.isNull("phone")&&!c.optString("phone").isEmpty())smallLink(actions,"전화",R.drawable.ic_phone,()->a.open("tel:"+c.optString("phone")));
        smallLink(actions,"공식 안내",R.drawable.ic_external_link,()->a.open(c.optString("source_url")));card.addView(actions);a.gap(card,8);card.addView(a.text("확인 기준: "+c.optString("checked_on"),11,UiActivity.SUB,false));
    }
    void smallLink(LinearLayout parent,String label,int icon,Runnable run){Button b=a.button(label,0x1F0F7F74,UiActivity.TEAL,run);b.setTextSize(12);b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);b.setBackground(a.shape(0x1F0F7F74,6));b.setPadding(a.dp(10),0,a.dp(10),0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(28));lp.rightMargin=a.dp(8);parent.addView(b,lp);}
    void responses(){
        if(claims.length()>0)a.section(content,"내가 보낸 소유권 확인 요청");
        for(int i=0;i<claims.length();i++){JSONObject c=claims.optJSONObject(i);a.note(content,c.optString("found_title")+" · "+status(c.optString("status")));}
        if(inbox.length()>0)a.section(content,"내 습득물에 도착한 확인 요청");
        for(int i=0;i<inbox.length();i++){
            JSONObject c=inbox.optJSONObject(i);LinearLayout row=a.card(content);a.section(row,c.optString("found_title"));a.note(row,"비공개 소유권 확인: "+c.optString("proof_note"));a.note(row,status(c.optString("status")));
            if(c.optString("status").equals("pending")){
                a.action(row,"확인",()->write("lf_claim_resolve",CampusData.params("p_claim_id",c.optString("id"),"p_status","accepted"),()->{}));
                a.action(row,"반려",()->write("lf_claim_resolve",CampusData.params("p_claim_id",c.optString("id"),"p_status","rejected"),()->{}));
            }
        }
        if(leads.length()>0)a.section(content,"내 분실 의뢰 관련 제보");
        for(int i=0;i<leads.length();i++)a.note(content,"관련 습득물: "+leads.optJSONObject(i).optString("found_title"));
    }
    static String status(String v){return v.equals("pending")?"확인 대기":v.equals("accepted")?"신고자가 확인했어요":v.equals("rejected")?"반려":v;}
    void write(String name,JSONObject params,Runnable done){a.async(()->a.service.rpc(name,params),ok->{done.run();refresh(true);});}
    void focus(String id,JSONObject record){a.showTab("home");a.home.lostOnly=true;a.home.filter=2;a.home.selectedId=id;a.home.focus(record.optDouble("latitude"),record.optDouble("longitude"));a.home.refreshMarkers();}
    void detail(JSONObject r,boolean isFound){
        LinearLayout c=a.page();a.section(c,r.optString("title"));a.note(c,r.optString("category")+" · "+r.optString("location_name"));a.note(c,r.optString("description","추가 설명 없음"));
        a.note(c,"회원 등록 정보이며 공식 확인을 의미하지 않습니다.");a.note(c,"시각: "+r.optString("event_at"));a.note(c,"상태: "+r.optString("status"));
        if(isFound)a.note(c,r.optString("custody").equals("center")?"센터 인계(회원 신고)":r.optString("custody").equals("sighting")?"발견 사실 제보":"습득자 보관 중(회원 신고)");
        AlertDialog d=a.dialog("분실물 상세",c);
        a.action(c,"지도에서 위치 보기",()->{d.dismiss();focus((isFound?"found:":"lost:")+r.optString("id"),r);});
        if(isFound&&!r.optBoolean("mine"))a.action(c,"내 물건 같아요",()->{
            LinearLayout proof=a.page();a.note(proof,"공개 설명에 없는 특징을 비공개로 제출해주세요. 최종 소유권 확인은 신고자 또는 공식 보관처가 진행합니다.");
            EditText text=a.input(proof,"확인 내용 (10~500자)",true);AlertDialog pd=a.dialog("소유자 확인 요청",proof);
            a.action(proof,"요청",()->{String value=text.getText().toString().trim();if(value.length()<10||value.length()>500){a.toast("확인 내용을 10~500자로 적어주세요");return;}
                write("lf_claim_create",CampusData.params("p_found_id",r.optString("id"),"p_proof_note",value),()->{pd.dismiss();d.dismiss();});});pd.show();
        });
        if(r.optBoolean("mine")){
            a.action(c,isFound?"주인에게 반환 완료":"물건을 찾았어요",()->write(isFound?"lf_found_status":"lf_lost_status",CampusData.params("p_id",r.optString("id"),"p_status",isFound?"returned":"resolved"),d::dismiss));
            a.action(c,"목록에서 종료",()->write(isFound?"lf_found_status":"lf_lost_status",CampusData.params("p_id",r.optString("id"),"p_status","closed"),d::dismiss));
            if(isFound&&lost.length()>0)a.action(c,"관련 분실 의뢰에 제보",()->{
                String[] titles=new String[lost.length()];for(int i=0;i<titles.length;i++)titles[i]=lost.optJSONObject(i).optString("title");
                new AlertDialog.Builder(a).setTitle("관련 의뢰 선택").setItems(titles,(dialog,index)->write("lf_lead_create",CampusData.params("p_found_id",r.optString("id"),"p_request_id",lost.optJSONObject(index).optString("id")),d::dismiss)).show();
            });
        }d.show();
    }
    void editor(boolean isFound){
        LinearLayout c=a.page();Spinner kind=a.choice(c,KINDS);EditText title=a.input(c,"물건 이름",false),description=a.input(c,isFound?"공개 가능한 외형 설명 (선택)":"물건 특징 (색상·형태 등)",true);
        ZonedDateTime[] event={ZonedDateTime.now(AppData.SEOUL)};Button date=a.action(c,"발견 / 마지막 확인 시각: "+event[0].toLocalDate(),()->{});
        date.setOnClickListener(v->{
            ZonedDateTime t=event[0];DatePickerDialog picker=new DatePickerDialog(a,(p,y,m,d)->new TimePickerDialog(a,(time,h,min)->{
                event[0]=ZonedDateTime.of(y,m+1,d,h,min,0,0,AppData.SEOUL);date.setText(event[0].toLocalDate()+" "+event[0].toLocalTime());
            },t.getHour(),t.getMinute(),true).show(),t.getYear(),t.getMonthValue()-1,t.getDayOfMonth());picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();
        });
        JSONObject[] building={null};TextView location=a.text("건물을 선택해주세요",14,UiActivity.SUB,false);c.addView(location);
        a.action(c,"건물 이름 또는 동 번호 검색",()->a.home.chooseBuilding(b->{building[0]=b;location.setText(CampusData.title(b));}));
        Spinner custody=isFound?a.choice(c,new String[]{"제가 보관 중이에요","분실물센터에 인계했어요","발견 사실만 제보해요"}):null;
        String[] centerNames=new String[centers.length()];for(int i=0;i<centerNames.length;i++)centerNames[i]=centers.optJSONObject(i).optString("name");
        Spinner center=isFound?a.choice(c,centerNames):null;
        a.note(c,"실제 인계하지 않았다면 센터 인계를 선택하지 마세요.\n실명·학번·연락처·카드 번호와 비밀번호를 공개 설명에 입력하지 마세요.");
        TextView error=a.text("",14,0xFFC4500F,false);c.addView(error);AlertDialog d=a.dialog(isFound?"분실물을 발견했어요":"물건을 잃어버렸어요",c);
        Button send=a.action(c,"등록",()->{});
        send.setOnClickListener(v->{
            String t=title.getText().toString().trim(),body=description.getText().toString().trim();
            if(t.length()<2||t.length()>100||body.length()>1000||!isFound&&body.length()<2||building[0]==null||event[0].toInstant().isAfter(Instant.now().plusSeconds(300))){error.setText("물품 정보·건물·시각을 확인해주세요.");return;}
            JSONObject b=building[0],params=CampusData.params("p_category",KINDS[kind.getSelectedItemPosition()],"p_title",t,"p_description",body,"p_location_name",b.optString("name"),
                "p_latitude",b.optDouble("latitude"),"p_longitude",b.optDouble("longitude"),"p_event_at",event[0].toInstant().toString());
            if(isFound){String held=new String[]{"finder","center","sighting"}[custody.getSelectedItemPosition()];params=merge(params,"p_custody",held,"p_center_id",held.equals("center")?centers.optJSONObject(center.getSelectedItemPosition()).optString("id"):null);}
            JSONObject submitted=params;send.setEnabled(false);
            a.async(()->a.service.rpc(isFound?"lf_found_create":"lf_lost_create",submitted),ok->{d.dismiss();refresh(true);},message->{send.setEnabled(true);error.setText(message);});
        });d.show();
    }
    static JSONObject merge(JSONObject original,Object... fields){JSONObject extra=CampusData.params(fields);for(java.util.Iterator<String> keys=extra.keys();keys.hasNext();)try{String key=keys.next();original.put(key,extra.get(key));}catch(JSONException e){throw new IllegalArgumentException(e);}return original;}
}
