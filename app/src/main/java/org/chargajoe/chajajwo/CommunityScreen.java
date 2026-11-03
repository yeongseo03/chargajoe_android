package org.chargajoe.chajajwo;

import android.app.*;
import android.os.*;
import android.widget.*;
import android.view.*;
import java.time.*;
import java.util.*;
import org.json.*;

final class CommunityScreen {
    final MainActivity a;final LinearLayout view,controls,list,header;final Handler handler=new Handler(Looper.getMainLooper());
    boolean signup;
    final String[] boards={"all","free","question","goodwill"},boardNames={"전체","자유 이야기","질문·답변","선의"};
    final String[] tagNames={"전체 태그","시험·수업","대학원·연구","취업·인턴","학교생활","기타"};
    JSONArray posts=new JSONArray();String query="",error="";int board,tag,epoch;boolean savedOnly,loading,hasMore=true;long loaded;
    CommunityScreen(MainActivity a){
        this.a=a;view=a.column();view.setBackgroundColor(0xFFF6F8F7);LinearLayout title=a.column();title.setPadding(a.dp(16),0,a.dp(16),0);a.largeHeader(title,"사랑방",null);view.addView(title);header=a.page();header.setBackgroundColor(0xFFF6F8F7);
        EditText search=a.searchField(header,"글 제목 또는 내용 검색",UiActivity.WHITE);a.gap(header,10);
        search.addTextChangedListener(QuestScreen.watch(()->{query=search.getText().toString();handler.removeCallbacksAndMessages(null);handler.postDelayed(()->reload(),350);}));
        controls=a.column();header.addView(controls);view.addView(header);list=a.page();view.addView(a.scroll(list),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    void clearPrivate(){epoch++;loading=false;posts=new JSONArray();loaded=0;error="";render();}
    void reload(){epoch++;loading=false;loaded=0;posts=new JSONArray();hasMore=true;render();refresh(true);}
    void render(){
        controls.removeAllViews();header.setVisibility(a.service.signedIn()?View.VISIBLE:View.GONE);
        a.chips(controls,boardNames,board,i->{board=i;reload();});
        a.chips(controls,tagNames,tag,i->{tag=i;reload();});
        LinearLayout actions=a.row();CheckBox saved=new CheckBox(a);saved.setText("스크랩만");saved.setChecked(savedOnly);saved.setOnCheckedChangeListener((b,c)->{savedOnly=c;reload();});actions.addView(saved);
        actions.addView(a.button("+ 글쓰기",()->a.requireAccount(this::editor)),new LinearLayout.LayoutParams(0,a.dp(44),1));
        actions.addView(a.button("내 정보",()->a.requireAccount(this::profile)),new LinearLayout.LayoutParams(0,a.dp(44),1));controls.addView(actions);
        list.removeAllViews();
        if(!a.service.signedIn()){renderAuth();return;}
        list.setPadding(a.dp(16),a.dp(12),a.dp(16),a.dp(24));
        if(a.service.profile()!=null&&a.service.profile().optString("role").equals("moderator"))a.action(list,"운영진 관리",this::moderator);
        if(!error.isEmpty())a.note(list,error);
        for(int i=0;i<posts.length();i++){
            JSONObject p=posts.optJSONObject(i);LinearLayout c=a.card(list);
            a.note(c,p.optString("board").equals("goodwill")?"선의 · "+p.optString("review_state"):"소통 · "+p.optString("board"));
            a.section(c,p.optString("title"));String body=p.optString("body");a.note(c,body.substring(0,Math.min(body.length(),130)));
            a.note(c,p.optString("author_display")+" · 댓글 "+p.optInt("comment_count")+" · 추천 "+p.optInt("like_count")+" · 스크랩 "+p.optInt("save_count"));
            c.setOnClickListener(v->detail(p.optString("id")));
        }
        if(posts.length()==0&&!loading)a.note(list,"아직 게시글이 없어요.");
        if(loading)a.note(list,"불러오는 중…");
        if(hasMore&&posts.length()>0)a.action(list,"더 불러오기",()->fetch(false)).setEnabled(!loading);
        a.action(list,"새로고침",this::reload).setEnabled(!loading);
    }
    void renderAuth(){
        list.setBackgroundColor(0xFFF6F8F7);list.setPadding(a.dp(24),a.dp(24),a.dp(24),a.dp(24));list.addView(a.image(R.drawable.ic_users_round,34,UiActivity.TEAL),new LinearLayout.LayoutParams(a.dp(40),a.dp(40)));a.gap(list,18);
        list.addView(a.text("서울대 구성원의 이야기가 모이는 곳",22,UiActivity.INK,true));a.gap(list,18);TextView intro=a.text("글·댓글 작성과 익명 게시를 위해 계정이 필요해요. 학교 인증은 추후 도입할 예정입니다.",15,0xFF667774,false);intro.setLineSpacing(a.dp(3),1);list.addView(intro);
        EditText email=a.input(list,"이메일",false);email.setInputType(33);EditText password=a.input(list,"비밀번호 (6자 이상)",false);password.setInputType(129);TextView message=a.text("",13,0xFF1B302E,false);message.setVisibility(View.GONE);list.addView(message);for(EditText field:new EditText[]{email,password}){android.graphics.drawable.GradientDrawable border=a.shape(UiActivity.WHITE,5);border.setStroke(a.dp(1),UiActivity.LINE);field.setBackground(border);field.setTextSize(17);field.setHintTextColor(0xFFC4C4C8);field.setPadding(a.dp(8),0,a.dp(8),0);LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)field.getLayoutParams();lp.height=a.dp(34);lp.topMargin=a.dp(18);field.setLayoutParams(lp);}
        Button send=a.action(list,signup?"회원가입":"로그인",()->{});send.setEnabled(false);send.setBackground(a.shape(UiActivity.TEAL,12));((LinearLayout.LayoutParams)send.getLayoutParams()).topMargin=a.dp(18);android.text.TextWatcher validate=QuestScreen.watch(()->{boolean valid=email.getText().toString().contains("@")&&password.getText().length()>=6;send.setEnabled(valid);});email.addTextChangedListener(validate);password.addTextChangedListener(validate);
        send.setOnClickListener(v->{String address=email.getText().toString().trim(),secret=password.getText().toString();boolean creating=signup;send.setEnabled(false);a.async(()->{if(creating)return a.service.signUp(address,secret);a.service.signIn(address,secret);return true;},active->{if(active){a.accountChanged();reload();}else{message.setVisibility(View.VISIBLE);message.setText("인증 메일을 확인한 뒤 로그인해 주세요.");send.setEnabled(true);}},error->{message.setVisibility(View.VISIBLE);message.setText(error);send.setEnabled(true);});});
        Button toggle=a.button(signup?"이미 계정이 있나요? 로그인":"처음이신가요? 회원가입",0,UiActivity.TEAL,()->{signup=!signup;render();});toggle.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);toggle.setPadding(0,0,0,0);list.addView(toggle,new LinearLayout.LayoutParams(-1,a.dp(48)));
    }
    void refresh(boolean force){if(!a.service.signedIn()){render();return;}if(loading||!force&&System.currentTimeMillis()-loaded<60000)return;fetch(true);}
    void fetch(boolean reset){
        if(loading||!a.service.signedIn())return;loading=true;int generation=epoch;
        JSONObject params=CampusData.params("p_board",board==0?null:boards[board],"p_query",query.trim().isEmpty()?null:query.trim(),
            "p_tag",tag==0?null:tagNames[tag],"p_saved_only",savedOnly,"p_limit",30,"p_offset",reset?0:posts.length());render();
        a.async(()->a.service.array("community_feed",params,true),rows->{if(generation!=epoch)return;
            if(reset)posts=new JSONArray();for(int i=0;i<rows.length();i++)posts.put(rows.optJSONObject(i));
            hasMore=rows.length()==30;loading=false;loaded=System.currentTimeMillis();error="";render();
        },message->{if(generation!=epoch)return;loading=false;error=message;render();});
    }
    void mutate(String rpc,JSONObject params,Runnable done){a.async(()->a.service.rpc(rpc,params),ok->{done.run();loaded=0;refresh(true);});}
    void detail(String id){
        a.async(()->{
            Object raw=a.service.rpc("community_post_view",CampusData.params("p_post_id",id));
            if(!(raw instanceof JSONObject))throw new IllegalStateException("게시물이 삭제되거나 접근할 수 없어요.");
            return CampusData.params("post",raw,"comments",a.service.array("community_comments_list",CampusData.params("p_post_id",id),true));
        },result->showDetail(result.optJSONObject("post"),result.optJSONArray("comments")));
    }
    void showDetail(JSONObject p,JSONArray comments){
        String id=p.optString("id");LinearLayout c=a.page();a.title(c,p.optString("title"));a.note(c,p.optString("author_display")+" · "+p.optString("created_at"));a.note(c,p.optString("body"));
        if(!p.isNull("info_kind"))a.note(c,"정보 유형: "+p.optString("info_kind")+" · "+p.optString("review_state"));
        if(!p.isNull("expires_at"))a.note(c,"정보 유효기간: "+p.optString("expires_at"));
        if(p.optString("source_url").startsWith("https://"))a.action(c,"자료 출처 확인",()->a.open(p.optString("source_url")));
        JSONArray tags=p.optJSONArray("tags");if(tags!=null){StringBuilder joined=new StringBuilder();for(int i=0;i<tags.length();i++){if(i>0)joined.append(" · ");joined.append(tags.optString(i));}a.note(c,joined.toString());}
        AlertDialog d=a.dialog("게시글",c);
        a.action(c,(p.optBoolean("is_liked")?"추천 취소":"추천")+" · "+p.optInt("like_count"),()->mutate("community_toggle_like",CampusData.params("p_post_id",id),()->{d.dismiss();detail(id);}));
        a.action(c,p.optBoolean("is_saved")?"스크랩 취소":"스크랩",()->mutate("community_toggle_save",CampusData.params("p_post_id",id),()->{d.dismiss();detail(id);}));
        if(p.optBoolean("mine"))a.action(c,"내 글 삭제",()->a.confirm("게시글 삭제","게시글을 삭제할까요?",()->mutate("community_delete_post",CampusData.params("p_post_id",id),d::dismiss)));
        else{
            a.action(c,"게시글 신고",()->report(id,null));
            a.action(c,"작성자 차단",()->a.confirm("작성자 차단","이 작성자의 글을 숨길까요?",()->mutate("community_block_author",CampusData.params("p_post_id",id),()->{d.dismiss();reload();})));
        }
        a.section(c,"댓글 "+comments.length());
        for(int i=0;i<comments.length();i++){
            JSONObject comment=comments.optJSONObject(i);LinearLayout row=a.card(c);a.note(row,comment.optString("author_display")+" · "+comment.optString("created_at"));a.note(row,comment.optString("body"));
            if(comment.optBoolean("mine"))a.action(row,"댓글 삭제",()->mutate("community_delete_comment",CampusData.params("p_comment_id",comment.optString("id")),()->{d.dismiss();detail(id);}));
            else a.action(row,"댓글 신고",()->report(null,comment.optString("id")));
        }
        EditText text=a.input(c,"댓글을 남겨보세요",true);Spinner identity=a.choice(c,new String[]{"익명","닉네임"});
        a.action(c,"댓글 등록",()->{String body=text.getText().toString().trim();if(body.isEmpty()||body.length()>2000){a.toast("댓글은 1~2,000자로 적어주세요");return;}
            mutate("community_create_comment",CampusData.params("p_post_id",id,"p_body",body,"p_display_mode",identity.getSelectedItemPosition()==0?"anonymous":"nickname"),()->{d.dismiss();detail(id);});
        });d.show();
    }
    void report(String post,String comment){
        LinearLayout c=a.page();EditText reason=a.input(c,"신고 이유",true);AlertDialog d=a.dialog("신고",c);
        a.action(c,"신고 접수",()->{String value=reason.getText().toString().trim();if(value.length()<2){a.toast("신고 이유를 적어주세요");return;}
            mutate("community_report",CampusData.params("p_post_id",post,"p_comment_id",comment,"p_reason",value),()->{d.dismiss();a.toast("신고를 접수했어요");});});d.show();
    }
    void editor(){
        LinearLayout c=a.page();Spinner board=a.choice(c,new String[]{"자유 이야기","질문·답변","선의"});EditText title=a.input(c,"제목 (2~120자)",false),body=a.input(c,"내용 (2~10,000자)",true);
        Spinner identity=a.choice(c,new String[]{"익명","닉네임"});a.section(c,"선의 정보");Spinner kind=a.choice(c,new String[]{"경험 공유","학습 자료","공식 정보","생활 정보"});
        EditText source=a.input(c,"출처 URL (https://, 선택)",false);LinearLayout tags=a.column();List<CheckBox> checks=new ArrayList<>();
        for(int i=1;i<tagNames.length;i++){CheckBox check=new CheckBox(a);check.setText(tagNames[i]);checks.add(check);tags.addView(check);}c.addView(tags);
        CheckBox expiry=new CheckBox(a);expiry.setText("정보 유효기간 설정");c.addView(expiry);LocalDate[] until={LocalDate.now(AppData.SEOUL).plusDays(30)};
        Button date=a.action(c,until[0].toString(),()->{});date.setOnClickListener(v->{LocalDate t=until[0];new DatePickerDialog(a,(dp,y,m,d)->{until[0]=LocalDate.of(y,m+1,d);date.setText(until[0].toString());},t.getYear(),t.getMonthValue()-1,t.getDayOfMonth()).show();});
        TextView error=a.text("",14,0xFFC4500F,false);c.addView(error);AlertDialog d=a.dialog("글쓰기",c);
        Button submit=a.action(c,"등록",()->{});submit.setOnClickListener(v->{
            String t=title.getText().toString().trim(),b=body.getText().toString().trim(),url=source.getText().toString().trim();
            if(t.length()<2||t.length()>120||b.length()<2||b.length()>10000){error.setText("제목·내용 길이를 확인해주세요.");return;}
            if(!url.isEmpty()&&(!url.startsWith("https://")||android.net.Uri.parse(url).getHost()==null||url.matches(".*\\s.*"))){error.setText("출처 URL은 https:// 주소를 사용해 주세요.");return;}
            boolean goodwill=board.getSelectedItemPosition()==2;JSONArray selected=new JSONArray();for(CheckBox check:checks)if(check.isChecked())selected.put(check.getText().toString());
            JSONObject params=CampusData.params("p_board",new String[]{"free","question","goodwill"}[board.getSelectedItemPosition()],"p_title",t,"p_body",b,
                "p_display_mode",identity.getSelectedItemPosition()==0?"anonymous":"nickname","p_tags",goodwill?selected:new JSONArray(),
                "p_info_kind",goodwill?new String[]{"experience","study","official","practical"}[kind.getSelectedItemPosition()]:null,
                "p_source_url",goodwill&&!url.isEmpty()?url:null,"p_expires_at",goodwill&&expiry.isChecked()?until[0].toString():null);
            submit.setEnabled(false);a.async(()->a.service.rpc("community_create_post",params),ok->{d.dismiss();reload();},message->{submit.setEnabled(true);error.setText(message);});
        });d.show();
    }
    void profile(){
        a.async(()->CampusData.params("blocks",a.service.array("community_my_blocks",new JSONObject(),true),"contributions",a.service.array("community_my_contributions",new JSONObject(),true)),r->{
            LinearLayout c=a.page();a.section(c,"승인된 정보 기여");JSONArray contributions=r.optJSONArray("contributions");
            if(contributions.length()==0)a.note(c,"아직 인정된 정보 기여가 없어요.");
            for(int i=0;i<contributions.length();i++){JSONObject v=contributions.optJSONObject(i);a.note(c,v.optString("title")+" · "+v.optString("kind")+" · "+v.optString("recorded_at"));}
            a.section(c,"차단된 회원");JSONArray blocks=r.optJSONArray("blocks");if(blocks.length()==0)a.note(c,"차단된 회원이 없어요.");AlertDialog d=a.dialog("사랑방 프로필",c);
            for(int i=0;i<blocks.length();i++){JSONObject v=blocks.optJSONObject(i);a.action(c,"차단 해제 · "+v.optString("created_at"),()->mutate("community_unblock",CampusData.params("p_block_id",v.optString("id")),()->{d.dismiss();profile();}));}
            a.action(c,"닉네임·계정 관리",()->{d.dismiss();a.accountSettings();});d.show();
        });
    }
    void moderator(){
        a.async(()->CampusData.params("pending",a.service.array("community_admin_pending",new JSONObject(),true),"reports",a.service.array("community_admin_reports",new JSONObject(),true)),r->{
            LinearLayout c=a.page();EditText note=a.input(c,"검토 메모 (선택)",true);AlertDialog d=a.dialog("사랑방 운영진",c);
            a.section(c,"정보 검토 대기");JSONArray pending=r.optJSONArray("pending");
            if(pending.length()==0)a.note(c,"대기 중인 정보가 없습니다.");
            for(int i=0;i<pending.length();i++){JSONObject p=pending.optJSONObject(i);LinearLayout card=a.card(c);a.section(card,p.optString("title"));a.note(card,p.optString("body"));
                if(p.optString("source_url").startsWith("https://"))a.action(card,"출처 보기",()->a.open(p.optString("source_url")));
                String[] states={"source_checked","recommended","rejected"},names={"출처 확인","추천","반려"};
                for(int j=0;j<states.length;j++){final int index=j;a.action(card,names[j],()->mutate("community_admin_review",CampusData.params("p_post_id",p.optString("id"),"p_state",states[index],"p_note",note.getText().toString()),()->{d.dismiss();moderator();}));}
            }
            a.section(c,"신고 접수");JSONArray reports=r.optJSONArray("reports");if(reports.length()==0)a.note(c,"미처리 신고가 없습니다.");
            for(int i=0;i<reports.length();i++){JSONObject p=reports.optJSONObject(i);LinearLayout card=a.card(c);a.note(card,p.optString("reason")+" · "+p.optString("created_at"));
                a.action(card,"숨기기",()->mutate("community_admin_resolve_report",CampusData.params("p_report_id",p.optString("id"),"p_hide",true,"p_dismiss",false),()->{d.dismiss();moderator();}));
                a.action(card,"기각",()->mutate("community_admin_resolve_report",CampusData.params("p_report_id",p.optString("id"),"p_hide",false,"p_dismiss",true),()->{d.dismiss();moderator();}));
            }d.show();
        });
    }
}
