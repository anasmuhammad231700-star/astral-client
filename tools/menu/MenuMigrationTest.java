import com.astralclient.config.MenuMigration;
import com.astralclient.network.UuidKey;
import java.util.UUID;

/**
 * v1.6.2 unit test (no Minecraft needed): the main-menu migration and the cached UUID key.
 * Run by tools/menu/check_menu.sh against the compiled classes of each version (1.21.11, 26.4, 1.8.9).
 */
public class MenuMigrationTest {
   static int ok;
   static int fail;

   static void check(String name, boolean c) {
      if (c) {
         ok++;
      } else {
         fail++;
         System.out.println("FAIL " + name);
      }
   }

   public static void main(String[] a) {
      // configs written before 0.7.1 (or without a version) get the Astral main menu back
      check("null version is old", MenuMigration.savedBeforeFix(null));
      check("garbage version is old", MenuMigration.savedBeforeFix("abc"));
      check("0.7.0 is old", MenuMigration.savedBeforeFix("0.7.0-mc1.21.11"));
      check("0.6.0 is old", MenuMigration.savedBeforeFix("0.6.0-mc26.4"));
      check("0.5.0 1.8.9 is old", MenuMigration.savedBeforeFix("0.5.0-mc1.8.9"));
      check("0.7.1 is not old", !MenuMigration.savedBeforeFix("0.7.1-mc1.21.11"));
      check("0.7.10 is not old", !MenuMigration.savedBeforeFix("0.7.10-mc26.4"));
      check("0.8.0 is not old", !MenuMigration.savedBeforeFix("0.8.0"));
      check("1.0 is not old", !MenuMigration.savedBeforeFix("1.0"));
      // the value after load
      check("old config with menu off -> on", MenuMigration.mainMenuAfterLoad("0.7.0-mc1.21.11", false));
      check("old config with menu on -> on", MenuMigration.mainMenuAfterLoad("0.7.0-mc1.21.11", true));
      check("new config with menu off stays off (user choice)", !MenuMigration.mainMenuAfterLoad("0.7.1-mc1.21.11", false));
      check("new config with menu on stays on", MenuMigration.mainMenuAfterLoad("0.7.1-mc26.4", true));
      // UuidKey = toString without dashes, lower case; cached instance
      for (int i = 0; i < 2000; i++) {
         UUID u = UUID.randomUUID();
         if (!UuidKey.of(u).equals(u.toString().replace("-", "").toLowerCase())) {
            check("uuid key " + u, false);
         }
      }
      UUID f = UUID.fromString("72856044-1678-48e8-b44f-d14baabff204");
      check("founder key", "72856044167848e8b44fd14baabff204".equals(UuidKey.of(f)));
      check("cached instance", UuidKey.of(f) == UuidKey.of(f));
      check("null uuid", "".equals(UuidKey.of(null)));
      check("uuid keys ok", true);
      System.out.println("MenuMigrationTest: " + ok + " ok, " + fail + " failed");
      if (fail > 0) {
         System.exit(1);
      }
   }
}
