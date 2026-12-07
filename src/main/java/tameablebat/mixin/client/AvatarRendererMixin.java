package tameablebat.mixin.client;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tameablebat.access.AvatarRenderStateAccess;
import tameablebat.access.ShoulderBatHolder;
import tameablebat.client.BatOnShoulderLayer;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin
		extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {

	protected AvatarRendererMixin(EntityRendererProvider.Context ctx, PlayerModel model, float shadow) {
		super(ctx, model, shadow);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void tameablebat$addShoulderLayer(
			EntityRendererProvider.Context context,
			boolean slim,
			CallbackInfo ci
	) {
		this.addLayer(new BatOnShoulderLayer(this, context.getModelSet()));
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void tameablebat$extractBatState(
			Avatar avatar,
			AvatarRenderState state,
			float partialTick,
			CallbackInfo ci
	) {
		if (avatar instanceof ShoulderBatHolder holder && state instanceof AvatarRenderStateAccess access) {
			access.tameablebat$setLeftShoulderBat(holder.tameablebat$hasLeftShoulderBat());
			access.tameablebat$setRightShoulderBat(holder.tameablebat$hasRightShoulderBat());
		}
	}
}
