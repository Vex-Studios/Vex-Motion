# VexMotion ↔ Vex Client — design da conexão

Estado: **implementado no VexMotion 1.1.0-beta.1** (API 4.1.0), lado do servidor. Testado com testes de
unidade contra os mesmos bytes do client; **ainda não testado com o client de verdade** (não havia client
nem servidor com jogador real no ambiente em que foi feito).

## 1. Objetivo

O jogador entra com o Vex Client num servidor com VexMotion e os dois se reconhecem: o servidor sabe que é um
Vex Client (e qual versão), o client sabe que o servidor fala o protocolo. A partir daí o servidor pode:

- avisar se o combate clássico (1.7.10) está valendo (`rules`), para o client usar só em exibição e previsão;
- mostrar notificações curtas no HUD do client (`notify`);
- mostrar dados de partida no HUD (`match`): fase, relógio, placar.

Nada disso muda a matemática de combate. O servidor continua sendo o único juiz de cada hit. Jogador sem
Vex Client, ou client com o recurso desligado, joga exatamente como hoje.

## 2. O protocolo é o do client

O client já tem o seu lado pronto no Horizon, e o VexMotion fala exatamente aquilo, sem inventar campo:

| Onde | O quê |
|---|---|
| `Horizon/crates/battle-plugin-protocol` | mensagens, formato binário, limites, sessão e regras de confiança |
| `Horizon/crates/battle-server-link` | o jogo: manda o `hello` ao entrar, desenha `notify`/`match` no HUD |
| `Horizon/docs/battle/plugin-protocol.md` | a especificação |

- Versão do protocolo: **1** (`PROTO_MIN = PROTO_MAX = 1`).
- Namespace dos canais: **`battleclient:`**. O nome é do tempo do Battle Client; o plugin usa o mesmo para
  funcionar com o client atual. A troca para `vexclient:` é trabalho do client (issue aberta no Horizon) e, no
  plugin, é uma constante só (`LinkProtocol.NAMESPACE`).
- O client oferece hoje `rules.classic`, `notify` e `match`. `screen` existe no protocolo, mas o client não
  oferece e ele exige atestado de servidor parceiro; o plugin **nunca** concede `screen`.

O `BattleBridge` (outro plugin Paper do grupo) usa um protocolo diferente, no canal `battle:bridge`, voltado ao
mod Java. Os canais não se cruzam, então os dois podem ficar instalados juntos; o VexMotion não fala
`battle:bridge`.

## 3. Transporte e canais

Plugin Messaging (`minecraft:custom_payload`), que passa por proxy e ViaVersion sem mudança. Um canal por
assunto; o canal diz qual é a mensagem (não há byte de tipo).

| Canal | Direção | Plugin |
|---|---|---|
| `battleclient:hello` | client → servidor | escuta (incoming) |
| `battleclient:welcome` | servidor → client | envia |
| `battleclient:rules` | servidor → client | envia |
| `battleclient:notify` | servidor → client | envia |
| `battleclient:match` | servidor → client | envia |

O Bukkit/Paper só entrega uma mensagem a um client que registrou o canal (`minecraft:register`). O client:

1. ao entrar, registra só `battleclient:welcome` e manda o `hello`;
2. depois do `welcome`, registra só os canais concedidos.

Por isso o plugin manda `rules` quando o client registra `battleclient:rules` (`PlayerRegisterChannelEvent`), e
a API só envia `notify`/`match` para quem já registrou o canal. Mensagem que não pode ser entregue não é
enviada e a chamada da API devolve `false`.

## 4. Formato

Tipos do próprio protocolo do Minecraft: VarInt (até 5 bytes), texto UTF-8 com tamanho em VarInt, booleano em
1 byte (0 ou 1), lista com tamanho em VarInt, blob com tamanho em VarInt. Campos novos só entram no fim; quem
lê ignora bytes extras no fim.

| Mensagem | Campos, na ordem |
|---|---|
| `hello` | `proto_min`, `proto_max`, lista de capacidades (texto), versão do client (texto) |
| `welcome` | `proto`, lista de capacidades (texto), `server_id` (texto, 1 a 64), atestado (blob, vazio) |
| `rules` | `classic_combat` (booleano) |
| `notify` | tom (byte: 0 info, 1 sucesso, 2 aviso), título, corpo, duração em ticks (até 600) |
| `match` | fase (texto), tem relógio (booleano), segundos (VarInt, se tiver), lista de pares rótulo/valor |

