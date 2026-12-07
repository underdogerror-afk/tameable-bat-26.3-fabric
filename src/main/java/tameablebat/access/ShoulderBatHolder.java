package tameablebat.access;

import net.minecraft.world.entity.ambient.Bat;

public interface ShoulderBatHolder {
	boolean tameablebat$hasLeftShoulderBat();
	boolean tameablebat$hasRightShoulderBat();
	boolean tameablebat$mountBatOnShoulder(Bat bat);
	boolean tameablebat$dismountShoulderBats();
}
