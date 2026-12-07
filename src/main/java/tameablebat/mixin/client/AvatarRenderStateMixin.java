package tameablebat.mixin.client;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import tameablebat.access.AvatarRenderStateAccess;

@Mixin(AvatarRenderState.class)
public class AvatarRenderStateMixin implements AvatarRenderStateAccess {
	@Unique private boolean tameablebat$leftShoulderBat;
	@Unique private boolean tameablebat$rightShoulderBat;

	@Override
	public boolean tameablebat$hasLeftShoulderBat() {
		return this.tameablebat$leftShoulderBat;
	}

	@Override
	public void tameablebat$setLeftShoulderBat(boolean value) {
		this.tameablebat$leftShoulderBat = value;
	}

	@Override
	public boolean tameablebat$hasRightShoulderBat() {
		return this.tameablebat$rightShoulderBat;
	}

	@Override
	public void tameablebat$setRightShoulderBat(boolean value) {
		this.tameablebat$rightShoulderBat = value;
	}
}
