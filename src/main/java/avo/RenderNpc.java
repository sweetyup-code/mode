package avo;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

public class RenderNpc extends RenderBiped<Npc> {
    public RenderNpc(RenderManager m) { super(m, new Model(), 0.5F); }

    @Override
    protected ResourceLocation getEntityTexture(Npc e) {
        return new ResourceLocation("avo", "textures/entity/npc" + e.kind() + ".png");
    }

    static class Model extends ModelBiped {
        @Override
        public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float s, Entity e) {
            super.setRotationAngles(swing, amount, age, yaw, pitch, s, e);
            int k = ((Npc) e).kind();
            float wave = MathHelper.sin(age * 0.08F);
            if (k == 0) bipedRightArm.rotateAngleX = -1.2F + wave * 0.15F;          // держит фонарь
            if (k == 1) {                                                            // чешет затылок
                bipedRightArm.rotateAngleX = -2.6F;
                bipedRightArm.rotateAngleZ = -0.3F + MathHelper.sin(age * 0.5F) * 0.12F;
            }
            if (k == 2) { bipedHead.rotateAngleX += 0.25F; bipedHeadwear.rotateAngleX += 0.25F; }
            if (k == 3) {                                                            // прядёт
                bipedRightArm.rotateAngleX = -0.9F + MathHelper.sin(age * 0.2F) * 0.3F;
                bipedLeftArm.rotateAngleX = -0.9F - MathHelper.sin(age * 0.2F) * 0.3F;
            }
        }
    }
}
