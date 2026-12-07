package tameablebat;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tameablebat.access.ShoulderBatHolder;
import tameablebat.access.TameableBatAccess;

public class TameableBat implements ModInitializer {
	public static final String MOD_ID = "tameable-bat";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		registerBatInteraction();
		registerManualDismount();
		LOGGER.info("Tameable Bat initialized!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private void registerBatInteraction() {
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (hand != InteractionHand.MAIN_HAND || !(entity instanceof Bat bat)) {
				return InteractionResult.PASS;
			}
			if (!(bat instanceof TameableBatAccess tameable)) {
				return InteractionResult.PASS;
			}

			ItemStack stack = player.getItemInHand(hand);
			boolean isTameFood = stack.is(Items.APPLE) || stack.is(Items.CARROT);

			// 1. Tame wild bat with an apple or carrot
			if (!tameable.tameablebat$isTamed()) {
				if (!isTameFood) {
					return InteractionResult.PASS;
				}
				if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
					if (!player.hasInfiniteMaterials()) {
						stack.shrink(1);
					}
					if (bat.getRandom().nextInt(3) == 0) {
						tameable.tameablebat$setOwnerUuid(player.getUUID());
						tameable.tameablebat$setOrderedToSleep(false);
						bat.setResting(false);
						bat.setPersistenceRequired();
						spawnParticles(serverLevel, bat, true);
					} else {
						spawnParticles(serverLevel, bat, false);
					}
				}
				return InteractionResult.SUCCESS;
			}

			// Only the owner can interact with their tamed bat
			if (!player.getUUID().equals(tameable.tameablebat$getOwnerUuid())) {
				return InteractionResult.PASS;
			}

			// 2. Heal tamed bat with an apple or carrot
			if (isTameFood && bat.getHealth() < bat.getMaxHealth()) {
				if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
					if (!player.hasInfiniteMaterials()) {
						stack.shrink(1);
					}
					bat.heal(2.0F);
					spawnParticles(serverLevel, bat, true);
				}
				return InteractionResult.SUCCESS;
			}

			// 3. Shift + Right Click: mount bat on shoulder
			if (player.isShiftKeyDown()) {
				if (!world.isClientSide() && player instanceof ShoulderBatHolder holder) {
					holder.tameablebat$mountBatOnShoulder(bat);
				}
				return InteractionResult.SUCCESS;
			}

			// 4. Right Click: toggle ceiling sleep mode
			if (!world.isClientSide()) {
				boolean nextSleepState = !tameable.tameablebat$isOrderedToSleep();
				tameable.tameablebat$setOrderedToSleep(nextSleepState);
				if (!nextSleepState) {
					bat.setResting(false);
				}
			}
			return InteractionResult.SUCCESS;
		});
	}

	private void registerManualDismount() {
		// Shift + Right Click a block with an empty hand to dismount shoulder bats
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (hand == InteractionHand.MAIN_HAND
					&& player.isShiftKeyDown()
					&& player.getItemInHand(hand).isEmpty()
					&& player instanceof ShoulderBatHolder holder) {
				if (holder.tameablebat$hasLeftShoulderBat() || holder.tameablebat$hasRightShoulderBat()) {
					if (!world.isClientSide()) {
						holder.tameablebat$dismountShoulderBats();
					}
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
	}

	private static void spawnParticles(ServerLevel level, Bat bat, boolean hearts) {
		var particle = hearts ? ParticleTypes.HEART : ParticleTypes.SMOKE;
		level.sendParticles(
				particle,
				bat.getX(), bat.getY() + 0.35, bat.getZ(),
				7, 0.25, 0.25, 0.25, 0.02
		);
	}
}
