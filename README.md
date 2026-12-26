# Incursions & Battleworld (Minecraft 1.21.4, Forge 54.1.22, Java 21)

**Status:** código-fonte ainda NÃO compilado nem testado no jogo. Foram verificados apenas a sintaxe Java,
os JSON e a geração de territórios (simulada fora do Minecraft).

## Gerar o .jar
Opção A (sem instalar nada): crie um repositório no GitHub, envie todos os arquivos desta pasta
(inclusive `.github`), abra a aba **Actions** e baixe o artefato `incursions-jar`.

Opção B (local): instale o JDK 21, baixe o MDK 1.21.4-54.1.22 em files.minecraftforge.net,
copie `gradlew`, `gradlew.bat` e `gradle/` dele para esta pasta e rode `./gradlew build`
(para testar: `./gradlew runClient` e `./gradlew runServer`).

O .jar sai em `build/libs/`. Coloque-o em `mods/` (cliente e servidor).

## Comandos
| Comando | Efeito |
|---|---|
| `/incursion status` | estágio e progresso |
| `/incursion iniciar` | começa a incursão |
| `/incursion avancar` | pula 25% da aproximação |
| `/incursion colidir` | colide agora |
| `/incursion nova` | nova incursão (após o Battleworld) |
| `/incursion terra` / `battleworld` | visita a Terra original / volta |
| `/incursion restaurar` | desfaz as anomalias na Terra original |

Todos, exceto `status`, exigem permissão de operador (nível 2). Configurações: `config/incursions-common.toml`.

## Teste rápido (faça primeiro numa CÓPIA ou num mundo novo)
1. `/incursion iniciar`, depois `avancar` três vezes: a segunda Terra cresce no céu.
2. `/incursion avancar` de novo: colisão e viagem ao Battleworld.
3. Feche e reabra o mundo: o estágio deve persistir.
4. `/incursion nova` e `avancar` quatro vezes: território novo além da distância anunciada.

## Seus dados
O Battleworld é uma dimensão separada; a Terra original não é apagada. As anomalias alteram poucos blocos
naturais antes da colisão, registrados (até 4000) e revertidos. Para não alterar nada: `alterOriginalEarth = false`.
O Minecraft pode avisar sobre "recursos experimentais" por causa da dimensão nova.

## Arquitetura (src/main/java/br/com/incursions)
detection, approach, environment, collision, battleworld, territory, network,
config + core (eventos, estado salvo, comandos), client (visuais).

## Limitações
- A "Terra A" é recriada proceduralmente; construções do seu mundo não são copiadas para o Battleworld.
- A segunda Terra é uma esfera com textura simples; a cinemática usa tremor, névoa, sons e partículas, sem controlar a câmera.
- Se jogadores já tiverem explorado perto da borda, o território de uma nova incursão surge separado por um vazio.
- Com regionSize muito grande, uma nova incursão pode criar um degrau perto da borda antiga.
- Territórios já gerados não são refeitos por novas incursões: o planeta cresce para fora.
