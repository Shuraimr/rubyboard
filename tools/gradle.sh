#!/usr/bin/env bash
# One Gradle build at a time, inside a 3 GB memory cage, lowest CPU/IO priority (machine has 7.7 GB RAM).
# Why flock: several agents may want to compile; the lock queues them so only one build runs.
# Aynı anda tek Gradle derlemesi, 3 GB bellek kafesinde, en düşük CPU/GÇ önceliğiyle (makine 7,7 GB RAM).
# Neden flock: birden çok ajan derlemek isteyebilir; kilit onları sıraya koyar, yalnız bir derleme çalışır.
# Usage / Kullanım: tools/gradle.sh :core:model:compileKotlin
cd "$(dirname "$0")/.." || exit 1
# Other RUBY projects (launcher) build on this machine too: wait until no Gradle build of any project runs.
# Bu makinede başka RUBY projeleri (launcher) de derlenir: hiçbir projenin Gradle derlemesi kalmayana kadar bekle.
exec flock /tmp/rubyboard-gradle.lock bash -c '
  while pgrep -f '[G]radleWrapperMain' >/dev/null; do sleep 10; done
  exec "$@"' _ \
  systemd-run --user --scope --quiet -p MemoryMax=3G \
  nice -n 19 ionice -c3 nix develop -c ./gradlew --console=plain "$@"
