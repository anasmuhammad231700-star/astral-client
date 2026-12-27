package com.astralclient.network;
import com.google.gson.JsonObject;
import java.util.UUID;
public class AstralBadgesTest {
  static void check(boolean b, String m){ if(!b) throw new AssertionError(m); System.out.println("ok  "+m); }
  public static void main(String[] a) throws Exception {
    UUID founder = UUID.fromString("72856044-1678-48e8-b44f-d14baabff204");
    UUID other = UUID.fromString("11111111-1111-1111-1111-111111111111");
    check(AstralBadges.rankOf(founder)==AstralBadges.Rank.FOUNDER, "built-in founder without network/cache");
    check(AstralBadges.rankOf(other)==AstralBadges.Rank.USER, "unknown Astral user defaults to white USER");
    check(AstralBadges.color(AstralBadges.Rank.USER)==0xF2F3F7, "user colour");
    JsonObject u = new JsonObject(); u.addProperty("rank","staff");
    AstralBadges.fromServer(AstralBadges.key(other), u);
    check(AstralBadges.rankOf(other)==AstralBadges.Rank.STAFF, "worker rank field applied");
    JsonObject old = new JsonObject();
    AstralBadges.fromServer(AstralBadges.key(other), old);
    check(AstralBadges.rankOf(other)==AstralBadges.Rank.STAFF, "old worker (no rank field) keeps known rank");
    java.util.Map<String,AstralBadges.Rank> m = AstralBadges.parseDirectory("{\"ranks\":{\"22222222-2222-2222-2222-222222222222\":\"Beta\",\"bad\":\"staff\",\"33333333333333333333333333333333\":\"hacker\"}}");
    check(m.size()==1 && m.get("22222222222222222222222222222222")==AstralBadges.Rank.BETA, "directory parse: normalises, drops bad keys/ranks");
    check(AstralBadges.parseDirectory("<html>404</html>")==null, "garbage directory ignored");
    int c = AstralBadges.color(AstralBadges.Rank.FOUNDER);
    check(((c>>16)&255)>=0x7C && ((c>>16)&255)<=0xC3, "founder animated colour within accent range");
    Thread.sleep(6000); // let the background directory fetch (live ranks.json, may 404 before deploy) run without crashing
    check(AstralBadges.rankOf(founder)==AstralBadges.Rank.FOUNDER, "founder still founder after directory refresh attempt");
  }
}
