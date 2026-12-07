package tameablebat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ambient.BatModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import tameablebat.access.AvatarRenderStateAccess;

public class BatOnShoulderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Identifier BAT_TEXTURE =
			Identifier.withDefaultNamespace("textures/entity/bat.png");

	private final BatModel batModel;
	private final BatRenderState batRenderState = new BatRenderState();

	public BatOnShoulderLayer(
			RenderLayerParent<AvatarRenderState, PlayerModel> parent,
			EntityModelSet modelSet
	) {
		super(parent);
		this.batModel = new BatModel(modelSet.bakeLayer(ModelLayers.BAT));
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
				leftShoulder ? 0.4F : -0.4F,
				state.isCrouching ? -1.25F : -1.45F,
				0.0F
		);
		poseStack.scale(0.65F, 0.65F, 0.65F);

		this.batRenderState.ageInTicks = state.ageInTicks;
		this.batRenderState.isResting = false;

		nodeCollector.submitModel(
				this.batModel,
				this.batRenderState,
				poseStack,
				this.batModel.renderType(BAT_TEXTURE),
				packedLight,
				OverlayTexture.NO_OVERLAY,
				state.outlineColor
		);
		poseStack.popPose();
	}
}
