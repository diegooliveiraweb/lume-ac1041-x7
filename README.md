# Lume para AC1041-X7

Personalize o projetor com um comando no PowerShell. O kit inclui **Lume Home 1.2.0**, [controle Wi-Fi 1.4.1](https://github.com/diegooliveiraweb/lume-projetor), cinco traduções para português do Brasil, Configurar DNS e um perfil de 22 ajustes.

[Baixar o kit](https://github.com/diegooliveiraweb/lume-ac1041-x7/releases/tag/v1.0.0) · [Revisar o instalador](https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/e63a2904e76819568edc43e369ce00114d64e36d/Instalar.ps1) · [Ver os ajustes](docs/PERFIL.md) · [Controle para Android](https://github.com/diegooliveiraweb/lume-projetor/releases/download/v1.4.1/Lume-Android.apk)

![Lume Home na aba Personalizar, no AC1041-X7](docs/temas.png)

## Antes de instalar

**Exclusivo para AC1041-X7 com Android 9 e firmware KSD.FJ350.ZX.PT.240509.** Exige acesso ADB root já disponível no firmware. O instalador confere o modelo, a versão e os arquivos de destino. Aplica as personalizações sobre o sistema instalado. Não inclui imagens de recuperação, contas, senhas, calibração ou aplicativos de terceiros.

O instalador grava traduções em `/vendor/overlay`, define o Lume Home como tela inicial e pode reiniciar o projetor. Mantenha a energia estável. Alterações nessa partição podem afetar a inicialização e atualizações do fabricante.

**Perfil padrão** · Aplica os [22 ajustes](docs/PERFIL.md), configura o DNS privado público do AdGuard no projetor se não houver outro provedor definido e desativa no perfil principal os launchers Zx e Projectivy, Zx Store, EShare Server e o explorador HiSilicon, se presentes. Isso pode afetar o espelhamento via EShare. Para preservar o DNS e esses apps ativos, use a opção indicada abaixo.

## Instalar com um comando

1. Conecte o PC e o projetor à mesma rede de confiança. No projetor, habilite a depuração ADB pela rede nas opções do desenvolvedor e confira o IPv4 nas configurações de Wi-Fi. Uma conexão ADB USB já autorizada também funciona.
2. Abra o Windows PowerShell 5.1 ou PowerShell 7 como usuário comum em um Windows com `curl.exe` e execução de scripts permitida. [Confira o código](https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/e63a2904e76819568edc43e369ce00114d64e36d/Instalar.ps1) e cole a linha inteira.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/e63a2904e76819568edc43e369ce00114d64e36d/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '185F27B92F94ADA3B14936D7701E7C0D0FD1840C2C7F1DAFEA5DA005B620FC72'){ & $p }else{ throw 'Falha ao verificar o instalador' }
```

3. Se o projetor ainda não estiver conectado por ADB, informe o IP quando solicitado. A porta padrão é 5555. Autorize o PC no projetor e aguarde a mensagem de conclusão.
4. Se a rede demorar a voltar após o reinício, confirme o IP e repita o comando. Depois da instalação, você pode desligar a depuração. O controle funciona sem o PC.

O comando usa uma revisão fixa e verifica o SHA-256 antes de executar. O instalador confere também o ZIP de cerca de 4,5 MB. Se faltar o ADB, baixa as [Platform-Tools do Google](https://developer.android.com/tools/releases/platform-tools) para Windows e confere o arquivo. A instalação atua somente no projetor.

### Conferir sem instalar

O modo abaixo verifica o pacote e mostra as mudanças previstas sem escrever no projetor.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/e63a2904e76819568edc43e369ce00114d64e36d/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '185F27B92F94ADA3B14936D7701E7C0D0FD1840C2C7F1DAFEA5DA005B620FC72'){ & $p -Modo Verificar }else{ throw 'Falha ao verificar o instalador' }
```

### Preservar DNS e apps ativos

Para aplicar as demais personalizações e manter os apps existentes ativos, inclusive o EShare, sem mudar o DNS, use esta variante.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/e63a2904e76819568edc43e369ce00114d64e36d/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '185F27B92F94ADA3B14936D7701E7C0D0FD1840C2C7F1DAFEA5DA005B620FC72'){ & $p -ManterDNS -ManterApps }else{ throw 'Falha ao verificar o instalador' }
```

## Usar o Lume Home

- **Navegar** · Suba até a barra e passe pelas abas com ← e →. O conteúdo muda pelo foco. Use ↓ ou OK para entrar.
- **Organizar** · Sobre um favorito, segure OK ou pressione Menu e escolha **Mover nos favoritos**. O destaque acompanha o app e o contador mostra a posição. Use ← e → ou clique no destino com o mouse. OK salva e Voltar cancela.
- **Escolher favoritos** · Em Aplicativos, segure OK para adicionar ou substituir um dos seis atalhos. A grade reflete os apps disponíveis em cada aparelho.
- **Personalizar** · Escolha entre Serra, Aurora e Meia-noite. Você pode ocultar o relógio e a linha de atalhos.

## Parear o celular

No projetor, abra **Acesso rápido → Controle Wi-Fi**. Se o receptor acabou de iniciar e apareceu apenas o aviso de ativação, abra o atalho outra vez. Leia o QR Code no navegador do celular ou instale o APK Android e informe o IP e o PIN mostrados na projeção.

O controle inclui setas, OK prolongado, mouse, touchpad, teclado, foco, Bluetooth e menu de energia. O tráfego é HTTP local. Use uma rede confiável e evite enviar senhas pelo teclado.

## Restaurar o perfil

No mesmo PC e usuário Windows, execute esta linha. O backup inicial fica em `%LOCALAPPDATA%\LumeAC1041\perfil-*.json`. Guarde esse arquivo.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/e63a2904e76819568edc43e369ce00114d64e36d/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '185F27B92F94ADA3B14936D7701E7C0D0FD1840C2C7F1DAFEA5DA005B620FC72'){ & $p -Modo Restaurar }else{ throw 'Falha ao verificar o instalador' }
```

Esse modo reaplica os ajustes salvos, reativa os componentes anteriores, retorna ao launcher anterior quando disponível e remove as traduções adicionadas pelo kit. Mantém os aplicativos, suas versões e os pareamentos. Não restaura o firmware inteiro. Consulte as [condições de restauração](docs/PERFIL.md).

## Validação e código

O aparelho de referência já tinha as personalizações. Nele foram testados os atalhos, as abas por foco, a organização dos favoritos, a detecção no PowerShell, a execução repetida e os arquivos de tradução em uma área temporária. A primeira instalação e a restauração completas foram simuladas. Falta validar uma instalação do zero em outro aparelho.

Os diretórios `home`, `dns` e `traducoes` contêm os fontes. O receptor e o app Android estão no [repositório do controle](https://github.com/diegooliveiraweb/lume-projetor/tree/794e8cf694ced5ed1740aafdd959b8aa39cfd102). O receptor usa [ZXing Core 3.5.3](docs/ZXing-Apache-2.0.txt). Nenhuma chave de assinatura acompanha o kit.