Limites (os do client), conferidos pelo plugin antes de interpretar ou enviar:

| Limite | Valor | No plugin |
|---|---|---|
| mensagem | 8 KiB (`match`: 32 KiB) | `hello` maior é descartado; o plugin nunca monta mensagem acima disso |
| texto | 256 caracteres | `hello` com texto maior é descartado; texto da API é cortado em 256 |
| lista | 64 itens | `hello` com mais é descartado; `match` com mais linhas é recusado pela API |
| `server_id` | 1 a 64 caracteres | config vazia ou longa cai no padrão `vexmotion`, com aviso no reload |
| frequência | 20 mensagens/s por canal | a API envia no máximo 10 por segundo (janela móvel) por canal e jogador e devolve `false` acima disso: o segundo do client não é o do servidor e a rede pode juntar mensagens, então metade do limite garante que o client nunca silencia o canal |
| duração do `notify` | até 600 ticks | a API limita a 600 |

Texto que vai para o HUD não pode ter `§` nem caracteres de controle (o client remove; o plugin já remove antes
de enviar, para o que o jogador vê ser o que o plugin mandou).

### Vetores de bytes

As mesmas mensagens dos testes do Horizon (`tests/protocol.rs`), em hexadecimal. Os testes de unidade do
plugin (`LinkProtocolTest`) conferem cada um byte a byte.

| Mensagem | Bytes |
|---|---|
| VarInt 25565 | `dd c7 01` |
| VarInt -1 | `ff ff ff ff 0f` |
| `hello` {1, 3, [notify, rules.classic], "0.1.0"} | `01 03 02 06 6e6f74696679 0d 72756c65732e636c6173736963 05 302e312e30` |
| `welcome` {1, [rules.classic, notify], "arena-1", vazio} | `01 02 0d 72756c65732e636c6173736963 06 6e6f74696679 07 6172656e612d31 00` |
| `rules` {true} | `01` |
| `notify` {aviso, "Partida", "Começa em 10 s", 100} | `02 07 50617274696461 0f 436f6d65c3a76120656d2031302073 64` |
| `match` {"Round 2", 93 s, [Azul 3, Vermelho 1]} | `07 526f756e642032 01 5d 02 04 417a756c 01 33 08 5665726d656c686f 01 31` |

## 5. Handshake

```
client                                   VexMotion
  | -- minecraft:register (welcome) ------> |
  | -- battleclient:hello ----------------> |  valida tamanho e limites
  |                                         |  escolhe proto = 1 se 1 ∈ [min, max]
  |                                         |  capacidades = oferecidas ∩ ligadas na config
  | <------------- battleclient:welcome --- |  VexClientReadyEvent
  | -- minecraft:register (concedidos) ---> |
  | <--------------- battleclient:rules --- |  quando registra o canal de rules
  | <------- notify / match (pela API) ---- |
```

- Um `hello` por conexão. Um segundo é ignorado (o client só manda um).
- `hello` malformado, grande demais ou sem versão em comum: ignorado, sem resposta. O jogador segue como
  vanilla. O motivo vai para o log de debug (categoria `packets`), nunca para o chat.
- O `welcome` nunca concede o que o client não ofereceu, nem o que está desligado na config, nem `screen`.
- O `hello` é só uma declaração: qualquer client pode imitar. `isVexClient` quer dizer "declarou ser Vex
  Client", e não deve ser usado para decisão de segurança (anticheat, permissão, recompensa). Prova de verdade
  precisa de um ponto na API do Vex Client que confirme a sessão da conta (issue aberta no repositório Api).
- O processamento roda na thread do jogador (o scheduler do plugin; no Folia, a região do jogador). A saída do
  jogador apaga a sessão.

## 6. `rules`

`classic_combat` = o perfil de knockback que vale no mundo do jogador usa a fórmula legada (1.7/1.8), ou seja,
`profile.modern().enabled()` é falso. Enviado:

