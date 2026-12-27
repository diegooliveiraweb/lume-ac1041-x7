# Perfil do AC1041-X7

[Voltar ao guia](../README.md) · [Código do instalador](../Instalar.ps1) · [Hashes dos arquivos](../instalador/APKS-SHA256.txt)

## Compatibilidade

O instalador confere o modelo AC1041-X7, o dispositivo Hi3751V350, a ABI armeabi-v7a, o Android SDK 28, a compilação KSD.FJ350.ZX.PT.240509, o perfil principal e os arquivos KsdSettings.apk e FactoryTest.apk. Verifica também as entradas Hi mouse e Hi keyboard, a montagem do fornecedor em modo de leitura e pelo menos 64 MiB em /data e 2 MiB em /vendor.

É necessário que o firmware já forneça ADB com UID 0. O instalador não desbloqueia o bootloader, não faz root e não grava imagens de disco. Se houver divergência de firmware ou traduções diferentes no mesmo caminho, ele interrompe a instalação. Atualizações OTA ou uma redefinição de fábrica podem mudar o conjunto de apps ou manter os overlays em /vendor.

## Componentes

| Componente | Função |
| --- | --- |
| Lume Home 1.2.1 | Tela inicial, favoritos, relógio, fundos e atalhos para as funções Kystar |
| Lume Projetor 1.4.1 | Receptor do controle, interface web e cópia do app para celular |
| Lume Android 1.4.1 | Instalação opcional no celular Android 8 ou posterior |
| [Material Files 1.7.5](https://github.com/zhanghai/MaterialFiles/releases/tag/v1.7.5) | Download oficial separado apenas na ausência do Arquivos + e do Material Files no perfil principal. O instalador não concede permissões de armazenamento |
| Configurar DNS | Utilitário instalado como aplicativo Android com a permissão WRITE_SECURE_SETTINGS concedida por ADB. Não é necessário gravar em /system |
| KsdSettingsPtBR, DevPtBR, FactoryPtBR, PowerPtBR, BluetoothPtBR | Sobreposições de recursos para Configurações, Opções do desenvolvedor, Teste de fábrica, Energia e Bluetooth |

O APK universal do Material Files usa o pacote `me.zhanghai.android.files` e o SHA-256 `f2e7f028fbddf51d7ee90ace27a1ae4b247511e12514d1def6c9e52435feac40`. Ao fornecer o ZIP local, ainda é necessário acesso ao GitHub se o gerenciador estiver ausente. O modo de verificação informa se haverá instalação.

O instalador confere as cópias temporárias das traduções antes de remontar /vendor, usa um arquivo temporário para cada APK, confere os bytes, aplica o contexto de segurança, sincroniza e volta a partição para somente leitura. Uma falha de energia ou desconexão pode exigir intervenção. Não desligue o projetor durante a gravação.

## Configurações do perfil

| Grupo | Valores |
| --- | --- |
| Idioma | Português do Brasil em system_locales e persist.sys.locale |
| Interface | Animações de janelas, transições e animador em 0,5× |
| Interação | Toque longo em 400 ms, velocidade do ponteiro 0, feedback tátil e sons ativos, teclado virtual com teclado físico |
| Energia | Tempo de tela de 300.000 ms, sleep_timeout em -1, manter ativo com alimentação AC e Wi-Fi sem suspensão |
| Protetor de tela | Desativado, inclusive ao conectar à base e ao suspender |
| Horário | Hora e fuso automáticos, sem copiar localização ou fuso do dono do projetor |
| HDMI-CEC | Controle, desligamento de dispositivos e despertar automáticos ativos. Controle de áudio do sistema desativado |
| DNS do projetor | dns.adguard-dns.com em modo privado quando não há outro provedor configurado. Um nome de provedor personalizado é preservado |

O modo padrão pode enviar consultas DNS do projetor ao provedor público indicado. A opção `-ManterDNS` preserva os ajustes de rede. O utilitário é instalado em ambos os casos. O script não altera o DNS do PC. Brilho, som de reprodução, geometria óptica, foco, contas, redes Wi-Fi, dados e pareamentos de outros usuários ficam fora da exportação.

O instalador define o Lume Home como padrão, testa a abertura e só então desativa no perfil 0 os componentes ativos abaixo. Para preservar esses apps ativos, use `-ManterApps`.

- com.zeasn.whale.saas
- com.spocky.projengmenu
- cn.zeasn.projector.public.vstoresubclient.kystar
- com.ecloud.eshare.server
- com.hisilicon.explorer

## Backup e diagnóstico

O primeiro backup fica no PC, separado por aparelho. Guarda o launcher anterior, as configurações selecionadas, o idioma, o estado dos componentes gerenciados e a lista de traduções ausentes. O arquivo não inclui o PIN do Lume, a senha do Wi-Fi ou o endereço de outro provedor. Uma nova execução mantém o backup original. Se mudar as opções nas próximas execuções, o backup continua refletindo a primeira instalação.

A restauração precisa do mesmo PC, arquivo e projetor. O launcher anterior deve continuar instalado. Se o Android exibia uma tela de escolha, o instalador tenta selecionar o Zx. Evite remover o Lume Home até confirmar que outro launcher funciona. Traduções que já existiam na primeira execução são preservadas. Aplicativos instalados e permissões do utilitário permanecem no aparelho.

| Situação | O que conferir |
| --- | --- |
| ADB não autorizado | Aceite o aviso no projetor. Confira o IP, a depuração e se PC e projetor estão na mesma rede |
| Mais de um projetor | Informe o endereço solicitado ou acrescente `-Alvo` seguido do IP ou serial USB ao chamar o script |
| SHA-256 divergente | Pare e confira a versão do arquivo na publicação oficial |
| APK com assinatura diferente | Não apague o app automaticamente. Verifique a procedência e preserve os dados antes de trocar de versão |
| IP mudou após ligar | Execute o instalador outra vez com o novo IP. Ele confere os arquivos que já existem |
| Controle indisponível | Abra Controle Wi-Fi no projetor e confirme a rede e o pareamento no celular |

## Testar o código

O instalador funciona em Windows PowerShell 5.1 e PowerShell 7. O teste abaixo usa uma simulação em memória, com um ZIP local da publicação. Execute na pasta do repositório.

```powershell
./testes/Simular.ps1 -Pacote ./Lume-AC1041-X7-1.1.0.zip
```

Para compilar o launcher, use PowerShell 7, JDK 17 ou posterior, Android SDK 34 e Build Tools 35.0.0 com `./home/build.ps1`. Uma chave criada localmente não substitui a assinatura dos aplicativos publicados.
