package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.saikyousen.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface AccessorLivingEntity {
    @Invoker("dropAllDeathLoot")
    void saikyousen$dropAllDeathLoot(DamageSource source);

}
