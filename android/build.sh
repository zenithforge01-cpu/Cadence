#!/usr/bin/env bash
# Builds and signs the Android app. See README.md in this folder.
set -euo pipefail
cd "$(dirname "$0")"
: "${KEYSTORE:?Set KEYSTORE to your signing key file}" "${KEYSTORE_PASS:?Set KEYSTORE_PASS to its password}"
export KEYSTORE_PASS
VERSION_CODE=4 VERSION_NAME=1.3
B=build; C=.cache; rm -rf $B; mkdir -p $B/{classes,gen,assets,res/values} $C
get(){ # file, address, sha256: download once and refuse anything unexpected
  [ -f "$C/$1" ] || curl -fsSL -o "$C/$1" "$2"
  echo "$3  $C/$1" | sha256sum -c --quiet; }
get platform.jar https://repo1.maven.org/maven2/org/robolectric/android-all/14-robolectric-10818077/android-all-14-robolectric-10818077.jar 6be2218c6a53fe3c57bc22ebdc723edcb7270a8a6f187545708aa5c0ed813977
get supabase.tgz https://registry.npmjs.org/@supabase/supabase-js/-/supabase-js-2.45.4.tgz 9f0b0d230f9c66cfa75f22d2828b9c6f0207612cf30843b6e5c91983b2b7321e
get archivo.woff2 https://fonts.gstatic.com/s/archivo/v25/k3kPo8UDI-1M0wlSV9XAw6lQkqWY8Q82sLydOxI.woff2 8f704806dbedeaaeca334b11ec348bc3ac3a439d6431544b3afb54f534ee4967
tar xzf $C/supabase.tgz -C $B package/dist/umd/supabase.js
python3 build-web.py .. $B/assets/web $B/res/values $B/package/dist/umd/supabase.js $C/archivo.woff2
aapt2 compile --dir res -o $B/res.zip; aapt2 compile --dir $B/res -o $B/gen.zip
aapt2 link -o $B/base.apk -I $C/platform.jar --manifest AndroidManifest.xml -A $B/assets --java $B/gen \
  --min-sdk-version 27 --target-sdk-version 34 --version-code $VERSION_CODE --version-name $VERSION_NAME $B/res.zip $B/gen.zip
javac -nowarn -Xlint:-options -encoding UTF-8 --release 8 -cp $C/platform.jar -d $B/classes $(find java $B/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=27 --output=$B/classes.dex $B/classes
(cd $B && zip -q -X base.apk classes.dex)
zipalign -f -p 4 $B/base.apk $B/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASS --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
  --out $B/cadence-$VERSION_NAME.apk $B/aligned.apk
apksigner verify --verbose $B/cadence-$VERSION_NAME.apk | head -4
sha256sum $B/cadence-$VERSION_NAME.apk