- quando o client registra `battleclient:rules`;
- quando o jogador troca de mundo (o `knockback.yml` pode ter perfil por mundo);
- depois de todo reload (inclui troca de perfil pelo menu e pela API), só se o valor mudou.

## 7. API Java (`lat.vex.motion.api.client`)

```java
if (VexClient.isVexClient(player)) {
    VexClient.notify(player, NotifyTone.SUCCESS, "Vitória", "Você venceu o duelo", 60);
    VexClient.match(player, VexClientMatch.of("Round 2").clock(93).line("Azul", "3").line("Vermelho", "1"));
}
VexClient.clearMatch(player);
```

| Item | O que é |
|---|---|
| `VexClient.isVexClient(Player)` | o jogador completou o handshake nesta conexão |
| `VexClient.info(Player)` | `Optional<VexClientInfo>`: versão do client, protocolo, capacidades concedidas |
| `VexClient.notify(...)` / `match(...)` / `clearMatch(...)` | envia; `false` se não é Vex Client, se a capacidade não foi concedida, se o canal ainda não foi registrado, se passou de 10 por segundo, se não sobrou texto para mostrar (`notify`) ou se a mensagem passaria de 32 KiB (`match`) |
| `VexClient.available()` | o VexMotion está ligado e com a conexão ativa na config |
| `VexClientReadyEvent` | disparado na thread do jogador logo depois do `welcome` |
| `VexClientCapability` | `RULES`, `NOTIFY`, `MATCH` |
| `NotifyTone` | `INFO`, `SUCCESS`, `WARNING` |

Pode chamar de qualquer thread: enviar é só escrever um pacote. Sem VexMotion ligado, tudo responde "não é
Vex Client" e `false`, sem exceção. A API só cresce (gate `apiCompat`); a versão vai para 4.1.0.

## 8. Comando de administração

`/vexmotion clients` lista quem está com Vex Client no servidor; `/vexmotion clients <jogador>` mostra versão,
protocolo e capacidades. Permissão `vexmotion.command.clients` (padrão: op; incluída em `vexmotion.*`).

## 9. Config (`config.yml`)

```yaml
client-link:
  enabled: true        # desligado: o plugin não escuta nem responde o hello
  server-id: vexmotion # como o servidor se apresenta ao client (1 a 64 caracteres)
  rules: true          # conceder rules.classic
  notify: true         # conceder notify (para plugins, pela API)
  match: true          # conceder match (para plugins, pela API)
```

Mudanças valem no `/vexmotion reload` para quem entrar depois. Quem já fez o handshake mantém o que foi
negociado até sair (o client não aceita um segundo `welcome`).

## 10. Segurança, anticheat e Folia

- Só Plugin Messaging. Nenhum pacote de jogo é lido, mudado ou cancelado, então não há o que um anticheat
  estranhar.
- Tudo que chega do client é tratado como hostil: tamanho conferido antes de ler, listas e textos limitados,
  VarInt de no máximo 5 bytes, nada alocado pelo tamanho declarado antes de conferir.
- Folia: sessões num mapa concorrente; o que toca o jogador roda no scheduler dele.
- Sem dado da conta no protocolo; o plugin não guarda nada em disco.

## 11. Testes

- **Feito:** testes de unidade do formato (`LinkProtocolTest`: os vetores da seção 4, os limites, cada corte e
  cada troca de um byte do `hello` sem exceção escapando), da negociação (versão, capacidades, `screen` nunca),
  do limite por segundo (`SendThrottleTest`), da leitura da config (`SnapshotTest`) e da permissão do comando
  (`CommandPermissionTest`). `./gradlew build` completo passou, com o `apiCompat` mostrando só acréscimos.
- **Não feito:** teste com o Vex Client de verdade num servidor. Para fazer: subir um Paper 26.3 com o
  VexMotion, entrar com o client, rodar `/vexmotion clients` e mandar um `notify` por outro plugin.

## 12. Fora do escopo

- `screen` (telas de morte e evento): precisa de atestado de parceiro e de recurso de resource pack.
- Atestado de servidor parceiro e a chave pública dele (API do Vex Client).
- Prova de que o jogador usa o Vex Client (API do Vex Client).
- Renomear os canais para `vexclient:` (client).
