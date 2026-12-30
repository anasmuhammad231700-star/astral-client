#!/bin/bash
# v1.6.2 static + unit checks for the Astral main menu on 1.21.11 / 26.4 / 1.8.9 (no Minecraft run needed).
# usage: tools/menu/check_menu.sh <java-bin-dir> <classes-1.21.11> <classes-26.4> <classes-1.8.9> [jar-1.21.11 jar-26.4 jar-1.8.9]
# Would have caught the 1.6.x bug: "Vanilla panorama" made wanted() false and opened the vanilla title screen, which has
# no background picker (no way back), and configs saved that way kept the vanilla screen forever.
R=$(cd "$(dirname "$0")/../.." && pwd); JB=$1; shift
CL=("$1" "$2" "$3"); shift 3; JARS=("$@")
V=(1.21.11 26.4 1.8.9); pass=0; fail=0
ok() { pass=$((pass+1)); }; ko() { fail=$((fail+1)); echo "FAIL $*"; }
t() { if eval "$2"; then ok; else ko "$1"; fi; }
for i in 0 1 2; do v=${V[$i]}; S=$R/hud-$v/src/main/java/com/astralclient
  TS=$S/screen/AstralTitleScreen.java; KG=$S/util/MenuKeyGuard.java
  MB=$S/util/MenuBackground.java; [ "$v" = 1.8.9 ] && MB=$S/gui/MenuBackground.java
  W=$(sed -n '/public static boolean wanted()/,/^   }/p' $TS)
  t "$v wanted() ignores the background" '! grep -q bgVanilla <<<"$W" && grep -q "customMainMenu.get()" <<<"$W"'
  P=$(sed -n '/private void pick(int idx)/,/^   }/p' $TS)
  t "$v picking a background never opens the vanilla title screen" '! grep -q "TitleScreen()" <<<"$P"'
  t "$v MenuKeyGuard replaces any title screen (no exact-class check)" '! grep -q "getClass() == TitleScreen.class" $KG && [ $(grep -c "instanceof TitleScreen && com.astralclient.screen.AstralTitleScreen.wanted()" $KG) -ge 2 ]'
  t "$v vanilla panorama drawn inside the Astral menu" 'grep -q "idx != VANILLA || !panorama(" $MB && grep -q "VANILLA = 4" $MB'
  t "$v config migration wired" 'grep -q "MenuMigration.mainMenuAfterLoad" $S/config/AstralConfig.java'
  t "$v title tick fallback still called" 'grep -rq "MenuKeyGuard.tickTitle" $S'
  t "$v setScreen filter still installed" 'grep -rq "MenuKeyGuard.filter" $S/mixin'
  if [ "$v" != 1.8.9 ]; then t "$v Iris completes loading from the Astral menu" 'grep -q "IrisCompat.onAstralTitle()" $TS'; fi
  # unit test against the compiled classes
  T=$(mktemp -d); $JB/javac -nowarn -d $T -cp "${CL[$i]}" $R/tools/menu/MenuMigrationTest.java 2>&1 | grep -v "^Note" ; if $JB/java -cp "$T:${CL[$i]}" MenuMigrationTest > $T/out 2>&1; then ok; else ko "$v MenuMigrationTest"; fi; cat $T/out | tail -1 | sed "s/^/  $v /"; rm -rf $T
  J=${JARS[$i]}
  if [ -n "$J" ]; then
    X=$(mktemp -d); (cd $X && unzip -qo "$J")
    t "$v jar has MenuMigration + UuidKey" '[ -f $X/com/astralclient/config/MenuMigration.class ] && [ -f $X/com/astralclient/network/UuidKey.class ]'
    if [ "$v" = 1.21.11 ]; then t "1.21.11 jar: setScreen hook remapped to intermediary (method_1507)" 'grep -qa method_1507 $X/com/astralclient/mixin/MinecraftMixin.class'; fi
    if [ "$v" = 1.8.9 ]; then t "1.8.9 jar: TitleScreenAccessor registered" 'grep -q TitleScreenAccessor $X/astralclient.mixins.json && [ -f $X/com/astralclient/mixin/TitleScreenAccessor.class ]'; fi
    t "$v jar fabric.mod.json loads on its Minecraft" 'grep -q "\"minecraft\"" $X/fabric.mod.json'
    rm -rf $X
  fi
done
echo "check_menu: $pass ok, $fail failed"; [ $fail = 0 ]
