package einstein.usefulslime.mixin;

import einstein.usefulslime.init.ModItems;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@SuppressWarnings("deprecation")
@Mixin(Slime.class)
public abstract class SlimeMixin extends Mob implements Bucketable {

    @Shadow
    public abstract int getSize();

    @Shadow
    public abstract void setSize(int size, boolean resetHealth);

    @Shadow
    public abstract boolean isTiny();

    protected SlimeMixin(EntityType<? extends Mob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BUCKET) && isAlive() && isTiny()) {
            EntityType<?> type = getType();
            if (type != EntityType.SLIME && type != EntityType.MAGMA_CUBE) {
                return InteractionResult.PASS;
            }

            ItemStack bucketStack = getBucketItemStack();
            if (bucketStack.isEmpty()) {
                return InteractionResult.PASS;
            }

            playSound(getPickupSound(), 1, 1);
            saveToBucketTag(bucketStack);
            player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, bucketStack, false));
            boolean isClientSide = level().isClientSide;

            if (!isClientSide) {
                CriteriaTriggers.FILLED_BUCKET.trigger((ServerPlayer) player, bucketStack);
            }

            discard();
            return InteractionResult.sidedSuccess(isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag ->
                tag.putInt("size", getSize())
        );
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        setSize(tag.getInt("size"), false);
    }

    @Override
    public ItemStack getBucketItemStack() {
        EntityType<?> type = getType();
        if (type == EntityType.SLIME) {
            return new ItemStack(ModItems.SLIME_BUCKET.get());
        }
        else if (type == EntityType.MAGMA_CUBE) {
            return new ItemStack(ModItems.MAGMA_CUBE_BUCKET.get());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_TADPOLE;
    }

    @Override
    public boolean fromBucket() {
        return false;
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (getType() == EntityType.SLIME && level.getDifficulty() != Difficulty.PEACEFUL) {
            MagmaCube magmaCube = EntityType.MAGMA_CUBE.create(level);
            if (magmaCube != null) {
                magmaCube.moveTo(getX(), getY(), getZ(), getXRot(), getYRot());
                magmaCube.finalizeSpawn(level, level.getCurrentDifficultyAt(magmaCube.blockPosition()), MobSpawnType.CONVERSION, null);
                magmaCube.setNoAi(isNoAi());
                magmaCube.setSize(getSize(), true);

                if (hasCustomName()) {
                    magmaCube.setCustomName(getCustomName());
                    magmaCube.setCustomNameVisible(isCustomNameVisible());
                }

                magmaCube.setPersistenceRequired();
                level.addFreshEntity(magmaCube);
                discard();
                return;
            }
        }
        super.thunderHit(level, lightning);
    }
}
