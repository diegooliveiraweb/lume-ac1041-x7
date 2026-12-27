#Requires -Version 5.1
# Lume AC1041-X7. Windows PowerShell 5.1 / PowerShell 7. Sem elevacao no PC.
[CmdletBinding()]
param(
    [string]$Alvo,
    [ValidateSet('Instalar','Verificar','Restaurar')][string]$Modo='Instalar',
    [string]$Pacote,
    [switch]$ManterDNS,
    [switch]$ManterApps
)
$ErrorActionPreference='Stop'
$ProgressPreference='SilentlyContinue'
$PSNativeCommandUseErrorActionPreference=$false
$release='https://github.com/diegooliveiraweb/lume-ac1041-x7/releases/download/v1.1.0'
$kitHash='ab2d92f400a9d58b5cc20237038d75445ec96d63fa7004e835219d6b1a79f5fb'
$toolsHash='4fe305812db074cea32903a489d061eb4454cbc90a49e8fea677f4b7af764918'
$filesId='me.zhanghai.android.files'
$plusId='com.alphainventor.filemanager'
$filesUrl='https://github.com/zhanghai/MaterialFiles/releases/download/v1.7.5/app-release-universal.apk'
$filesHash='f2e7f028fbddf51d7ee90ace27a1ae4b247511e12514d1def6c9e52435feac40'
$base=Join-Path $env:LOCALAPPDATA 'LumeAC1041'
$runId=[guid]::NewGuid().ToString('N')
$temp=Join-Path $base $runId
$kit=Join-Path $temp 'kit'
$homeApp='br.lume.home/.Main'
$homeQuery='cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME'
$vendorReadOnly="grep -q ' /vendor ext4 ro,' /proc/mounts"
$overlays=[ordered]@{
    KsdSettingsPtBR='settings'; DevPtBR='developer'; FactoryPtBR='factory'
    PowerPtBR='power'; BluetoothPtBR='bluetooth'
}
$apps=[ordered]@{
    'br.lume.projetor'='Lume-Projetor-AC1041-X7.apk'
    'br.lume.home'='Lume-Home.apk'
    'com.codex.projectordns'='ConfigurarDNS-AC1041-X7.apk'
}
$pausePackages=@('cn.zeasn.projector.public.vstoresubclient.kystar',
    'com.ecloud.eshare.server','com.hisilicon.explorer','com.spocky.projengmenu','com.zeasn.whale.saas')
$settings=[ordered]@{
    'system system_locales'='pt-BR'
    'system screen_off_timeout'='300000'
    'system pointer_speed'='0'
    'system haptic_feedback_enabled'='1'
    'system sound_effects_enabled'='1'
    'secure screensaver_enabled'='0'
    'secure screensaver_activate_on_dock'='0'
    'secure screensaver_activate_on_sleep'='0'
    'secure sleep_timeout'='-1'
    'secure long_press_timeout'='400'
    'secure show_ime_with_hard_keyboard'='1'
    'global animator_duration_scale'='0.5'
    'global transition_animation_scale'='0.5'
    'global window_animation_scale'='0.5'
    'global auto_time'='1'
    'global auto_time_zone'='1'
    'global wifi_sleep_policy'='2'
    'global stay_on_while_plugged_in'='1'
    'global hdmi_control_enabled'='1'
    'global hdmi_control_auto_device_off_enabled'='1'
    'global hdmi_control_auto_wakeup_enabled'='1'
    'global hdmi_system_audio_control_enabled'='0'
}
$dnsHost='dns.adguard-dns.com'
$targetHashes=@{
    '/system/app/KsdSettings/KsdSettings.apk'='ce0d887a06659779b8d9819cb022190485cca88378eabc20bb5c925501741ac9'
    '/system/priv-app/FactoryTest/FactoryTest.apk'='477652e41435cbca02689fda563f8c66abfbc26c763487c134d5aac28fc816fb'
}

