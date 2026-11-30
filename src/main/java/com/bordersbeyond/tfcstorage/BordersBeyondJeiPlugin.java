package com.bordersbeyond.tfcstorage;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.vanilla.IJeiShapedRecipeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JEI-only catalogue for the component-backed TFC Sophisticated Storage variants. */
@JeiPlugin
public final class BordersBeyondJeiPlugin implements IModPlugin {
    private static final String[] WOODS = {
        "acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir",
        "hickory", "kapok", "mangrove", "maple", "oak", "palm", "pine",
        "rosewood", "sequoia", "spruce", "sycamore", "white_cedar", "willow"
    };
    private static final String[] TIERS = {"", "copper_", "iron_", "gold_", "diamond_", "netherite_"};

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("bordersbeyond_tfc_storage", "jei_variants");
    }

    private static List<String> itemPaths() {
        List<String> paths = new ArrayList<>();
        for (String tier : TIERS) {
            paths.add(tier + "chest");
            paths.add(tier + "barrel");
            for (int i = 1; i <= 4; i++) {
                // Sophisticated Storage uses limited_<tier>barrel_<slots> for upgraded items.
                paths.add("limited_" + tier + "barrel_" + i);
            }
        }
        return paths;
    }

    private static Optional<Item> storageItem(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sophisticatedstorage", path);
        if (!BuiltInRegistries.ITEM.containsKey(id)) return Optional.empty();
        return Optional.of(BuiltInRegistries.ITEM.get(id));
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        List<ItemStack> variants = new ArrayList<>(1320);
        for (String wood : WOODS) {
            Optional<WoodType> woodType = WoodType.values()
                .filter(w -> w.name().equals("tfc:" + wood)).findFirst();
            if (woodType.isEmpty()) continue;
            for (String path : itemPaths()) {
                Optional<Item> item = storageItem(path);
                if (item.isEmpty() || !(item.get() instanceof WoodStorageBlockItem)) continue;
                ItemStack base = new ItemStack(item.get());
                WoodStorageBlockItem.setWoodType(base, woodType.get());
                variants.add(base);
                if (item.get() instanceof BarrelBlockItem) {
                    ItemStack flat = base.copy();
                    BarrelBlockItem.setFlatTop(flat, true);
                    variants.add(flat);
                }
            }
        }
        registration.addExtraItemStacks(variants);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        for (String path : itemPaths()) {
            storageItem(path).ifPresent(item -> {
                if (!(item instanceof WoodStorageBlockItem)) return;
                registration.registerSubtypeInterpreter(item, (IIngredientSubtypeInterpreter<ItemStack>) (stack, context) -> {
                    String wood = WoodStorageBlockItem.getWoodType(stack)
                        .map(WoodType::name).orElse("default");
                    String flat = stack.getItem() instanceof BarrelBlockItem && BarrelBlockItem.isFlatTop(stack)
                        ? "flat" : "normal";
                    return wood + "/" + flat;
                });
            });
        }
    }
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<RecipeHolder<CraftingRecipe>> crafting = new ArrayList<>();
        // Only genuine Sophisticated Storage upgrade items; no fabricated tier transitions.
        for (String wood : WOODS) {
            Optional<WoodType> woodType = WoodType.values()
                .filter(w -> w.name().equals("tfc:" + wood)).findFirst();
            if (woodType.isEmpty()) continue;
            for (int from = 0; from < TIERS.length; from++) {
                for (int kind = 0; kind <= 5; kind++) {
                    String fromPath = storagePath(from, kind);
                    Optional<Item> inputItem = storageItem(fromPath);
                    if (inputItem.isEmpty() || !(inputItem.get() instanceof WoodStorageBlockItem)) continue;
                    for (boolean flat : new boolean[]{false, true}) {
                        if (flat && kind == 0) continue; // Chests have no Flat Top.
                        ItemStack input = new ItemStack(inputItem.get());
                        WoodStorageBlockItem.setWoodType(input, woodType.get());
                        if (flat) BarrelBlockItem.setFlatTop(input, true);
                        // The barrel-only crafting-grid recipe toggles Flat Top both ways.
                        if (kind != 0) {
                            ItemStack toggled = input.copy();
                            BarrelBlockItem.setFlatTop(toggled, !flat);
                            // Native Sophisticated Storage flat_top_barrel_toggle is shapeless.
                            // These JEI entries are display aliases of the real native recipe.
                            crafting.add(new RecipeHolder<>(recipeId(wood, from, kind, flat, "toggle"),
                                new ShapelessRecipe("bb_tfc_storage_jei", CraftingBookCategory.MISC,
                                    toggled, NonNullList.of(Ingredient.EMPTY, Ingredient.of(input)))));
                        }
                        // Mirror ONLY native crafting-table tier paths. The actual recipes
                        // remain Sophisticated Storage's component-preserving recipes.
                        if (from == 0 || from == 1 || from == 2 || from == 3 || from == 4) {
                            int to = from + 1;
                            addNativeCraftingAlias(registration, crafting, wood, from, to, kind, flat, input, woodType.get());
                        }
                        // Basic -> Iron is a second native crafting path.
                        if (from == 0) {
                            addNativeCraftingAlias(registration, crafting, wood, from, 2, kind, flat, input, woodType.get());
                        }

                    }
                }
            }
        }
        registration.addRecipes(RecipeTypes.CRAFTING, crafting);
    }

    private static ResourceLocation recipeId(String wood, int tier, int kind, boolean flat, String suffix) {
        return ResourceLocation.fromNamespaceAndPath("bordersbeyond_tfc_storage",
            "jei/" + wood + "/" + storagePath(tier, kind) + (flat ? "_flat" : "") + "_" + suffix);
    }

    private static void addNativeCraftingAlias(IRecipeRegistration registration,
            List<RecipeHolder<CraftingRecipe>> crafting, String wood, int from, int to,
            int kind, boolean flat, ItemStack input, WoodType woodType) {
        Optional<Item> result = storageItem(storagePath(to, kind));
        if (result.isEmpty()) return;
        ItemStack output = new ItemStack(result.get());
        WoodStorageBlockItem.setWoodType(output, woodType);
        if (flat) BarrelBlockItem.setFlatTop(output, true);
        String material = switch (to) {
            case 1 -> "c:ingots/copper";
            case 2 -> "c:ingots/iron";
            case 3 -> "c:ingots/gold";
            case 4 -> "c:gems/diamond";
            case 5 -> "c:ingots/netherite";
            default -> throw new IllegalArgumentException("Unsupported tier " + to);
        };
        Ingredient ingredient = Ingredient.of(TagKey.create(Registries.ITEM,
            ResourceLocation.parse(material)));
        CraftingRecipe recipe;
        if (to == 5) {
            recipe = new ShapelessRecipe("bb_tfc_storage_jei", CraftingBookCategory.MISC,
                output, NonNullList.of(Ingredient.EMPTY, Ingredient.of(input), ingredient));
        } else {
            IJeiShapedRecipeBuilder builder = registration.getVanillaRecipeFactory()
                .createShapedRecipeBuilder(CraftingBookCategory.MISC, List.of(output));
            builder.define('M', ingredient).define('S', Ingredient.of(input));
            if (from == 1 && to == 2) {
                builder.pattern(" M ").pattern("MSM").pattern(" M ");
            } else {
                builder.pattern("MMM").pattern("MSM").pattern("MMM");
            }
            recipe = builder.build();
        }
        crafting.add(new RecipeHolder<>(recipeId(wood, to, kind, flat, "from_" + tierName(from)), recipe));
    }

    private static String tierName(int index) {
        return index == 0 ? "basic" : TIERS[index].substring(0, TIERS[index].length() - 1);
    }

    private static String storagePath(int tier, int kind) {
        if (kind == 0) return TIERS[tier] + "chest";
        if (kind == 1) return TIERS[tier] + "barrel";
        return "limited_" + TIERS[tier] + "barrel_" + (kind - 1);
    }

}
