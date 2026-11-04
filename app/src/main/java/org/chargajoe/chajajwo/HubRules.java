package org.chargajoe.chajajwo;
import org.json.JSONObject;
final class HubRules {
 static boolean includes(String kind,JSONObject r){
  switch(kind){
   case "quest_created":return r.optBoolean("is_mine");
   case "quest_accepted":return !r.optBoolean("is_mine")&&!r.isNull("my_participation_status")&&!r.optString("my_participation_status").isEmpty();
   case "lost":case "found":case "posts":return r.optBoolean("mine");
   case "saved":return r.optBoolean("is_saved");
   case "sent":case "received":return true; // Party-scoped RPCs authorize these lists.
   default:return false;
  }
 }
}
