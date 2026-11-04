package org.chargajoe.chajajwo;

import android.app.AlertDialog;
import android.widget.*;
import org.json.*;

/** Personal lists use only server-provided ownership flags and authenticated RPCs. */
final class ActivityHub {
 final MainActivity a;final String kind;final LinearLayout body;final AlertDialog dialog;
 final long epoch;final String user;JSONArray items=new JSONArray();int offset;boolean more,busy;String error="";
 ActivityHub(MainActivity a,String kind){this.a=a;this.kind=kind;epoch=a.service.epoch();user=a.service.userId();body=a.page();dialog=a.dialog(title(),body);}
 String title(){switch(kind){case "quest_created":return "등록한 퀘스트";case "quest_accepted":return "수락한 퀘스트";case "lost":return "분실 신고";case "found":return "습득 등록";case "sent":return "보낸 수령 요청";case "received":return "받은 수령 요청";case "posts":return "내 글";case "saved":return "저장한 글";default:return "즐겨찾기 식당";}}
 boolean current(){return dialog.isShowing()&&a.service.ready()&&epoch==a.service.epoch()&&user.equals(a.service.userId());}
 void show(){dialog.show();if(kind.equals("favorites"))favorites();else load(true);}
 void load(boolean reset){
  if(busy||!current())return;if(reset){items=new JSONArray();offset=0;more=false;}busy=true;error="";render();final int page=offset;
  a.async(()->{
   if(!user.equals(a.service.userId())||epoch!=a.service.epoch())throw new IllegalStateException("계정이 변경됐어요.");
   switch(kind){
    case "quest_created":case "quest_accepted":return a.service.array("quest_feed",CampusData.params("p_mine",true),true);
    case "lost":return a.service.array("lf_lost_list",new JSONObject(),true);
    case "found":return a.service.array("lf_found_list",new JSONObject(),true);
    case "sent":return a.service.array("lf_my_claims",new JSONObject(),true);
    case "received":return a.service.array("lf_my_claims_inbox",new JSONObject(),true);
    default:return a.service.array("community_feed",CampusData.params("p_board",null,"p_query",null,"p_tag",null,"p_saved_only",kind.equals("saved"),"p_limit",60,"p_offset",page),true);
   }
  },rows->{if(!current())return;busy=false;boolean paged=kind.equals("posts")||kind.equals("saved");more=paged&&rows.length()==60&&page+60<=10000;offset=page+rows.length();
   for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row!=null&&HubRules.includes(kind,row))items.put(row);}render();
  },message->{if(!current())return;busy=false;error=message;render();});
 }
 void render(){
  body.removeAllViews();a.note(body,"내 계정의 활동 · 최신 정보는 새로고침으로 확인하세요.");
  for(int i=0;i<items.length();i++){JSONObject r=items.optJSONObject(i);if(r==null)continue;
   if(kind.startsWith("quest_")){try{a.quests.card(body,QuestStore.normalize(r));}catch(Exception e){a.note(body,"퀘스트 정보를 확인할 수 없어요.");}continue;}
   if(kind.equals("sent")||kind.equals("received")){claim(r);continue;}
   LinearLayout card=a.card(body);a.section(card,r.optString("title"));
   if(kind.equals("found")||kind.equals("lost")){a.note(card,r.optString("location_name")+" · "+r.optString("status"));card.setOnClickListener(v->a.lostFound.detail(r,kind.equals("found")));}
   else{a.note(card,r.optString("created_at")+" · 댓글 "+r.optInt("comment_count"));card.setOnClickListener(v->a.community.detail(r.optString("id")));}
  }
  if(busy)a.note(body,"불러오는 중…");
  else if(!error.isEmpty()){a.note(body,"불러오지 못했어요. "+error);a.action(body,"다시 시도",()->load(items.length()==0));}
  else if(items.length()==0)a.note(body,more?"조회한 범위에 내 활동이 없어요. 다음 목록을 확인해 주세요.":"아직 "+title()+" 내역이 없어요.");
  if(more&&!busy){a.note(body,"다음 게시글 목록에서도 내 활동을 찾아요.");a.action(body,"더 불러오기",()->load(false));}
  if((kind.equals("posts")||kind.equals("saved"))&&offset>10000)a.note(body,"서버 조회 범위에 도달했어요. 더 오래된 글은 현재 목록에 포함되지 않을 수 있어요.");
  a.action(body,"새로고침",()->load(true)).setEnabled(!busy);
 }
 void claim(JSONObject r){
  LinearLayout card=a.card(body);a.section(card,r.optString("found_title","수령 요청"));a.note(card,LostFoundScreen.status(r.optString("status")));
  if(kind.equals("received")){a.note(card,"비공개 확인 내용 · "+r.optString("proof_note"));if(r.optString("status").equals("pending")){
   a.action(card,"수령 요청 확인",()->resolve(r,"accepted"));a.action(card,"수령 요청 반려",()->resolve(r,"rejected"));
  }}
 }
 void resolve(JSONObject r,String state){a.confirm(state.equals("accepted")?"수령 요청을 확인할까요?":"수령 요청을 반려할까요?","비공개 확인 내용을 검토한 뒤 처리해 주세요.",()->{
  if(!current())return;a.async(()->a.service.rpc("lf_claim_resolve",CampusData.params("p_claim_id",r.optString("id"),"p_status",state)),ok->{if(current()){a.lostFound.refresh(true);load(true);}});
 });}
 void favorites(){
  body.removeAllViews();DiningScreen dining=a.restaurants();a.note(body,"이 기기에서 현재 계정으로 저장한 식당입니다. 다른 기기와는 동기화되지 않아요.");int count=0;
  for(AppData.Place p:a.dining.places)if(dining.favorites.contains(p.id)){count++;LinearLayout card=a.card(body);a.section(card,p.name);a.note(card,p.building);a.action(card,"식단 보기",()->dining.detail(p));a.action(card,"즐겨찾기 해제",()->{dining.toggle(p);favorites();});}
  if(count==0)a.note(body,"즐겨찾는 식당이 없어요. 식당 탭에서 별을 눌러 추가해 보세요.");
  if(!a.getPreferences(0).contains(dining.favoriteKey)&&!a.getPreferences(0).getString("cj_favorite_restaurants","").isEmpty())a.action(body,"이 기기의 기존 즐겨찾기 가져오기",()->{dining.importFavorites();favorites();});
  a.action(body,"식당 둘러보기",()->{dialog.dismiss();a.showTab("dining");});
 }
}