function Get-CheckedFile($Url,$Path,$Hash) {
    if (!(Test-Path -LiteralPath $Path -PathType Leaf)) {
        Write-Host "Baixando $Url"
        Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile $Path -TimeoutSec 180
    }
    if ((Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash -ne $Hash) {
        throw "SHA-256 diferente do publicado. Confira o arquivo $Path."
    }
}
function Get-BridgePath {
    $local=Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
    if (Test-Path -LiteralPath $local) {return $local}
    $found=Get-Command adb.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($found -and (Split-Path $found.Source) -ne (Get-Location).Path) {return $found.Source}
    $tools=Join-Path $base 'platform-tools-37.0.0.zip'
    Get-CheckedFile 'https://dl.google.com/android/repository/platform-tools_r37.0.0-win.zip' $tools $toolsHash
    [IO.Compression.ZipFile]::ExtractToDirectory($tools,"$temp\google")
    return "$temp\google\platform-tools\adb.exe"
}
function Invoke-Bridge([string[]]$Params,[switch]$Tolerate) {
    $ErrorActionPreference='Continue'
    $output=& $adb @Params 2>&1
    $status=$LASTEXITCODE
    $ErrorActionPreference='Stop'
    $result=($output -join [Environment]::NewLine).Trim()
    if ($status -ne 0 -and !$Tolerate) {throw "ADB ($status): $result"}
    return $result
}
function Invoke-Device([string]$Command,[switch]$Tolerate) {
    Invoke-Bridge @('-s',$device,'shell',$Command) -Tolerate:$Tolerate
}
function Find-Projector {
    $devices=Invoke-Bridge @('devices','-l')
    $connected=@($devices -split '\r?\n' | ForEach-Object {
        if ($_ -match '^([a-z0-9._:-]+)\s+device\s+.*model:AC1041[_-]X7(\s|$)') {$Matches[1]}
    })
    $id=$Alvo
    if (!$id -and $connected.Count -eq 1) {return $connected[0]}
    if (!$id) {
        if ($connected.Count -gt 1) {Write-Host "Projetores conectados: $($connected -join ', ')"}
        $id=(Read-Host 'Informe o IP local do projetor com depuracao ADB ativa, ou o serial USB').Trim()
    }
    if ($id -match '^(\d{1,3}(?:\.\d{1,3}){3})(?::([0-9]{1,5}))?$') {
        $addr=$Matches[1]
        $port=if($Matches[2]){[int]$Matches[2]}else{5555}
        if ($addr -notmatch '^(10\.|192\.168\.|172\.(1[6-9]|2[0-9]|3[01])\.)' -or
            $port -lt 1 -or $port -gt 65535 -or ([ipaddress]$addr).ToString() -ne $addr) {
            throw 'Use um IPv4 privado da rede local.'
        }
        $id=$addr+':'+$port
        if ($id -notin $connected) {Write-Host (Invoke-Bridge @('connect',$id))}
    } elseif ($id -notmatch '^[A-Za-z0-9][A-Za-z0-9._-]{1,80}$') {throw 'Alvo invalido.'}
    Write-Host 'Se solicitado, autorize este PC no projetor.'
    for ($i=0;$i -lt 30;$i++) {
        if ((Invoke-Bridge @('-s',$id,'get-state') -Tolerate) -eq 'device') {return $id}
        Start-Sleep -Seconds 2
    }
    throw 'Sem resposta. Confirme o endereco, a depuracao e a autorizacao ADB no projetor.'
}
function Get-DeviceHash($Path) {
    $line=Invoke-Device "sha256sum $Path"
    if ($line -notmatch '^([a-f0-9]{64})\s') {throw "Falha ao ler $Path"}
    return $Matches[1]
}
function Get-DeviceHome {
    $activity=((Invoke-Device $homeQuery) -split '\r?\n')[-1].Trim()
    if ($activity -notmatch '^[a-z][a-z0-9._]*/[a-z0-9._$]+$') {throw 'HOME atual nao identificado.'}
    return $activity
}
function Get-OverlayFile($Name) {
    if ($Name -eq 'KsdSettingsPtBR') {return 'KsdSettingsPtBROverlay.apk'}
    return "$Name.apk"
}
function Test-Projector {
    $expected=[ordered]@{
        'ro.product.model'='AC1041-X7'; 'ro.product.device'='Hi3751V350'
        'ro.product.cpu.abi'='armeabi-v7a'; 'ro.build.version.sdk'='28'
        'ro.build.display.id'='KSD.FJ350.ZX.PT.240509'
        'sys.boot_completed'='1'
    }
    $actual=(Invoke-Device (($expected.Keys | ForEach-Object {"getprop $_"}) -join '; ')) -split '\r?\n'
    $i=0
    foreach ($key in $expected.Keys) {
        if ($actual[$i] -cne $expected[$key]) {throw "Incompativel ou ainda iniciando: $key. Esperado $($expected[$key])."}
        $i++
    }
    if ((Invoke-Device 'id -u') -ne '0') {throw 'Este pacote exige firmware com ADB root de fabrica. Nenhuma alteracao feita.'}
    if ((Invoke-Device 'am get-current-user') -ne '0') {throw 'Somente o perfil principal (0) e suportado.'}
    if ((Invoke-Device 'pm path com.kystar.projector.settings') -ne 'package:/system/app/KsdSettings/KsdSettings.apk' -or
        (Invoke-Device 'pm path com.kystar.projector.test.facteory') -ne 'package:/system/priv-app/FactoryTest/FactoryTest.apk') {
        throw 'Os pacotes de destino nao sao os do modelo testado.'
    }
    foreach ($file in $targetHashes.Keys) {
        if ((Get-DeviceHash $file) -ne $targetHashes[$file]) {throw "Versao de $file diferente da testada."}
    }
    $inputs=Invoke-Device 'cat /sys/class/input/event*/device/name'
    if ($inputs -notmatch 'Hi mouse' -or $inputs -notmatch 'Hi keyboard') {throw 'Entradas Hi mouse e Hi keyboard ausentes.'}
    $null=Invoke-Device "$vendorReadOnly && test -d /vendor/overlay && command -v restorecon && command -v cmp"
    foreach ($partition in @('/vendor','/data')) {
        $df=(Invoke-Device "df -k $partition | tail -1") -split '\s+'
        $required=if ($partition -eq '/data'){65536}else{2048}
        if ($df.Count -lt 6 -or [long]$df[3] -lt $required) {throw "Espaco insuficiente em $partition."}
    }
    Write-Host 'Compativel: AC1041-X7, Android 9, KSD.FJ350.ZX.PT.240509.'
}

function Get-Profile {
    $state=[ordered]@{}
    foreach ($k in $settings.Keys) {
        $v=Invoke-Device "settings get $k"
        if ($v -notmatch '^(null|-?[0-9]+(\.[0-9]+)?|[a-zA-Z]{2,3}(-[A-Za-z0-9]+)*(,[A-Za-z0-9-]+)*)$') {throw "Valor inesperado em $k."}
        $state[$k]=$v
    }
    return $state
}
function Get-InstalledHash($Id) {
    $path=Invoke-Device "pm path $Id" -Tolerate
    if (!$path) {return ''}
    if ($path -notmatch '^package:(/[a-z0-9/_.=+~-]+\.apk)$') {throw "APK inesperado para $Id. Nenhum APK sera removido."}
    return Get-DeviceHash $Matches[1]
}
function Get-LocalHash($File) {
    return (Get-FileHash -LiteralPath (Join-Path $kit $File)).Hash
}
function Get-MissingOverlays {
    foreach ($name in $overlays.Keys) {
        $file=Get-OverlayFile $name
        $dir="/vendor/overlay/$name"
        $state=Invoke-Device "if test -e $dir; then sha256sum $dir/$file; else echo ausente; fi"
        if ($state -eq 'ausente') {$name}
        elseif (($state -split '\s+')[0] -ne (Get-LocalHash $file)) {
            throw "Outra versao em $dir. O instalador nao sobrescreve traducoes desconhecidas."
        }
    }
}
function Set-Overlays([string[]]$Names,[string]$Action) {
    if (!$Names.Count) {return}
    $remote="/data/local/tmp/lume-$runId"
    $null=Invoke-Device "mkdir -m 700 $remote"
    $items=@('overlays.sh')+@($Names | ForEach-Object { Get-OverlayFile $_ })
    try {
        foreach ($file in $items) {
            $null=Invoke-Bridge @('-s',$device,'push',"$kit\$file","$remote/$file")
            if ((Get-DeviceHash "$remote/$file") -ne (Get-LocalHash $file)) {throw "Falha de copia: $file"}
        }
        Write-Host "Traducoes ($Action): $($Names -join ', ')"
        $null=Invoke-Device "sh $remote/overlays.sh $Action $($Names -join ' ')"
        $null=Invoke-Device $vendorReadOnly
    } finally {
        $paths=($items | ForEach-Object {"$remote/$_"}) -join ' '
        $null=Invoke-Device "rm -f $paths; rmdir $remote" -Tolerate
    }
}
function Set-Profile($Values) {
    foreach ($k in $settings.Keys) {
        $v=[string]$Values[$k]
        if ($v -eq $current[$k]) {continue}
        if ($v -notmatch '^(null|-?[0-9]+(\.[0-9]+)?|[a-zA-Z]{2,3}(-[A-Za-z0-9]+)*(,[A-Za-z0-9-]+)*)$') {throw "Backup invalido: $k"}
        if ($v -eq 'null') {$null=Invoke-Device "settings delete $k"}
        else {$null=Invoke-Device "settings put $k $v"}
        if ((Invoke-Device "settings get $k") -ne $v) {throw "Falha ao aplicar $k."}
    }
}
function Set-Launcher($Component) {
    if ($Component -notmatch '^[a-z][a-z0-9._]*/[a-z0-9._$]+$' -or $Component -like 'android/*') {
        throw 'Nao foi possivel identificar o launcher anterior. Mantenha o Lume instalado.'
    }
    $answer=Invoke-Device "cmd package set-home-activity --user 0 $Component"
    if ($answer -notmatch 'Success' -or (Get-DeviceHome) -ne $Component) {throw "Falha ao definir $Component"}
    $null=Invoke-Device 'input keyevent 3'
}
function Test-Home {
    for ($try=0;$try -lt 12;$try++) {
        $fg=Invoke-Device 'dumpsys window | grep mCurrentFocus' -Tolerate
        if ($fg -match 'br\.lume\.home/br\.lume\.home\.Main') {return $true}
        Start-Sleep -Seconds 1
    }
    return $false
}
function Restart-Projector {
    Write-Host 'Reiniciando e aguardando o mesmo projetor. Nao desligue a energia.'
    $null=Invoke-Bridge @('-s',$device,'reboot')
    Start-Sleep -Seconds 20
    $limit=(Get-Date).AddSeconds(180)
    do {
        if ($device -match '^\d+\.\d+\.\d+\.\d+:') {$null=Invoke-Bridge @('connect',$device) -Tolerate}
        if ((Invoke-Device 'getprop sys.boot_completed' -Tolerate) -eq '1') {
            if ((Invoke-Device 'getprop ro.serialno') -cne $serial) {throw 'Outro aparelho respondeu. Interrompido.'}
            Start-Sleep -Seconds 4
            return
        }
        Start-Sleep -Seconds 4
    } while ((Get-Date) -lt $limit)
    throw 'Nao consegui reconectar. Confira o IP e execute novamente o mesmo comando.'
}
function Test-NeedsFileManager {
    # List package IDs instead of assuming that Play Store apps have a single APK.
    $packages=(Invoke-Device 'pm list packages --user 0') -split '\r?\n'
    if ("package:$plusId" -in $packages) {
        Write-Host 'Arquivos + ja instalado. Preservando sem instalar outro gerenciador.'
        if ($plusId -notin $enabled) {Write-Warning 'Arquivos + esta desativado no Android.'}
        return $false
    }
    if ("package:$filesId" -in $packages) {
        Write-Host 'Material Files ja instalado. Mantendo a versao existente.'
        if ($filesId -notin $enabled) {Write-Warning 'Material Files esta desativado no Android.'}
        return $false
    }
    Write-Host 'Gerenciador de arquivos: instalar Material Files 1.7.5.'
    return $true
}
function Install-FileManager {
    # Download only from the upstream release. Do not replace an existing app or grant permissions.
    $path=Join-Path $temp 'MaterialFiles-1.7.5.apk'
    Get-CheckedFile $filesUrl $path $filesHash
    $answer=Invoke-Bridge @('-s',$device,'install','-R',$path)
    if ($answer -notmatch 'Success' -or (Get-InstalledHash $filesId) -ne $filesHash) {
        throw 'Nao foi possivel validar o Material Files instalado.'
    }
    Write-Host 'Material Files instalado e verificado. Autorize o acesso aos arquivos no primeiro uso.'
}
function Install-Applications {
    foreach ($id in $apps.Keys) {
        $file=$apps[$id]
        if ($installed[$id] -eq (Get-LocalHash $file)) {continue}
        Write-Host "Instalando $file..."
        $result=Invoke-Bridge @('-s',$device,'install','-r',"$kit\$file")
        if ($result -notmatch 'Success' -or (Get-InstalledHash $id) -ne (Get-LocalHash $file)) {
            throw "Nao foi possivel confirmar $id. Nao desinstale a versao anterior automaticamente."
        }
    }
    if (!$dnsGranted) {
        $null=Invoke-Device 'pm grant com.codex.projectordns android.permission.WRITE_SECURE_SETTINGS'
        if (!(Test-DnsGrant)) {throw 'Nao foi possivel autorizar Configurar DNS.'}
    }
}
function Test-DnsGrant {
    return (Invoke-Device 'dumpsys package com.codex.projectordns | grep WRITE_SECURE_SETTINGS' -Tolerate) -match 'WRITE_SECURE_SETTINGS: granted=true'
}
function Test-Translations {
    $list=(Invoke-Device 'cmd overlay list') -split '\r?\n'
    $off=@($overlays.Values | Where-Object {"[x] com.codex.kystar.$_.ptbr" -notin $list})
    if ($off.Count) {Write-Host "Traducoes inativas: $($off -join ', ')"; return $false}
    return $true
}
function Get-EnabledPackages {
    (Invoke-Device 'pm list packages -e') -split '\r?\n' | ForEach-Object {$_ -replace '^package:',''}
}
function Set-OriginalHome($Previous) {
    if ($Previous -like 'android/*') {
        $choice=((Invoke-Device 'cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME -p com.zeasn.whale.saas') -split '\r?\n')[-1]
        if ($choice -notlike 'com.zeasn.whale.saas/*') {throw 'Escolha o launcher padrao no Android.'}
        $Previous=$choice
    }
    Set-Launcher $Previous
}
function Restore-Profile {
    if (!(Test-Path -LiteralPath $backup)) {throw "Backup nao encontrado neste PC: $backup"}
    $prior=Get-Content -Raw -LiteralPath $backup -Encoding UTF8 | ConvertFrom-Json
    if ($prior.unit -ne $unit -or $prior.version -ne 1) {throw 'Backup incompativel.'}
    foreach ($p in $pausePackages) {
        if ($p -in $prior.enabled -and $p -notin $enabled) {
            $null=Invoke-Device "pm enable --user 0 $p"
        }
    }
    if ((Get-DeviceHome) -eq $homeApp -and $prior.home -ne $homeApp) {Set-OriginalHome $prior.home}
    $old=@{}
    foreach ($k in $settings.Keys) {$old[$k]=$prior.settings.$k}
    Set-Profile $old
    if ($prior.dnsChange -and $dns -eq $dnsHost -and !$ManterDNS) {
        if ($prior.dnsMode -notin @('off','opportunistic','null','hostname')) {throw 'Estado DNS inesperado.'}
        if ($prior.dnsMode -eq 'null') {$null=Invoke-Device 'settings delete global private_dns_mode'}
        else {$null=Invoke-Device "settings put global private_dns_mode $($prior.dnsMode)"}
        if ($prior.dnsEmpty) {$null=Invoke-Device 'settings delete global private_dns_specifier'}
    }
    $remove=@($overlays.Keys | Where-Object {$_ -in $prior.absent -and $_ -notin $missing})
    Set-Overlays $remove 'restaurar'
    if ($prior.locale -notmatch '^[a-zA-Z0-9-]{2,40}$') {throw 'Localidade inesperada.'}
    if ($locale -ne $prior.locale) {$null=Invoke-Device "setprop persist.sys.locale $($prior.locale)"}
    if ($remove.Count -or $locale -ne $prior.locale) {Restart-Projector}
    $null=Invoke-Device $vendorReadOnly
    Write-Host 'Perfil anterior reaplicado. Os aplicativos e seus dados foram mantidos.'
}

$previousTLS=[Net.ServicePointManager]::SecurityProtocol
try {
    [Net.ServicePointManager]::SecurityProtocol=$previousTLS -bor [Net.SecurityProtocolType]::Tls12
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    New-Item -ItemType Directory -Path $temp -Force | Out-Null
    Write-Host "Lume para AC1041-X7 | v1.1.0 | $Modo"
    $adb=Get-BridgePath
    $device=Find-Projector
    Test-Projector
    $serial=Invoke-Device 'getprop ro.serialno'
    if ($serial -notmatch '^[a-z0-9._-]{4,80}$' -or $serial -eq 'unknown') {throw 'Identificador do aparelho indisponivel.'}
    $hasher=[Security.Cryptography.SHA256]::Create()
    $unit=[BitConverter]::ToString($hasher.ComputeHash([Text.Encoding]::UTF8.GetBytes($serial))).Replace('-','')
    $hasher.Dispose()
    $backup=Join-Path $base ("perfil-"+$unit.Substring(0,16)+".json")
    if (!$Pacote) {
        $Pacote="$base\Lume-AC1041-X7-1.1.0.zip"
        if (Test-Path -LiteralPath $Pacote) {
            if ((Get-FileHash -LiteralPath $Pacote).Hash -ne $kitHash) {$Pacote="$temp\download.zip"}
        }
        Get-CheckedFile "$release/Lume-AC1041-X7-1.1.0.zip" $Pacote $kitHash
    }
    $Pacote=(Resolve-Path -LiteralPath $Pacote).Path
    if ((Get-FileHash -LiteralPath $Pacote).Hash -ne $kitHash) {throw 'Pacote invalido. Confira o SHA-256.'}
    [IO.Compression.ZipFile]::ExtractToDirectory($Pacote,$kit)
    $missing=@(Get-MissingOverlays)
    $installed=@{}
    foreach ($id in $apps.Keys) {
        $installed[$id]=Get-InstalledHash $id
        $status=if ($installed[$id] -eq (Get-LocalHash $apps[$id])) {'OK'}else{'instalar ou atualizar'}
        Write-Host "$id - $status"
    }
    $dnsGranted=Test-DnsGrant
    $current=Get-Profile
    $enabled=@(Get-EnabledPackages)
    $needsFiles=$Modo -ne 'Restaurar' -and (Test-NeedsFileManager)
    $launcher=Get-DeviceHome
    $locale=Invoke-Device 'getprop persist.sys.locale'
    if ($locale -notmatch '^[a-zA-Z0-9-]{2,40}$') {throw 'Idioma inesperado. Defina um idioma em Configuracoes e tente de novo.'}
    $dns=Invoke-Device 'settings get global private_dns_specifier'
    $dnsMode=Invoke-Device 'settings get global private_dns_mode'
    $dnsChange= !$ManterDNS -and $dns -in @('null','',$dnsHost) -and $dnsMode -in @('off','opportunistic','null','hostname') -and
        ($dns -ne $dnsHost -or $dnsMode -ne 'hostname')
    $pause=@($pausePackages | Where-Object {$_ -in $enabled -and !$ManterApps})
    $diff=@($settings.Keys | Where-Object {$settings[$_] -ne $current[$_]})
    $active=Test-Translations
    Write-Host "HOME: $launcher | Traducoes presentes: $(5-$missing.Count)/5 | Ajustes pendentes: $($diff.Count)"
    if ($pause.Count) {Write-Host "Desativar para o perfil 0: $($pause -join ', ')"}
    if ($dnsChange) {Write-Host "DNS privado do projetor: configurar $dnsHost"} else {Write-Host 'DNS atual preservado.'}
    if ($Modo -eq 'Verificar') {
        Write-Host 'Verificacao concluida. Nenhuma alteracao no projetor.'
        return
    }
    if ($Modo -eq 'Restaurar') {Restore-Profile; return}
    if (!(Test-Path -LiteralPath $backup)) {
        $snapshot=[ordered]@{
            version=1; unit=$unit; home=$launcher; settings=$current; locale=$locale
            enabled=@($pause); absent=$missing; dnsChange=$dnsChange; dnsMode=$dnsMode
            dnsEmpty=($dns -in @('null',''))
        }
        $snapshot | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath "$temp\perfil.json" -Encoding UTF8
        [IO.File]::Copy("$temp\perfil.json",$backup,$false)
    }
    $saved=Get-Content -LiteralPath $backup -Raw -Encoding UTF8 | ConvertFrom-Json
    if ($saved.unit -ne $unit -or $saved.version -ne 1) {throw 'Backup inconsistente.'}
    Write-Host "Perfil original salvo localmente em $backup"
    if ($needsFiles) {Install-FileManager}
    Install-Applications
    Set-Overlays $missing 'instalar'
    if (@(Get-MissingOverlays).Count) {throw 'Falha na verificacao das traducoes.'}
    Set-Profile $settings
    if ($locale -cne 'pt-BR') {$null=Invoke-Device 'setprop persist.sys.locale pt-BR'}
    if ($dnsChange) {
        $null=Invoke-Device "settings put global private_dns_specifier $dnsHost"
        $null=Invoke-Device 'settings put global private_dns_mode hostname'
    }
    $needBoot=($missing.Count -gt 0 -or $locale -cne 'pt-BR' -or !$active)
    if ($launcher -ne $homeApp -or $installed['br.lume.home'] -ne (Get-LocalHash $apps['br.lume.home']) -or $pause.Count) {
        Set-Launcher $homeApp
        if (!(Test-Home)) {
            if ($launcher -ne $homeApp) {Set-OriginalHome $launcher}
            throw 'O Lume Home nao ficou em primeiro plano. Os outros launchers foram preservados.'
        }
    }
    if ($needBoot) {Restart-Projector}
    if ((Get-DeviceHome) -ne $homeApp) {Set-Launcher $homeApp}
    if ($needBoot -or $pause.Count) {
        if (!(Test-Home)) {
            $null=Invoke-Device 'input keyevent 3'
            if (!(Test-Home)) {throw 'HOME nao confirmado. Os demais launchers foram preservados.'}
        }
    }
    if (!(Test-Translations) -or (Invoke-Device 'getprop persist.sys.locale') -cne 'pt-BR') {
        throw 'Traducoes ou idioma ainda inativos. Confira a versao e o idioma do Android.'
    }
    foreach ($p in $pause) {
        $null=Invoke-Device "pm disable-user --user 0 $p"
        if ((Get-DeviceHome) -ne $homeApp) {Set-Launcher $homeApp}
    }
    if (!(Invoke-Device 'pidof br.lume.projetor' -Tolerate)) {
        $null=Invoke-Device 'am start -W -n br.lume.projetor/.Main'
        Start-Sleep -Seconds 2
        $null=Invoke-Device 'input keyevent 3'
    }
    $null=Invoke-Device $vendorReadOnly
    if ((Get-DeviceHome) -ne $homeApp -or !(Invoke-Device 'pidof br.lume.projetor' -Tolerate)) {throw 'Falha ao validar HOME ou receptor.'}
    $after=Get-Profile
    $pending=@($settings.Keys | Where-Object {$settings[$_] -ne $after[$_]})
    if ($pending.Count) {throw "Ajustes nao confirmados: $($pending -join ', ')"}
    $stillEnabled=@(Get-EnabledPackages | Where-Object {$_ -in $pause})
    if ($stillEnabled.Count) {throw "Ainda ativos: $($stillEnabled -join ', ')"}
    Write-Host 'Concluido. Lume Home padrao, receptor em execucao e cinco traducoes ativas.' -ForegroundColor Green
    Write-Host 'No projetor, abra Controle Wi-Fi para parear o celular pelo QR Code ou PIN.'
    Write-Host "APK para o celular dentro de $Pacote"
} finally {
    [Net.ServicePointManager]::SecurityProtocol=$previousTLS
    $expectedPath=[IO.Path]::GetFullPath((Join-Path $base $runId))
    if ((Test-Path -LiteralPath $temp) -and (Resolve-Path -LiteralPath $temp).Path -eq $expectedPath -and
        (Split-Path $expectedPath -Parent) -eq $base -and $runId -match '^[a-f0-9]{32}$') {
        Remove-Item -LiteralPath $expectedPath -Recurse -Force -ErrorAction SilentlyContinue
    }
}
