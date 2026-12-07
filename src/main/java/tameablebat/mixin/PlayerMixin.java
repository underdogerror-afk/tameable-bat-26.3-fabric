package tameablebat.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tameablebat.access.ShoulderBatHolder;
import tameablebat.access.TameableBatAccess;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity implements ShoulderBatHolder {

	@Unique
	private static final EntityDataAccessor<Boolean> SHOULDER_BAT_LEFT =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN);

	@Unique
	private static final EntityDataAccessor<Boolean> SHOULDER_BAT_RIGHT =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN);

	@Unique private float leftBatHealth = 6.0F;
	@Unique private String leftBatName = "";
	@Unique private float rightBatHealth = 6.0F;
	@Unique private String rightBatName = "";

	protected PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void tameablebat$definePlayerData(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(SHOULDER_BAT_LEFT, false);
		builder.define(SHOULDER_BAT_RIGHT, false);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void tameablebat$saveShoulderBats(ValueOutput output, CallbackInfo ci) {
		output.putBoolean("ShoulderBatLeft", this.tameablebat$hasLeftShoulderBat());
		output.putFloat("ShoulderBatLeftHp", this.leftBatHealth);
		output.putString("ShoulderBatLeftName", this.leftBatName);

		output.putBoolean("ShoulderBatRight", this.tameablebat$hasRightShoulderBat());
		output.putFloat("ShoulderBatRightHp", this.rightBatHealth);
		output.putString("ShoulderBatRightName", this.rightBatName);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void tameablebat$loadShoulderBats(ValueInput input, CallbackInfo ci) {
		this.entityData.set(SHOULDER_BAT_LEFT, input.getBooleanOr("ShoulderBatLeft", false));
		this.leftBatHealth = input.getFloatOr("ShoulderBatLeftHp", 6.0F);
		this.leftBatName = input.getStringOr("ShoulderBatLeftName", "");

		this.entityData.set(SHOULDER_BAT_RIGHT, input.getBooleanOr("ShoulderBatRight", false));
		this.rightBatHealth = input.getFloatOr("ShoulderBatRightHp", 6.0F);
		this.rightBatName = input.getStringOr("ShoulderBatRightName", "");
	}

	@Inject(method = "removeEntitiesOnShoulder", at = @At("TAIL"))
	private void tameablebat$onVanillaRemoveShoulder(CallbackInfo ci) {
		this.tameablebat$dismountShoulderBats();
	}

	@Override
	public boolean tameablebat$hasLeftShoulderBat() {
		return this.entityData.get(SHOULDER_BAT_LEFT);
	}

	@Override
	public boolean tameablebat$hasRightShoulderBat() {
		return this.entityData.get(SHOULDER_BAT_RIGHT);
	}

	@Override
	public boolean tameablebat$mountBatOnShoulder(Bat bat) {
		if (!this.tameablebat$hasLeftShoulderBat()) {
			this.entityData.set(SHOULDER_BAT_LEFT, true);
			this.leftBatHealth = bat.getHealth();
			this.leftBatName = bat.hasCustomName() ? bat.getCustomName().getString() : "";
			bat.discard();
			return true;
		}
		if (!this.tameablebat$hasRightShoulderBat()) {
			this.entityData.set(SHOULDER_BAT_RIGHT, true);
			this.rightBatHealth = bat.getHealth();
			this.rightBatName = bat.hasCustomName() ? bat.getCustomName().getString() : "";
			bat.discard();
			return true;
		}
		return false;
	}

	@Override
	public boolean tameablebat$dismountShoulderBats() {
		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return false;
		}
		boolean removed = false;
		if (this.tameablebat$hasLeftShoulderBat()) {
			tameablebat$spawnBack(serverLevel, true, this.leftBatHealth, this.leftBatName);
			this.entityData.set(SHOULDER_BAT_LEFT, false);
			this.leftBatName = "";
			removed = true;
		}
		if (this.tameablebat$hasRightShoulderBat()) {
			tameablebat$spawnBack(serverLevel, false, this.rightBatHealth, this.rightBatName);
			this.entityData.set(SHOULDER_BAT_RIGHT, false);
			this.rightBatName = "";
			removed = true;
		}
		return removed;
	}

	@Unique
	private void tameablebat$spawnBack(ServerLevel level, boolean left, float hp, String customName) {
		Bat bat = new Bat(EntityTypes.BAT, level);

		double sideOffset = left ? 0.45 : -0.45;
		bat.setPos(this.getX() + sideOffset, this.getY() + 1.4, this.getZ());
		bat.setHealth(Math.max(1.0F, Math.min(hp, bat.getMaxHealth())));
		bat.setPersistenceRequired();

		if (!customName.isEmpty()) {
			bat.setCustomName(Component.literal(customName));
		}
		if (bat instanceof TameableBatAccess tameable) {
			tameable.tameablebat$setOwnerUuid(this.getUUID());
			tameable.tameablebat$setOrderedToSleep(false);
		}
		level.addFreshEntity(bat);
	}
}
