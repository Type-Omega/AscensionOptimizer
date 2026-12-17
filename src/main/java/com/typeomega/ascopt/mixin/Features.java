package com.typeomega.ascopt.mixin;

import java.util.Map;

/** Feature package name -> mod ids it needs, comma separated ("" for vanilla/Forge). */
final class Features {

    static final Map<String, String> ALL = Map.of("spawnchunks", "", "gtcovers", "gtceu", "gtstreams", "gtceu",
            "gtpreviews", "gtceu,emi,ldlib", "gtfluidlookup", "gtceu", "gtreciperunner", "gtceu", "berculling", "",
            "entitydense", "", "ldlmeta", "ldlib", "ldlsync", "ldlib");

    private Features() {}
}
