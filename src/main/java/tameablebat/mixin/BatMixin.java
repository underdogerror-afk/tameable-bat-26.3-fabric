package tameablebat.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tameablebat.access.TameableBatAccess;

import java.util.UUID;

@Mixin(Bat.class)
public abstract class BatMixin extends AmbientCreature implements TameableBatAccess {

	@Shadow public abstract boolean isResting();
	@Shadow public abstract void setResting(boolean resting);

	@Unique
	private static final EntityDataAccessor<String> TAMEABLEBAT_OWNER =
			SynchedEntityData.defineId(Bat.class, EntityDataSerializers.STRING);

	@Unique
	private static final EntityDataAccessor<Boolean> TAMEABLEBAT_SLEEP =
			SynchedEntityData.defineId(Bat.class, EntityDataSerializers.BOOLEAN);

	@Unique
	private BlockPos tameablebat$targetCeiling = null;

	protected BatMixin(EntityType<? extends AmbientCreature> type, Level level) {
		super(type, level);
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void tameablebat$defineData(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(TAMEABLEBAT_OWNER, "");
		builder.define(TAMEABLEBAT_SLEEP, false);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void tameablebat$saveData(ValueOutput output, CallbackInfo ci) {
		output.putString("TameableBatOwner", this.entityData.get(TAMEABLEBAT_OWNER));
		output.putBoolean("TameableBatSleeping", this.entityData.get(TAMEABLEBAT_SLEEP));
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void tameablebat$loadData(ValueInput input, CallbackInfo ci) {
		this.entityData.set(TAMEABLEBAT_OWNER, input.getStringOr("TameableBatOwner", ""));
		this.entityData.set(TAMEABLEBAT_SLEEP, input.getBooleanOr("TameableBatSleeping", false));
	}

	@Override
	public boolean tameablebat$isTamed() {
		return !this.entityData.get(TAMEABLEBAT_OWNER).isEmpty();
	}

	@Override
	public UUID tameablebat$getOwnerUuid() {
		String raw = this.entityData.get(TAMEABLEBAT_OWNER);
		if (raw.isEmpty()) return null;
		try {
			return UUID.fromString(raw);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	@Override
	public void tameablebat$setOwnerUuid(UUID uuid) {
		this.entityData.set(TAMEABLEBAT_OWNER, uuid == null ? "" : uuid.toString());
	}

	@Override
	public boolean tameablebat$isOrderedToSleep() {
		return this.entityData.get(TAMEABLEBAT_SLEEP);
	}

	@Override
	public void tameablebat$setOrderedToSleep(boolean sleep) {
		this.entityData.set(TAMEABLEBAT_SLEEP, sleep);
		if (!sleep) {
			this.tameablebat$targetCeiling = null;
		}
	}

	@Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true)
	private void tameablebat$customAi(ServerLevel level, CallbackInfo ci) {
		if (!this.tameablebat$isTamed()) {
			return;
		}

		ci.cancel();

		UUID ownerId = this.tameablebat$getOwnerUuid();
		Player owner = ownerId != null ? level.getPlayerByUUID(ownerId) : null;

		boolean shouldSleep = this.tameablebat$isOrderedToSleep()
				|| (owner != null && owner.isSleeping());

		if (shouldSleep) {
			tameablebat$handleCeilingSleep(level);
			return;
		}

		if (this.isResting()) {
			this.setResting(false);
		}
		this.tameablebat$targetCeiling = null;

		if (owner == null || !owner.isAlive()) {
			tameablebat$handleCeilingSleep(level);
			return;
		}

		tameablebat$handleFollowOwner(level, owner);
	}

	@Unique
	private void tameablebat$handleCeilingSleep(ServerLevel level) {
		BlockPos currentPos = this.blockPosition();
		BlockPos abovePos = currentPos.above();

		if (tameablebat$isValidCeiling(level, abovePos) && level.isEmptyBlock(currentPos)) {
			this.setResting(true);
			this.setDeltaMovement(Vec3.ZERO);
			this.setPosRaw(
					this.getX(),
					Mth.floor(this.getY()) + 1.0 - this.getBbHeight(),
					this.getZ()
			);
			return;
		}

		this.setResting(false);
		if (this.tameablebat$targetCeiling == null
				|| !tameablebat$isValidCeiling(level, this.tameablebat$targetCeiling.above())
				|| !level.isEmptyBlock(this.tameablebat$targetCeiling)) {
			this.tameablebat$targetCeiling = tameablebat$findNearestCeiling(level, currentPos, 7);
		}

		if (this.tameablebat$targetCeiling != null) {
			Vec3 dest = Vec3.atBottomCenterOf(this.tameablebat$targetCeiling).add(0.0, 0.5, 0.0);
			tameablebat$steerTowards(dest, 0.35);
		} else {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
		}
	}

	@Unique
	private void tameablebat$handleFollowOwner(ServerLevel level, Player owner) {
		double distSq = this.distanceToSqr(owner);

		if (distSq > 400.0) {
			BlockPos tpPos = owner.blockPosition().above(2);
			if (level.isEmptyBlock(tpPos)) {
				this.teleportTo(tpPos.getX() + 0.5, tpPos.getY(), tpPos.getZ() + 0.5);
				this.setDeltaMovement(Vec3.ZERO);
				return;
			}
		}

		double angle = (this.tickCount * 0.08) % (Math.PI * 2.0);
		Vec3 target = new Vec3(
				owner.getX() + Math.cos(angle) * 1.3,
				owner.getY() + owner.getEyeHeight() + 0.5 + Math.sin(this.tickCount * 0.15) * 0.2,
				owner.getZ() + Math.sin(angle) * 1.3
		);

		double speed = distSq > 16.0 ? 0.55 : 0.3;
		tameablebat$steerTowards(target, speed);
	}

	@Unique
	private void tameablebat$steerTowards(Vec3 target, double maxSpeed) {
		Vec3 delta = target.subtract(this.position());
		Vec3 motion = this.getDeltaMovement();
		Vec3 desired = new Vec3(
				motion.x + (Math.signum(delta.x) * maxSpeed - motion.x) * 0.15,
				motion.y + (Math.signum(delta.y) * maxSpeed - motion.y) * 0.15,
				motion.z + (Math.signum(delta.z) * maxSpeed - motion.z) * 0.15
		);
		this.setDeltaMovement(desired);

		float targetYaw = (float) (Mth.atan2(desired.z, desired.x) * (180.0 / Math.PI)) - 90.0F;
		float yawDiff = Mth.wrapDegrees(targetYaw - this.getYRot());
		this.zza = 0.5F;
		this.setYRot(this.getYRot() + yawDiff);
	}

	@Unique
	private static boolean tameablebat$isValidCeiling(ServerLevel level, BlockPos ceilingPos) {
		BlockState state = level.getBlockState(ceilingPos);
		return state.isFaceSturdy(level, ceilingPos, Direction.DOWN);
	}

	@Unique
	private static BlockPos tameablebat$findNearestCeiling(ServerLevel level, BlockPos origin, int radius) {
		BlockPos best = null;
		double bestDistSq = Double.MAX_VALUE;

		for (int dy = 0; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					BlockPos candidate = origin.offset(dx, dy, dz);
					if (level.isEmptyBlock(candidate) && tameablebat$isValidCeiling(level, candidate.above())) {
						double d = candidate.distSqr(origin);
						if (d < bestDistSq) {
							bestDistSq = d;
							best = candidate.immutable();
						}
					}
				}
			}
		}
		return best;
	}
}
