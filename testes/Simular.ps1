param([Parameter(Mandatory)][string]$Pacote)
# Simulacao local, sem iniciar o ADB.
$ErrorActionPreference='Stop'
$source=Get-Content "$PSScriptRoot\..\Instalar.ps1" -Raw
$sandbox=Join-Path ([IO.Path]::GetTempPath()) ('lume-tests-'+[guid]::NewGuid().ToString('N'))
$source=$source.Replace('$env:LOCALAPPDATA','$sandbox')
$start=$source.IndexOf('function Get-BridgePath')
$end=$source.IndexOf('function Invoke-Device')
if ($start -lt 0 -or $end -le $start) {throw 'Revisar simulacao'}
$spec=Get-Content "$PSScriptRoot\Simulador.txt" -Raw
$test=[scriptblock]::Create($source.Substring(0,$start)+$spec+[Environment]::NewLine+$source.Substring($end))
$original='com.zeasn.whale.saas/cn.zeasn.whalelib.MainActivity'
$mock=@{model='outro';home=$original;locale='pt-PT';files=@{};prefs=@{};boots=0;granted=$false;overlays=$false;enabled=@('com.zeasn.whale.saas','com.ecloud.eshare.server')}
try {
    & $test -Pacote $Pacote
    throw 'Modelo diferente foi aceito'
} catch {if ($_.Exception.Message -notmatch 'Incompativel') {throw}}
$mock.model='AC1041-X7'
$mock.downloads=0
& $test -Modo Verificar -Pacote $Pacote
if($mock.files.Count -or $mock.prefs.Count -or $mock.boots -or $mock.downloads) {throw 'Verificar escreveu dados'}
& $test -Pacote $Pacote
if (!$mock.material -or $mock.downloads -ne 1) {throw 'Faltou instalar o Material Files'}
if(!$mock.overlays -or !$mock.granted -or $mock.enabled.Count -or $mock.home -ne 'br.lume.home/.Main' -or $mock.files.Count -ne 3 -or $mock.locale -ne 'pt-BR') {throw 'Perfil incompleto'}
& $test -Pacote $Pacote
if($mock.boots -ne 1 -or $mock.downloads -ne 1) {throw 'Reiniciou ou baixou novamente sem necessidade'}
$mock.material=$false
$mock.plus=$true
& $test -Pacote $Pacote
if ($mock.downloads -ne 1 -or $mock.material) {throw 'Arquivos + deveria ter prioridade'}
$mock.plus=$false
& $test -Modo Restaurar -Pacote $Pacote
if ($mock.downloads -ne 1) {throw 'Restaurar tentou instalar o gerenciador'}
if($mock.boots -ne 2 -or $mock.overlays -or $mock.home -ne $original -or $mock.prefs.Count -or $mock.enabled.Count -ne 2 -or $mock.locale -ne 'pt-PT') {throw 'Falha ao restaurar'}
Write-Host 'OK: modelo, verificacao, instalacao, repeticao, Arquivos +, Material Files e restauracao.'
