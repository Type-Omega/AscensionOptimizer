package com.gtinfinityascension.ascopt.compat.gtceu;

/**
 * Remembers that GTCEu's fluid-to-material scan came back empty for a given number of fluid tag names.
 */
public final class FluidMaterialScanMemo {

    private static final long NONE = -1;
    private static volatile long emptyScanTagCount = NONE;

    private FluidMaterialScanMemo() {}

    // EN: The scan only reads tag *names*, and a registry's tag names only grow (bindTags keeps old keys). Same count
    // means the same names, so an empty scan stays empty: GTCEu would redo it on every call and get nothing again.
    // PT: A varredura só lê os *nomes* das tags, e os nomes de um registro só crescem (bindTags mantém as chaves). A
    // mesma contagem quer dizer os mesmos nomes, então uma varredura vazia continua vazia: o GTCEu a refaria a cada
    // chamada e não acharia nada de novo.
    // ZH: 扫描只读取标签*名称*，而注册表的标签名称只增不减（bindTags 会保留旧键）。数量相同即名称相同，
    // 因此空结果的扫描依然为空：GTCEu 会在每次调用时重做并一无所获。
    public static boolean skip(long tagCount) {
        return emptyScanTagCount == tagCount;
    }

    public static void record(long tagCount, boolean resultEmpty) {
        emptyScanTagCount = resultEmpty ? tagCount : NONE;
    }

    public static void reset() {
        emptyScanTagCount = NONE;
    }
}
