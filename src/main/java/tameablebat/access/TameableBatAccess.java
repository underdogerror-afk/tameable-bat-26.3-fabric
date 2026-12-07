package tameablebat.access;

import java.util.UUID;

public interface TameableBatAccess {
	boolean tameablebat$isTamed();
	UUID tameablebat$getOwnerUuid();
	void tameablebat$setOwnerUuid(UUID uuid);

	boolean tameablebat$isOrderedToSleep();
	void tameablebat$setOrderedToSleep(boolean sleep);
}
