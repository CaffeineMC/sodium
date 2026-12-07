package net.caffeinemc.mods.sodium.mixin.core.model;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Mixin to fix MC-227038, which Sodium exacerbates, until the issue is fixed in vanilla.
 */
@Mixin(Blocks.class)
public class BlocksMixin {
    @Definition(id = "register", method = "Lnet/minecraft/world/level/block/Blocks;register(Lnet/minecraft/references/BlockItemId;Ljava/util/function/Function;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;")
    @Definition(id = "BIG_DRIPLEAF", field = "Lnet/minecraft/references/BlockItemIds;BIG_DRIPLEAF:Lnet/minecraft/references/BlockItemId;")
    @Expression("register(BIG_DRIPLEAF, ?, ?)")
    @ModifyArg(method = "<clinit>", at = @At("MIXINEXTRAS:EXPRESSION"), index = 2)
    private static BlockBehaviour.Properties test(BlockBehaviour.Properties original) {
        return original.noOcclusion();
    }
}
