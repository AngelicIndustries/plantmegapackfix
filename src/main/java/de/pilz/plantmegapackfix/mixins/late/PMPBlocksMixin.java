package de.pilz.plantmegapackfix.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;

import plantmegapack.bin.PMPBlocks;

@Mixin(PMPBlocks.class)
public abstract class PMPBlocksMixin {

    @WrapOperation(
        method = "getPlantBlock(Ljava/lang/String;)Lplantmegapack/block/PMPBlockPlant;",
        at = @At(value = "INVOKE", target = "Ljava/lang/String;matches(Ljava/lang/String;)Z"),
        remap = false,
        require = 1)
    private boolean pmpfix$matchPlantId(String id, String query, Operation<Boolean> original,
        @Share("pmpfix$matchKind") LocalIntRef kind) {
        // The query is constant throughout this search. Classify it only when the first ID is tested.
        if (kind.get() == 0) {
            kind.set(pmpfix$isLiteralId(query) ? 1 : -1);
        }
        if (kind.get() == 1 && id != null) {
            return id.equals(query);
        }
        return original.call(id, query);
    }

    @Unique
    private static boolean pmpfix$isLiteralId(String query) {
        if (query == null || query.length() > 127) return false;
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            if (c != '_' && !(c >= 'a' && c <= 'z') && !(c >= 'A' && c <= 'Z') && !(c >= '0' && c <= '9')) {
                return false;
            }
        }
        return true;
    }
}
