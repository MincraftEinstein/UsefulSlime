package einstein.usefulslime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import einstein.usefulslime.UsefulSlime;
import einstein.usefulslime.init.ModBlocks;
import einstein.usefulslime.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, priority = 1001)
public abstract class LivingEntityMixin extends Entity {

    @Shadow
    public abstract boolean isAlive();

    @Shadow
    public abstract ItemStack getItemBySlot(EquipmentSlot equipmentSlot);

    @Shadow
    public abstract boolean isFallFlying();

    @Unique
    private final LivingEntity usefulSlime$me = (LivingEntity) (Object) this;

    public LivingEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;handleRelativeFrictionAndCalculateMovement(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 hackyFixForVanillaBackportDoingEvilAndBreakingThings(LivingEntity entity, Vec3 deltaMovement, float friction, Operation<Vec3> original, @Share("isSlipperySlime") LocalBooleanRef isSlipperySlime, @Local BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        isSlipperySlime.set(state.is(ModBlocks.SLIPPERY_SLIME_BLOCK.get()));

        if (isSlipperySlime.get()) {
            friction = state.getBlock().getFriction();
        }
        return original.call(entity, deltaMovement, friction);
    }

    @WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V", ordinal = 3))
    private void hackyFixForVanillaBackportBreakingThings(LivingEntity entity, double x, double y, double z, Operation<Void> original, @Share("isSlipperySlime") LocalBooleanRef isSlipperySlime) {
        if (isSlipperySlime.get()) {
            entity.setDeltaMovement(x, y, z);
            return;
        }
        original.call(entity, x, y, z);
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void travel(Vec3 travelVector, CallbackInfo ci, @Share("isSlipperySlime") LocalBooleanRef isSlipperySlime) {
        if (isSlipperySlime.get()) {
            int max = UsefulSlime.CONFIGS.maxSlipperySlimeBlockSpeed;
            Vec3 movement = getDeltaMovement();

            if (movement.x > max) {
                setDeltaMovement(max, movement.y, movement.z);
            }

            if (movement.z > max) {
                setDeltaMovement(movement.x, movement.y, max);
            }

            if (movement.x < -max) {
                setDeltaMovement(-max, movement.y, movement.z);
            }

            if (movement.z < -max) {
                setDeltaMovement(movement.x, movement.y, -max);
            }
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!isInvulnerableTo(source) && isFallFlying() && source.is(DamageTypes.FLY_INTO_WALL) && isAlive()) {
            if (getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SLIME_HELMET.get())) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH, getSoundSource(), 1, 1);
                UsefulSlime.damageEquipment(usefulSlime$me, EquipmentSlot.HEAD, Math.round(amount / 2));
                cir.setReturnValue(false);
            }
        }
    }

}