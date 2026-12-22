#!/usr/bin/env bash
# Démarre un vrai serveur dédié avec le mod (monde One Block), attend « Done », puis l'arrête.
# Échoue si le serveur ne démarre pas, ou si une erreur de mixin / exception du mod apparaît.
set -u
mkdir -p run
echo "eula=true" > run/eula.txt
printf 'level-type=cobblemonskyblock\\:one_block\nonline-mode=false\nspawn-protection=0\n' > run/server.properties
rm -rf run/world run/logs
./gradlew runServer --args="--nogui" > server-smoke.log 2>&1 &
PID=$!
for i in $(seq 1 120); do
  if grep -q "Done (" server-smoke.log 2>/dev/null; then break; fi
  if ! kill -0 $PID 2>/dev/null; then break; fi
  sleep 3
done
sleep 15  # quelques secondes de ticks (temple, apparitions…)
pkill -f "net.fabricmc.devlaunchinjector" 2>/dev/null; pkill -f "KnotServer" 2>/dev/null; kill $PID 2>/dev/null
sleep 3
status=0
grep -q "Done (" server-smoke.log || { echo "ÉCHEC : le serveur n'a pas atteint Done"; status=1; }
grep -q "Bloc de départ posé" server-smoke.log || { echo "ÉCHEC : bloc de départ non posé (monde One Block non créé ?)"; status=1; }
if grep -nE "Mixin apply.*failed|InvalidInjectionException|MixinTransformerError|NoClassDefFoundError|cobblemonskyblock.*(Exception|ERROR)" server-smoke.log; then
  echo "ÉCHEC : erreur du mod ou de mixin"; status=1
fi
tail -n 30 server-smoke.log
exit $status
