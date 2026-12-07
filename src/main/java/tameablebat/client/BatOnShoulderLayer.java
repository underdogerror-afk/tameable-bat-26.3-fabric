package tameablebat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ambient.BatModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import tameablebat.access.AvatarRenderStateAccess;

public class BatOnShoulderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private final BatRenderer batRenderer;
	private final BatModel batModel;
	private final BatRenderState batRenderState = new BatRenderState();

	public BatOnShoulderLayer(
			RenderLayerParent<AvatarRenderState, PlayerModel> parent,
			EntityRendererProvider.Context context
	) {
		super(parent);
		this.batRenderer = new BatRenderer(context);
		this.batModel = this.batRenderer.getModel();
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector nodeCollector,
			int packedLight,
			AvatarRenderState state,
			float yRot,
			float xRot
	) {
		if (!(state instanceof AvatarRenderStateAccess access)) {
			return;
		}
		if (access.tameablebat$hasLeftShoulderBat()) {
			renderBat(poseStack, nodeCollector, packedLight, state, true);
		}
		if (access.tameablebat$hasRightShoulderBat()) {
			renderBat(poseStack, nodeCollector, packedLight, state, false);
		}
	}

	private void renderBat(
			PoseStack poseStack,
			SubmitNodeCollector nodeCollector,
			int packedLight,
			AvatarRenderState state,
			boolean leftShoulder
	) {
		poseStack.pushPose();
		poseStack.translate(
				leftShoulder ? 0.42F : -0.42F,
				state.isCrouching ? -0.68F : -0.88F,
				0.0F
		);
		poseStack.scale(0.6F, 0.6F, 0.6F);

		this.batRenderState.ageInTicks = state.ageInTicks;
		this.batRenderState.isResting = false;

		Identifier batTexture = this.batRenderer.getTextureLocation(this.batRenderState);

		nodeCollector.submitModel(
				this.batModel,
				this.batRenderState,
				poseStack,
				this.batModel.renderType(batTexture),
				packedLight,
				OverlayTexture.NO_OVERLAY,
				state.outlineColor
		);
		poseStack.popPose();
	}
}
