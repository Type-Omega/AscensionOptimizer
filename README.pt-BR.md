<p align="center">
  <img src="docs/assets/logo.png" width="420" alt="Ascension Optimizer logo" />
</p>

# Ascension Optimizer

[English](README.md) · **Português** · [中文](README.zh-CN.md)

Correções de desempenho medidas para modpacks grandes, feitas para o [Type Omega](https://github.com/Type-Omega), mas utilizáveis em qualquer pack Forge 1.20.1 (não precisa de nenhum outro mod).

Cada otimização é um recurso separado que pode ser desativado em `config/ascopt-mixins.properties`; um recurso cujo mod-alvo esteja ausente é ignorado. Um recurso só é adicionado com números de antes e depois, medidos com o `tools/perf_bench.py` do modpack (servidor dedicado, pack completo, mediana de 3 inicializações).

## Recursos

| Recurso | O que faz | Ganho medido (Type Omega, 129 mods) |
| --- | --- | --- |
| `gtcovers` (precisa de GTCEu) | `getCovers()` do GTCEu constrói uma stream e uma lista a cada chamada, e máquinas e addons o chamam a cada tick; um loop simples o substitui | 2.000 LV Electric Furnaces trabalhando com GTNA 0.6.0: 3,93 ms por tick em vez de 8,37 (−53 %) |
| `gtstreams` (precisa de GTCEu) | `SteamBoilerMachine` constrói um pipeline `Direction.stream()` em atualizações de assinatura e a cada 5 ticks em `autoOutput()`; um loop simples sobre um `Direction[]` estático o substitui | 500 LP Steam Solid Boilers trabalhando (7 execuções intercaladas, 1.200 ticks, 4 GB de heap): 1,052 ms por tick em vez de 1,136 (−7,4 %); pior tick 8,720 ms em vez de 11,635 |
| `gtpreviews` (cliente; precisa de GTCEu, LDLib, EMI) | O EMI construía todo preview de multiblock e toda página de receita do GTCEu durante o reload apenas para ler seus slots; agora ambos são construídos quando uma página é aberta, e os slots são lidos direto do pattern e da receita com as regras da própria página | Cliente do Type Omega (141 mods, 4 GB de heap, 7 vs 5 execuções contra 0.2.3): reload do EMI 17,2 s em vez de 22,7 s (−24 %); entrada no mundo até o EMI pronto 15,2 s em vez de 20,7 s (−27 %) |
| `gtfluidlookup` (precisa de GTCEu) | `ChemicalHelper#getMaterial(Fluid)` varria todos os materiais a cada chamada quando nenhuma tag de fluido existia, para não retornar nada; agora retorna imediatamente | Servidor dedicado (5 pares intercalados, 4 GB de heap): boot em 44,2 s em vez de 46,2 s (−4 %) |
| `spawnchunks` | A área de spawn sempre carregada diminui de 21×21 = 441 chunks para 5×5 = 25 (`spawnChunkRadius` em `config/ascopt-common.toml`, 2–11; vanilla é 11) | Servidor pronto em 31 s em vez de 47 s (−34 %); preparação do mundo 5,9 s em vez de 21,0 s (−72 %); live heap após GC completo 625 MB em vez de 887 MB (−30 %) |

Spawn chunks permanecem carregados ao redor do ponto de spawn o tempo todo, então um quadrado menor também significa menos chunks dando tick para sempre. Fazendas que dependiam dos spawn chunks do vanilla precisam de um chunk loader.

## Compilação

```sh
./gradlew build
```

## Licença

[LGPL-3.0](LICENSE.MD). Escrito do zero.
