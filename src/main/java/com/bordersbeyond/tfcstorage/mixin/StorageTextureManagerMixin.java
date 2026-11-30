package com.bordersbeyond.tfcstorage.mixin;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.p3pp3rf1y.sophisticatedstorage.client.StorageTextureManager;
import net.p3pp3rf1y.sophisticatedstorage.client.StorageTextureManager.ChestMaterial;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;
import java.util.Map;

/**
 * TFC wood types may be registered after Sophisticated Storage's resource reload.
 * Resolve the TFC chest base material on demand instead of relying on prepare().
 */
@Mixin(value = StorageTextureManager.class, remap = false)
public abstract class StorageTextureManagerMixin {
    @Shadow @Final private Map<WoodType, Map<ChestType, Map<ChestMaterial, Material>>> woodChestMaterials;
    @Shadow @Final private static WoodType defaultChestWoodType;

    @Unique private static final String[] BB_WOODS = {
        "acacia", "ash", "aspen", "birch", "blackwood", "chestnut",
        "douglas_fir", "hickory", "kapok", "mangrove", "maple", "oak",
        "palm", "pine", "rosewood", "sequoia", "spruce", "sycamore",
        "white_cedar", "willow"
    };

    @Inject(method = "getWoodChestMaterials", at = @At("HEAD"), cancellable = true, remap = false)
    private void bordersbeyond$tfcChestMaterial(ChestType chestType, WoodType woodType,
                                                CallbackInfoReturnable<Map<ChestMaterial, Material>> cir) {
        if (woodType == null || !woodType.name().startsWith("tfc:")) return;
        String species = woodType.name().substring(4);
        boolean known = false;
        for (String candidate : BB_WOODS) {
            if (candidate.equals(species)) { known = true; break; }
        }
        if (!known) return;

        Map<ChestType, Map<ChestMaterial, Material>> defaults = woodChestMaterials.get(defaultChestWoodType);
        if (defaults == null) return;
        Map<ChestMaterial, Material> base = defaults.get(chestType);
        if (base == null) return;

        // Preserve every Sophisticated Storage overlay (tier, tint, packing),
        // replacing only the wood-specific BASE material.
        Map<ChestMaterial, Material> resolved = new EnumMap<>(ChestMaterial.class);
        resolved.putAll(base);
        String folder = switch (chestType) {
            case LEFT -> "normal_left";
            case RIGHT -> "normal_right";
            default -> "normal";
        };
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(
            "tfc", "entity/chest/" + folder + "/" + species);
        resolved.put(ChestMaterial.BASE, new Material(Sheets.CHEST_SHEET, texture));
        cir.setReturnValue(resolved);
    }
}
