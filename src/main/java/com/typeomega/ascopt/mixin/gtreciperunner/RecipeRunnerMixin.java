package com.typeomega.ascopt.mixin.gtreciperunner;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerGroup;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerGroupDistinctness;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList;
import com.gregtechceu.gtceu.api.recipe.ActionResult;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeRunner;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;

/**
 * Single-handler fast-path for {@link RecipeRunner#handleContents()}: avoids allocating handler-group maps,
 * lists, and iterators when a machine has only one {@link RecipeHandlerList} on the target {@link IO}.
 */
@Mixin(value = RecipeRunner.class, remap = false)
public abstract class RecipeRunnerMixin {

    @Shadow
    @Final
    private GTRecipe recipe;

    @Shadow
    @Final
    private IO io;

    @Shadow
    @Final
    private Map<IO, List<RecipeHandlerList>> capabilityProxies;

    @Shadow
    @Final
    private boolean simulated;

    @Shadow
    private Map<RecipeCapability<?>, List<Object>> recipeContents;

    @Shadow
    @Final
    private Map<RecipeCapability<?>, List<Object>> searchRecipeContents;

    @Shadow
    protected abstract boolean hasAnyNonVoidingContents(Map<RecipeCapability<?>, List<Object>> contents);

    @Inject(method = "handleContents", at = @At("HEAD"), cancellable = true)
    private void ascopt$singleHandlerFastPath(CallbackInfoReturnable<ActionResult> cir) {
        if (recipeContents.isEmpty()) {
            cir.setReturnValue(ActionResult.SUCCESS);
            return;
        }
        if (!capabilityProxies.containsKey(io)) {
            return;
        }
        List<RecipeHandlerList> handlers = capabilityProxies.get(io);
        if (handlers == null || handlers.size() != 1) {
            return;
        }
        RecipeHandlerList single = handlers.get(0);
        RecipeHandlerGroup group = single.getGroup();
        // EN: Only bypass grouping for standard single-bus distinct handlers; let colored/bypass fall through.
        // PT: Só pula o agrupamento para handlers padrão único; grupos coloridos/bypass seguem o caminho original.
        // ZH: 仅对标准单总线处理器跳过分组；着色或旁路组仍走原逻辑。
        if (group != RecipeHandlerGroupDistinctness.BUS_DISTINCT) {
            return;
        }

        Map<RecipeCapability<?>, List<Object>> rem = single.handleRecipe(io, recipe, searchRecipeContents, true);
        if (rem.isEmpty() || (io == IO.OUT && !hasAnyNonVoidingContents(rem))) {
            if (!simulated) {
                single.handleRecipe(io, recipe, recipeContents, false);
            }
            cir.setReturnValue(ActionResult.SUCCESS);
        }
    }
}
