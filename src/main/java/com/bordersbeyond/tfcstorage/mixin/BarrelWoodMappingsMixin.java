package com.bordersbeyond.tfcstorage.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.google.gson.JsonDeserializationContext;

import java.util.List;
import java.util.regex.Pattern;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelDynamicModelBase$Loader", remap = false)
abstract class BarrelWoodMappingsMixin {
    @Inject(method = "read(Lcom/google/gson/JsonObject;Lcom/google/gson/JsonDeserializationContext;)Lnet/p3pp3rf1y/sophisticatedstorage/client/render/BarrelDynamicModelBase;",
        at = @At("HEAD"))
    private void bb_tfc$addWoodMappings(JsonObject model, JsonDeserializationContext context,
            CallbackInfoReturnable<?> callback) {
        if (model.has("parent") || !model.has("wood_overrides")) {
            return;
        }
        JsonObject overrides = model.getAsJsonObject("wood_overrides");
        JsonObject oak = overrides.getAsJsonObject("oak");
        if (oak == null || !oak.has("base")) {
            return;
        }
        JsonElement top = oak.getAsJsonObject("base").getAsJsonObject("textures").get("top");
        if (top == null) {
            return;
        }
        var limited = Pattern.compile("sophisticatedstorage:block/limited_oak_barrel_([1-4])_top")
            .matcher(top.getAsString());
        String lid;
        if (top.getAsString().equals("sophisticatedstorage:block/oak_barrel_top")) {
            lid = "_top";
        } else if (limited.matches()) {
            lid = "_limited_" + limited.group(1) + "_top";
        } else {
            return;
        }
        // Explicit geometry is needed even when WoodType registration happens after parsing.
        JsonObject parts = model.getAsJsonObject("model_parts");
        if (parts == null || !parts.has("base")) {
            return;
        }
        for (String wood : List.of("acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir", "hickory", "kapok", "mangrove", "maple", "oak", "palm", "pine", "rosewood", "sequoia", "spruce", "sycamore", "white_cedar", "willow")) {
            String id = "tfc:" + wood;
            if (overrides.has(id)) {
                continue;
            }
            String path = "bordersbeyond_tfc_storage:block/barrel/" + wood;
            JsonObject variant = parts.deepCopy();
            bb_tfc$applySurface(variant.getAsJsonObject("base"), path, path + lid);
            if (variant.has("base_open")) {
                bb_tfc$applySurface(variant.getAsJsonObject("base_open"), path, path + "_top_open");
            }
            overrides.add(id, variant);
        }
    }

    private static void bb_tfc$applySurface(JsonObject part, String path, String top) {
        JsonObject textures = new JsonObject();
        for (String key : List.of("top", "top_trim", "top_inner_trim", "particle")) {
            textures.addProperty(key, top);
        }
        textures.addProperty("side", path + "_side");
        textures.addProperty("side_trim", path + "_side");
        textures.addProperty("bottom", path + "_bottom");
        textures.addProperty("bottom_trim", path + "_bottom");
        part.add("textures", textures);
    }
}
