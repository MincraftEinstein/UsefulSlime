package einstein.usefulslime.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import einstein.usefulslime.items.SlimeBucketItem;
import net.minecraft.world.item.BucketItem;
import org.spongepowered.asm.mixin.Debug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Debug(export = true)
@Mixin(BucketItem.class)
public class BucketItemMixin {

    @Definition(id = "content", field = "Lnet/minecraft/world/item/BucketItem;content:Lnet/minecraft/world/level/material/Fluid;")
    @Expression("this.content == ?")
    @ModifyExpressionValue(method = "use", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 1))
    private boolean use(boolean original) {
        // noinspection all
        return original && !((Object) this instanceof SlimeBucketItem);
    }
}
