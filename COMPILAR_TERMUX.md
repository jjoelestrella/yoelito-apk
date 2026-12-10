# Compilar desde Termux (en el móvil)

## Vía A — GitHub Actions (recomendada, sin SDK local)
Compilas en la nube de GitHub, gratis. Desde Termux:

```sh
pkg install git gh -y
cd ~/yoelito-apk
git init -b main
git add .
git commit -m "yoelito"
gh auth login        # sigue los pasos (navegador o token)
gh repo create yoelito-apk --public --source=. --push
```

Eso dispara la compilación sola (ver en la app GitHub → Actions,
tarda ~5 min). Para bajar el APK al móvil:

```sh
gh run download -n yoelito-apk
ls *.apk   # → app-debug.apk, instálalo
```

Cada `git push` futuro genera un APK nuevo automáticamente.

## Vía B — Todo dentro de Termux (puede fallar por arquitectura)
El SDK de Google trae `aapt2` compilado para PC (x86_64); en un móvil
ARM suele dar `exec format error`. Si te pasa, usa la Vía A.

```sh
pkg install openjdk-17 gradle unzip wget -y
mkdir -p ~/sdk/cmdline-tools && cd ~/sdk
wget https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip commandlinetools-linux-11076708_latest.zip -d cmdline-tools
mv cmdline-tools/cmdline-tools cmdline-tools/latest
export ANDROID_HOME=~/sdk
export PATH=$PATH:~/sdk/cmdline-tools/latest/bin:~/sdk/platform-tools
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
cd ~/yoelito-apk
gradle assembleDebug
# APK en: app/build/outputs/apk/debug/app-debug.apk
```
