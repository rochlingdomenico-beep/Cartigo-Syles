package cartigo.mixin;

import cartigo.ScaledState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements ScaledState {
    @Unique
    private boolean cartigo$isScaled;

    @Override
    public boolean cartigo$scaled() {
        return cartigo$isScaled;
    }

    @Override
    public void cartigo$setScaled(boolean scaled) {
        cartigo$isScaled = scaled;
    }
}
