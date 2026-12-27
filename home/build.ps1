$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
$sdk=if($env:ANDROID_HOME){$env:ANDROID_HOME}else{"$env:LOCALAPPDATA\Android\Sdk"}
$bt="$sdk\build-tools\35.0.0"
$jar="$sdk\platforms\android-34\android.jar"
if(Test-Path "C:\Program Files\Android\Android Studio\jbr"){$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"}
$env:Path="$env:JAVA_HOME\bin;$env:Path"
function Assert-Build {if($LASTEXITCODE){throw 'Falha na compilação'}}
New-Item -ItemType Directory -Force build/classes,build/dex | Out-Null
& "$bt/aapt.exe" package -f -m -J build -M AndroidManifest.xml -S res -A assets -I $jar -F build/unsigned.apk
Assert-Build
javac -encoding UTF-8 --release 8 -cp $jar -d build/classes (Get-ChildItem src/*.java).FullName build/br/lume/home/R.java
Assert-Build
jar cf build/code.jar -C build/classes .
Assert-Build
& "$bt/d8.bat" --lib $jar --min-api 28 --output build/dex build/code.jar
Assert-Build
Push-Location build/dex
try{& "$bt/aapt.exe" add ../unsigned.apk classes.dex; Assert-Build}finally{Pop-Location}
& "$bt/zipalign.exe" -f 4 build/unsigned.apk build/aligned.apk
Assert-Build
$key="$HOME/.android/lume-home.jks"
if(!(Test-Path $key)){
 New-Item -ItemType Directory -Force "$HOME/.android" | Out-Null
 keytool -genkeypair -keystore $key -storetype PKCS12 -alias lumehome -keyalg RSA -validity 9000 -dname "CN=Lume Home Local"
 Assert-Build
}
& "$bt/apksigner.bat" sign --ks $key --out Lume-Home.apk build/aligned.apk
Assert-Build
& "$bt/apksigner.bat" verify Lume-Home.apk
Assert-Build

} finally { Pop-Location }
