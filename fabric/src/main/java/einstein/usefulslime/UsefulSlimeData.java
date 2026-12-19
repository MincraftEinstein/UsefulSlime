package einstein.usefulslime;

import einstein.usefulslime.blocks.BouncePadBlock;
import einstein.usefulslime.init.ModBlocks;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.data.models.blockstates.PropertyDispatch;
import net.minecraft.data.models.blockstates.Variant;
import net.minecraft.data.models.blockstates.VariantProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static einstein.usefulslime.UsefulSlime.loc;

public class UsefulSlimeData implements DataGeneratorEntrypoint {

    @Override
    public void onInitializeDataGenerator(FabricDataGenerator gen) {
        var pack = gen.createPack();
        pack.addProvider(ModModels::new);
    }

    static class ModModels extends FabricModelProvider {

        public ModModels(FabricDataOutput output) {
            super(output);
        }

        @Override
        public void generateBlockStateModels(BlockModelGenerators gen) {
            createBarrel(gen, ModBlocks.BOUNCE_PAD.get());
        }

        @Override
        public void generateItemModels(ItemModelGenerators gen) {
        }

        private void createBarrel(BlockModelGenerators gen, Block block) {
            var baseModel = loc("block/bounce_pad");
            var cornerModel = loc("block/bounce_pad_corner");
            var baseModelVertical = loc("block/bounce_pad_vertical");
            var cornerModelVertical = loc("block/bounce_pad_corner_vertical");
            gen.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block)
                    .with(PropertyDispatch.properties(BlockStateProperties.FACING, BouncePadBlock.DIRECTION).generate((facing, dir) -> {
                        boolean isHorizontal = facing.getAxis().isHorizontal();
                        ResourceLocation model;
                        if (isHorizontal) {
                            model = dir % 2 == 0 ? baseModelVertical : cornerModelVertical;
                        } else {
                            model = dir % 2 == 0 ? baseModel : cornerModel;
                        }
                        var variant = Variant.variant().with(VariantProperties.MODEL, model);
                        if (isHorizontal){
                            variant = switch (Mth.floorDiv(dir, 2)) {
                                case 1 -> variant.with(VariantProperties.X_ROT, VariantProperties.Rotation.R270);
                                case 2 -> variant.with(VariantProperties.X_ROT, VariantProperties.Rotation.R180);
                                case 3 -> variant.with(VariantProperties.X_ROT, VariantProperties.Rotation.R90);
                                default -> variant;
                            };
                        }
                        switch (facing) {
                            case DOWN -> {
                                variant = variant.with(VariantProperties.X_ROT, VariantProperties.Rotation.R180);
                                variant = switch (dir) {
                                    case 5, 6 -> variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90);
                                    case 0, 7 -> variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180);
                                    case 1, 2 -> variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270);
                                    default -> variant;
                                };
                            }
                            case UP -> variant = switch (Mth.floorDiv(dir, 2)) {
                                case 1 -> variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90);
                                case 2 -> variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180);
                                case 3 -> variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270);
                                default -> variant;
                            };
                            case NORTH -> variant = variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90);
                            case SOUTH -> variant = variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270);
                            case EAST -> variant = variant.with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180);
                        }
                        return variant;
                    }))
            );
        }
    }

}