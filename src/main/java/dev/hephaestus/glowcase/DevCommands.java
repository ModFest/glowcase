package dev.hephaestus.glowcase;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.hephaestus.glowcase.client.render.bakedbe.RenderSectionPos;
import dev.hephaestus.glowcase.util.DataFlow;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.LocalCoordinates;
import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.commands.arguments.coordinates.WorldCoordinates;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;

class DevCommands {
	public static final AABB SECTION_ORIGIN_BOUNDING_BOX = new AABB(0, 0, 0, SectionPos.SECTION_SIZE, SectionPos.SECTION_SIZE, SectionPos.SECTION_SIZE);

	static void registerDevCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			copyFill(dispatcher);
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			rebake(dispatcher);
		});
	}

	private static void rebake(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommands.literal("rebake")
			.then(ClientCommands.literal("render_section")
				.then(ClientCommands.argument("pos", BlockPosArgument.blockPos())
					.suggests((context, builder) -> {
						Vec3 position = context.getSource().getPosition();
						RenderSectionPos pos = RenderSectionPos.fromVec3i(BlockPos.containing(position));
						return SuggestionContext.suggest(List.of(pos.toCommandString()), builder);
					})
					.executes(context -> {
						var source = context.getSource();
						var coordinates = context.getArgument("pos", Coordinates.class);
						Vec3 sourcePos = source.getPosition();
						BlockPos pos;
						if (coordinates instanceof WorldCoordinates(WorldCoordinate x, WorldCoordinate y, WorldCoordinate z)) {
							pos = BlockPos.containing(x.get(sourcePos.x), y.get(sourcePos.y), z.get(sourcePos.z));
						} else if (coordinates instanceof LocalCoordinates.XYZ lc){
							pos = BlockPos.containing(lc.apply(sourcePos, source.getRotation()));
						} else if (coordinates instanceof LocalCoordinates.XZ lc){
							pos = BlockPos.containing(lc.apply(sourcePos, source.getRotation()));
						} else {
							throw new IllegalStateException("Invalid input");
						}

						RenderSectionPos sectionPos = new RenderSectionPos(pos);
						source.getLevel().setSectionRangeDirty(sectionPos.getX(), sectionPos.getY(), sectionPos.getZ(), sectionPos.getX(), sectionPos.getY(), sectionPos.getZ());

						return 0;
					})
				)
			).then(ClientCommands.argument("pos", BlockPosArgument.blockPos())
				.executes(context -> {
					var source = context.getSource();
					var coordinates = context.getArgument("pos", Coordinates.class);
					Vec3 sourcePos = source.getPosition();
					BlockPos pos;
					if (coordinates instanceof WorldCoordinates(WorldCoordinate x, WorldCoordinate y, WorldCoordinate z)) {
						pos = BlockPos.containing(x.get(sourcePos.x), y.get(sourcePos.y), z.get(sourcePos.z));
					} else if (coordinates instanceof LocalCoordinates.XYZ lc){
						pos = BlockPos.containing(lc.apply(sourcePos, source.getRotation()));
					} else if (coordinates instanceof LocalCoordinates.XZ lc){
						pos = BlockPos.containing(lc.apply(sourcePos, source.getRotation()));
					} else {
						throw new IllegalStateException("Invalid input");
					}

					ClientLevel level = source.getLevel();
					BlockState state = level.getBlockState(pos);
					level.sendBlockUpdated(pos, state, state, 0);

					return 0;
				})
			)
		);
	}

	private static void copyFill(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("copyfill")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.argument("from", BlockPosArgument.blockPos())
				.then(Commands.argument("to", BlockPosArgument.blockPos())
					.then(Commands.argument("source", BlockPosArgument.blockPos())
						.then(Commands.argument("strict", BooleanArgument.bool())
							.executes(context -> {
								CommandSourceStack source = context.getSource();
								BlockPos sourcePos = BlockPosArgument.getLoadedBlockPos(context, "source");
								ServerLevel level = source.getLevel();
								BlockState blockState = level.getBlockState(sourcePos);
								var nbt = DataFlow.nullable(level.getBlockEntity(sourcePos), blockEntity -> blockEntity.saveWithoutMetadata(source.getLevel().registryAccess()));
								BlockInput input = new BlockInput(blockState, new HashSet<>(blockState.getProperties()), nbt);
								return fillBlocks(
									source,
									BoundingBox.fromCorners(
										BlockPosArgument.getLoadedBlockPos(context, "from"),
										BlockPosArgument.getLoadedBlockPos(context, "to")
									),
									input,
									BooleanArgument.getBool(context, "strict")
								);
							})
						)
					)
				)
			)
		);
	}

	private static final Dynamic2CommandExceptionType ERROR_AREA_TOO_LARGE = new Dynamic2CommandExceptionType((max, count) -> Component.translatableEscape("commands.fill.toobig", max, count));
	private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(Component.translatable("commands.fill.failed"));

	private static int fillBlocks(
		final CommandSourceStack source,
		final BoundingBox region,
		final BlockInput target,
		final boolean strict
	) throws CommandSyntaxException {
		long area = (long) region.getXSpan() * region.getYSpan() * region.getZSpan();
		int limit = source.getLevel().getGameRules().get(GameRules.MAX_BLOCK_MODIFICATIONS);
		if (area > limit) {
			throw ERROR_AREA_TOO_LARGE.create(limit, area);
		} else {
			record UpdatedPosition(BlockPos pos, BlockState oldState) {
			}

			List<UpdatedPosition> updatePositions = Lists.<UpdatedPosition>newArrayList();
			ServerLevel level = source.getLevel();
			int count = 0;

			for (BlockPos pos : BlockPos.betweenClosed(region.minX(), region.minY(), region.minZ(), region.maxX(), region.maxY(), region.maxZ())) {
				BlockState oldState = level.getBlockState(pos);

				if (target != null && target.place(level, pos, 2 | (strict ? 816 : 256))) {
					if (!strict) {
						updatePositions.add(new UpdatedPosition(pos.immutable(), oldState));
					}

					count++;
				}
			}

			for (UpdatedPosition updatedPosition : updatePositions) {
				level.updateNeighboursOnBlockSet(updatedPosition.pos, updatedPosition.oldState);
			}

			if (count == 0) {
				throw ERROR_FAILED.create();
			} else {
				int finalCount = count;
				source.sendSuccess(() -> Component.translatable("commands.fill.success", finalCount), true);
				return count;
			}
		}
	}
}
