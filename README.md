# TorCraft

Mod de Minecraft (NeoForge 1.21.1) para jogar RPG de mesa dentro do jogo: mesa de
aventuras, tabuleiro de combate, tokens, rolagem de dados e terreno construído com
blocos reais. Não vem com nenhum sistema de regras embutido — o motor é genérico
e o conteúdo de qualquer sistema (Tormenta20, D&D, 3D&T, Ordem Paranormal...) entra
por datapack separado.

## Requisitos

- Minecraft 1.21.1
- [NeoForge](https://neoforged.net/) 21.1.x
- JDK 21 para compilar (o Gradle baixa um automaticamente se não houver um instalado)

## A mesa de aventuras

A mesa é um **multiblock 3x3**: colocar o item preenche uma pegada de 9 blocos no
chão (precisa de espaço livre) e um holograma com o tabuleiro de combate flutua
acima dela.

- **Clique com o botão direito** numa célula: pega a peça que estiver lá, ou solta
  a peça que você já está segurando nessa célula.
- **Shift + clique direito** numa célula vazia: cria uma peça nova (nome e cor do
  jogador). Numa célula ocupada: remove a peça, se for sua ou você for o Mestre.
- Quebrar qualquer um dos 9 blocos da mesa desmonta a estrutura inteira e devolve
  um único item.
- Quem coloca a mesa vira o **Mestre** dela: só ele (ou um operador) pode mexer nas
  peças dos outros e remodelar o terreno.

### Comandos

| Comando | Efeito |
|---|---|
| `/torcraft rolar <expressão>` | Rola dados no servidor (ex.: `/torcraft rolar 2d6+3`). Acerto/falha crítica em d20 destacados. |
| `/torcraft peca tamanho <minusculo\|pequeno\|medio\|grande\|enorme\|colossal>` | Muda o tamanho da peça que você está segurando. |
| `/torcraft peca cor <hex>` | Muda a cor da peça que você está segurando (ex.: `FF8800`). |

### Vara de Terreno

Item que prepara um pedaço real de mundo acima da mesa (piso de grama, volume de
ar por cima) para o Mestre construir o cenário da batalha com blocos comuns do
Minecraft. Clique com ela em qualquer célula da mesa para (re)preparar o terreno.
Só o Mestre da mesa pode usá-la.

### Dados físicos

Seis itens (d4, d6, d8, d10, d12, d20): clique com o botão direito para **jogar o
dado de verdade**, em vez de digitar comando. Ele voa, quica e desacelera até
parar; quando assenta, o resultado (sorteado no servidor, mesma fonte do
`/torcraft rolar`) aparece flutuando sobre ele e é anunciado para quem está perto.
O item não é consumido ao jogar — é reutilizável, não munição.

Não existe leitura física da face: modelar a orientação exata de um icosaedro (ou
qualquer outro poliedro) até o valor sorteado ficar virado pra cima exigiria um
modelo 3D e uma conta de rotação por dado, ordens de grandeza mais trabalho. O
resultado é decidido no instante em que o dado para e mostrado como texto — a
física de jogar é real, a leitura da face é simbólica.

## Estrutura do projeto

```
core/    motor de regras (grid, tokens, dados, formas de área) — sem Minecraft no classpath
src/     camada de plataforma: blocos, itens, comandos, render, registro NeoForge
```

O `core` fica isolado de propósito: é o que torna barato portar o mod para outra
versão de Minecraft ou reaproveitar o motor fora dele.

## Build e execução

```bash
./gradlew build
```

Rodar um cliente de desenvolvimento:

```bash
./gradlew runClient
```

Rodar os testes do motor de regras:

```bash
./gradlew :core:test
```

## Licença

MIT.
