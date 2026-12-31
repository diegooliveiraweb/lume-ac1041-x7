# Lume para AC1041-X7

Personalize o projetor com um comando no PowerShell. O kit inclui **Lume Home 1.2.2**, [controle Wi-Fi e infravermelho 1.9.0](https://github.com/diegooliveiraweb/lume-projetor), cinco traduções para português do Brasil, Configurar DNS e um perfil de 22 ajustes.

[Baixar o kit](https://github.com/diegooliveiraweb/lume-ac1041-x7/releases/tag/v1.6.0) · [Revisar o instalador](https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/5cdc030007959e1eeae588eb4eddfd285eeb6bf6/Instalar.ps1) · [Ver os ajustes](docs/PERFIL.md) · [Controle para Android](https://github.com/diegooliveiraweb/lume-projetor/releases/download/v1.9.0/Lume-Android.apk)

![Lume Home na aba Personalizar, no AC1041-X7](docs/temas.png)

## Antes de instalar

**Exclusivo para AC1041-X7 com Android 9 e firmware KSD.FJ350.ZX.PT.240509.** Exige acesso ADB root já disponível no firmware. O instalador confere o modelo, a versão e os arquivos de destino. Aplica as personalizações sobre o sistema instalado. O ZIP não inclui imagens de recuperação, contas, senhas, calibração ou APKs de terceiros. O gerenciador de arquivos é baixado separadamente quando necessário.

O instalador grava traduções em `/vendor/overlay`, define o Lume Home como tela inicial e pode reiniciar o projetor. Mantenha a energia estável. Alterações nessa partição podem afetar a inicialização e atualizações do fabricante.

**Perfil padrão** · Aplica os [22 ajustes](docs/PERFIL.md), configura o DNS privado público do AdGuard no projetor se não houver outro provedor definido e desativa no perfil principal os launchers Zx e Projectivy, Zx Store, EShare Server e o explorador HiSilicon, se presentes. Isso pode afetar o espelhamento via EShare. Para preservar o DNS e esses apps ativos, use a opção indicada abaixo.

## Instalar com um comando

1. Conecte o PC e o projetor à mesma rede de confiança. No projetor, habilite a depuração ADB pela rede nas opções do desenvolvedor e confira o IPv4 nas configurações de Wi-Fi. Uma conexão ADB USB já autorizada também funciona.
2. Abra o Windows PowerShell 5.1 ou PowerShell 7 como usuário comum em um Windows com `curl.exe` e execução de scripts permitida. [Confira o código](https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/5cdc030007959e1eeae588eb4eddfd285eeb6bf6/Instalar.ps1) e cole a linha inteira.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/5cdc030007959e1eeae588eb4eddfd285eeb6bf6/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '611E6552C5F6AB6C92A0D676B98C791C0998005F650E25A63B89D7857E1700B3'){ & $p }else{ throw 'Falha ao verificar o instalador' }
```

3. Se o projetor ainda não estiver conectado por ADB, informe o IP quando solicitado. A porta padrão é 5555. Autorize o PC no projetor e aguarde a mensagem de conclusão.
4. Se a rede demorar a voltar após o reinício, confirme o IP e repita o comando. Depois da instalação, você pode desligar a depuração. O controle funciona sem o PC.

O comando usa uma revisão fixa e verifica o SHA-256 antes de executar. O instalador confere também o ZIP de cerca de 4,5 MB. Se faltar o ADB, baixa as [Platform-Tools do Google](https://developer.android.com/tools/releases/platform-tools) para Windows e confere o arquivo. A instalação atua somente no projetor.

### Conferir sem instalar

O modo abaixo verifica o pacote e mostra as mudanças previstas sem escrever no projetor.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/5cdc030007959e1eeae588eb4eddfd285eeb6bf6/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '611E6552C5F6AB6C92A0D676B98C791C0998005F650E25A63B89D7857E1700B3'){ & $p -Modo Verificar }else{ throw 'Falha ao verificar o instalador' }
```

### Preservar DNS e apps ativos

Para aplicar as demais personalizações e manter os apps existentes ativos, inclusive o EShare, sem mudar o DNS, use esta variante.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/5cdc030007959e1eeae588eb4eddfd285eeb6bf6/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '611E6552C5F6AB6C92A0D676B98C791C0998005F650E25A63B89D7857E1700B3'){ & $p -ManterDNS -ManterApps }else{ throw 'Falha ao verificar o instalador' }
```

## Gerenciador de arquivos

Desde a versão 1.1.0, o instalador preserva o [Gerenciador de Arquivos +](https://www.alphainventor.com/file-manager-plus) se já estiver instalado. Também respeita uma instalação existente do Material Files. Se nenhum dos dois estiver presente, baixa automaticamente o [Material Files 1.7.5](https://github.com/zhanghai/MaterialFiles/releases/tag/v1.7.5) do GitHub do desenvolvedor, confere o SHA-256 e instala o APK no projetor. Reserve cerca de 14 MB de download adicional nesse caso.

Abra **Acesso rápido → Arquivos**. O Lume Home dá preferência ao Arquivos +, seguido do Material Files e do explorador USB da Kystar. Na primeira abertura, autorize o acesso ao armazenamento se o app solicitar. Se o gerenciador já estiver instalado e desativado, o instalador avisa e mantém sua escolha.

Os modos de verificação e restauração não baixam o Material Files. A restauração mantém os aplicativos instalados.

## Usar o Lume Home

A versão 1.2.2 remove o sombreado das bordas do papel de parede e os contornos dos cartões. Um traço indica o item em foco. Ao abrir um app, a Home limpa o quadro antes da troca de janela.

Em **Personalizar → Tela preta por 30 minutos**, você pode exibir um fundo preto para conferir a projeção. O projetor permanece ligado. Pressione **Voltar** ou **OK** para encerrar antes do prazo. O recurso é manual e não garante a remoção de marcas persistentes.

- **Navegar** · Suba até a barra e passe pelas abas com ← e →. O conteúdo muda pelo foco. Use ↓ ou OK para entrar.
- **Organizar** · Sobre um favorito, segure OK ou pressione Menu e escolha **Mover nos favoritos**. O destaque acompanha o app e o contador mostra a posição. Use ← e → ou clique no destino com o mouse. OK salva e Voltar cancela.
- **Escolher favoritos** · Em Aplicativos, segure OK para adicionar ou substituir um dos seis atalhos. A grade reflete os apps disponíveis em cada aparelho.
- **Personalizar** · Escolha entre Serra, Aurora e Meia-noite. Você pode ocultar o relógio e a linha de atalhos.

## Imagem mais clara

No controle Lume 1.9.0, toque em **Imagem mais clara** abaixo do foco e da RAM. Aguarde o interruptor ficar amarelo. O Lume aumenta o brilho do vídeo em até 10 pontos e reduz o contraste em até 5. A potência do LED permanece igual. O efeito varia conforme a cena e pode deixar os pretos menos profundos.

Desative na mesma entrada e no mesmo modo de imagem para restaurar os ajustes anteriores. Faça isso antes de limpar os dados ou remover o receptor. Se você já instalou um kit anterior, basta atualizar os dois APKs indicados abaixo.

## Instalar um APK pelo celular

O kit 1.6.0 inclui o receptor Lume 1.9.0. Se você já usa um kit anterior, pode atualizar somente o [receptor no projetor](https://github.com/diegooliveiraweb/lume-projetor/releases/download/v1.9.0/Lume-Projetor-AC1041-X7.apk) e o [controle no celular](https://github.com/diegooliveiraweb/lume-projetor/releases/download/v1.9.0/Lume-Android.apk), sem repetir o comando do kit. Abra o Lume no projetor após atualizar. No navegador, recarregue a página do controle.

1. Com o celular pareado, toque em **APK → Escolher APK** e selecione um arquivo confiável.
2. Confira o destino e toque em **Enviar ao projetor**. Mantenha o controle aberto durante a transferência.
3. O Lume volta ao modo **Setas**. Confira o nome do app na projeção, selecione **Instalar** e pressione **OK**. Para cancelar, toque em **Voltar**.

Use uma rede privada de confiança. O envio é feito por HTTP local sem criptografia. Escolha um APK independente de até 512 MB, compatível com Android 9 e ARM de 32 bits. Pacotes XAPK, APKS e AAB não são aceitos.

## Ligar pelo celular

O **Lume Android 1.9.0** oferece **Ligar por IR** antes de informar o IP, em aparelhos com emissor integrado de 38 kHz compatível com a API do Android. Com o projetor na tomada e em espera, aponte o celular para o sensor, escolha um código e confirme. Em um celular pareado, o botão de energia fica verde quando o receptor não responde. Ao recuperar a conexão, volta ao menu de desligamento por Wi-Fi.

Os quatro códigos vêm do firmware do AC1041-X7. Os pulsos foram conferidos por software. Falta testar a transmissão física em espera. O navegador e celulares sem emissor mantêm os controles por Wi-Fi.

## Parear o celular

No projetor, abra **Acesso rápido → Controle Wi-Fi**. Se o receptor acabou de iniciar e apareceu apenas o aviso de ativação, abra o atalho outra vez. Leia o QR Code no navegador do celular ou instale o APK Android e informe o IP e o PIN mostrados na projeção.

O controle inclui setas, OK prolongado, mouse, touchpad, teclado, foco, Bluetooth e menu de energia. Para arrastar no **Touchpad**, toque duas vezes e deslize sem levantar o dedo no segundo toque. Solte o dedo para encerrar o gesto. Funciona em apps que aceitam arraste com o mouse.

Toque em **Limpar RAM** ao lado dos botões de foco para encerrar processos em segundo plano dos aplicativos instalados pelo usuário. O botão mostra a RAM disponível no projetor depois da limpeza. O Android pode manter serviços ativos ou reiniciar processos.

Se já usa o kit, atualize também o [app Android 1.9.0](https://github.com/diegooliveiraweb/lume-projetor/releases/download/v1.9.0/Lume-Android.apk) no celular ou recarregue o controle no navegador. O tráfego é HTTP local. Use uma rede confiável e evite enviar senhas pelo teclado.

## Restaurar o perfil

No mesmo PC e usuário Windows, execute esta linha. O backup inicial fica em `%LOCALAPPDATA%\LumeAC1041\perfil-*.json`. Guarde esse arquivo.

```powershell
$p=Join-Path $env:TEMP 'Lume-X7.ps1'; curl.exe -fsSL 'https://raw.githubusercontent.com/diegooliveiraweb/lume-ac1041-x7/5cdc030007959e1eeae588eb4eddfd285eeb6bf6/Instalar.ps1' -o $p; if($LASTEXITCODE -eq 0 -and (Get-FileHash $p).Hash -eq '611E6552C5F6AB6C92A0D676B98C791C0998005F650E25A63B89D7857E1700B3'){ & $p -Modo Restaurar }else{ throw 'Falha ao verificar o instalador' }
```

Esse modo reaplica os ajustes salvos, reativa os componentes anteriores, retorna ao launcher anterior quando disponível e remove as traduções adicionadas pelo kit. Mantém os aplicativos, suas versões e os pareamentos. Não restaura o firmware inteiro. Consulte as [condições de restauração](docs/PERFIL.md).

## Validação e código

O aparelho de referência já tinha as personalizações. Nele foram testados os atalhos, as abas por foco, a organização dos favoritos, a detecção no PowerShell, a execução repetida e os arquivos de tradução em uma área temporária. A primeira instalação e a restauração completas foram simuladas. Falta validar uma instalação do zero em outro aparelho.

Os diretórios `home`, `dns` e `traducoes` contêm os fontes. O receptor e o app Android estão no [repositório do controle](https://github.com/diegooliveiraweb/lume-projetor/tree/168270e6ef9e8fc4e704c044916856aefb3fabb9). O receptor usa [ZXing Core 3.5.3](docs/ZXing-Apache-2.0.txt). Nenhuma chave de assinatura acompanha o kit.
