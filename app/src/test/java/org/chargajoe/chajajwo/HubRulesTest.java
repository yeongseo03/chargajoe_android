package org.chargajoe.chajajwo;
import org.junit.Test;
import org.json.*;
import static org.junit.Assert.*;
public class HubRulesTest {
 @Test public void ownershipAndParticipationRemainDistinct()throws Exception{
  JSONObject owner=new JSONObject().put("is_mine",true).put("my_participation_status","accepted");
  JSONObject participant=new JSONObject().put("is_mine",false).put("my_participation_status","approved");
  assertTrue(HubRules.includes("quest_created",owner));assertFalse(HubRules.includes("quest_accepted",owner));
  assertTrue(HubRules.includes("quest_accepted",participant));assertFalse(HubRules.includes("quest_created",participant));
  assertFalse(HubRules.includes("quest_accepted",new JSONObject().put("my_participation_status",JSONObject.NULL)));
  assertFalse(HubRules.includes("quest_accepted",new JSONObject()));
 }
 @Test public void personalListsNeverTreatOtherAuthorsAsMine()throws Exception{
  for(String kind:new String[]{"lost","found","posts"}){
   assertFalse(HubRules.includes(kind,new JSONObject().put("mine",false).put("title","Other person's post")));
   assertFalse(HubRules.includes(kind,new JSONObject()));assertTrue(HubRules.includes(kind,new JSONObject().put("mine",true)));
  }
 }
 @Test public void savedListUsesServerSaveFlagIndependentlyOfAuthorship()throws Exception{
  assertTrue(HubRules.includes("saved",new JSONObject().put("is_saved",true).put("mine",false)));
  assertFalse(HubRules.includes("saved",new JSONObject().put("is_saved",false).put("mine",true)));
  assertFalse(HubRules.includes("saved",new JSONObject()));
 }
}
