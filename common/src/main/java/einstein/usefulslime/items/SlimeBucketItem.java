package einstein.usefulslime.items;

import einstein.usefulslime.mixin.BucketItemAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class SlimeBucketItem extends MobBucketItem {

    private final EntityType<?> type;

    public SlimeBucketItem(EntityType<?> type, Fluid content, SoundEvent emptySound, Properties properties) {
        super(type, content, emptySound, properties);
        this.type = type;
    }

    @Override
    public boolean emptyContents(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult result) {
        if (((BucketItemAccessor) this).usefulslime$getContents() == Fluids.EMPTY) {
            playEmptySound(player, level, pos);
            return true;
        }
        return super.emptyContents(player, level, pos, result);
    }

    @Override
    public void spawn(ServerLevel level, ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        Entity spawnedEntity = type.spawn(level, EntityType.appendDefaultStackConfig(entity -> {
            if (entity instanceof Slime slime) {
                slime.setSize(tag.getInt("size"), false);
            }

        }, level, stack, null), pos, MobSpawnType.BUCKET, true, false);

        if (spawnedEntity instanceof Bucketable bucketable) {
            bucketable.loadFromBucketTag(tag);
            bucketable.setFromBucket(true);
        }
    }
}
