package dev.fish4u.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FishingHook.class)
public interface FishingHookAccessor {
	/** true while a fish is on the hook. */
	@Accessor("biting")
	boolean fish4u$isBiting();
}
