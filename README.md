# Borders Beyond — TFC Storage Compat

Craft Sophisticated Storage chests, regular and flat-top barrels, and Limited Barrels I–IV using TerraFirmaCraft woods. Includes 20 wood species and 160 built-in recipes.

## Compatibility

Minecraft 1.21.1 and NeoForge 21.1.267. Tested dependency versions are Sophisticated Storage 1.6.20.2239, Sophisticated Core 1.5.39.2489, and TerraFirmaCraft 4.2.16. JEI is optional at runtime.

## Source and license

The original addon code and artwork are licensed under **EUPL-1.2**. Separately installed dependencies retain their own licenses. Sophisticated Storage is published under All Rights Reserved terms. The addon uses client-side Mixins to extend its barrel model loader and resolve chest materials at runtime. The distribution contains no Sophisticated Storage JAR, copied model files, or upstream textures. See LICENSE and NOTICE in the matching source.

[Matching source and notices](https://github.com/Cy-lense/bordersbeyond-tfc-storage-compat/tree/v1.1.3)

## Build from source

Use JDK 21 and Gradle 8.10.2. The build uses separately installed Sophisticated Storage, Sophisticated Core, and JEI JARs. Set BB_STORAGE_MODS_DIR to the absolute mods directory if you use a different instance from the default Borders Beyond CurseForge profile.

    Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass -Force
    & .\build.ps1

Find the built addon in build/libs. The generated barrel sprites are included in the source. Use generate-barrel-art.ps1 to recreate them from installed wood-mod color swatches.
