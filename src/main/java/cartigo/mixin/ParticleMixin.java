package cartigo.mixin;

import cartigo.Particles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void cartigo$hide(ParticleOptions options, double x, double y, double z, double dx, double dy,
            double dz, CallbackInfoReturnable<Particle> cir) {
        var key = BuiltInRegistries.PARTICLE_TYPE.getKey(options.getType());
        if (key != null && Particles.hidden(key.getPath())) cir.setReturnValue(null);
    }
}
